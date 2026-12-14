package br.com.prismaapi.service.conta;

import br.com.prismaapi.config.cache.LimparCachesDeConta;
import br.com.prismaapi.enums.Situacao;
import br.com.prismaapi.enums.TipoCartao;
import br.com.prismaapi.exceptions.ContaComCartaoVinculadoException;
import br.com.prismaapi.exceptions.ContaComHistoricoException;
import br.com.prismaapi.exceptions.ContaDuplicadaException;
import br.com.prismaapi.exceptions.ContaNaoEncontradaException;
import br.com.prismaapi.model.dto.conta.ContaRequestDTO;
import br.com.prismaapi.model.dto.conta.ContaResponseDTO;
import br.com.prismaapi.model.dto.conta.OrigemResponseDTO;
import br.com.prismaapi.model.entity.conta.Conta;
import br.com.prismaapi.model.mapper.cartao.CartaoMapper;
import br.com.prismaapi.model.mapper.conta.ContaMapper;
import br.com.prismaapi.repository.cartao.CartaoRepository;
import br.com.prismaapi.repository.conta.ContaRepository;
import br.com.prismaapi.repository.lancamento.LancamentoRepository;
import br.com.prismaapi.repository.recorrente.RecorrenteRepository;
import br.com.prismaapi.util.TextoUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class ContaService {

    private final ContaMapper contaMapper;
    private final CartaoMapper cartaoMapper;
    private final ContaRepository contaRepository;
    private final CartaoRepository cartaoRepository;
    private final LancamentoRepository lancamentoRepository;
    private final RecorrenteRepository recorrenteRepository;

    @Cacheable("contas")
    @Transactional(readOnly = true)
    public List<ContaResponseDTO> listar() {
        log.info("Listando as contas...");
        return contaRepository.findAll()
                .stream()
                .map(contaMapper::toDTO)
                .sorted(Comparator.comparing((ContaResponseDTO conta) -> conta.situacao() != Situacao.ATIVO)
                        .thenComparing(ContaResponseDTO::nome, TextoUtil.ORDEM_ALFABETICA)
                        .thenComparing(ContaResponseDTO::instituicao, TextoUtil.ORDEM_ALFABETICA))
                .toList();
    }

    @Cacheable("contas")
    @Transactional(readOnly = true)
    public List<OrigemResponseDTO> listarOrigens() {
        log.info("Listando as origens...");
        var contas = contaRepository.findBySituacao(Situacao.ATIVO)
                .stream()
                .map(contaMapper::toOrigemDTO)
                .sorted(Comparator.comparing(OrigemResponseDTO::nome, TextoUtil.ORDEM_ALFABETICA));

        var cartoes = cartaoRepository.findBySituacaoAndTipoNot(Situacao.ATIVO, TipoCartao.DEBITO)
                .stream()
                .map(cartaoMapper::toOrigemDTO)
                .sorted(Comparator.comparing(OrigemResponseDTO::nome, TextoUtil.ORDEM_ALFABETICA));

        return Stream.concat(contas, cartoes).toList();
    }

    @Transactional
    @LimparCachesDeConta
    public ContaResponseDTO salvar(ContaRequestDTO contaRequestDTO) {
        log.info("Salvando a conta... - Nome: {} - Instituição: {}", contaRequestDTO.nome(), contaRequestDTO.instituicao());
        validarDuplicidade(contaRequestDTO, null);

        var conta = contaMapper.toEntity(contaRequestDTO);
        ajustarInclusaoNoTotal(conta, contaRequestDTO);

        return contaMapper.toDTO(contaRepository.save(conta));
    }

    @Transactional
    @LimparCachesDeConta
    public ContaResponseDTO atualizar(UUID id, ContaRequestDTO contaRequestDTO) {
        log.info("Atualizando a conta... - ID: [{}]", id);
        contaRepository.travarSaldos();

        var conta = buscar(id);

        validarDuplicidade(contaRequestDTO, id);

        contaMapper.updateEntity(contaRequestDTO, conta);
        ajustarInclusaoNoTotal(conta, contaRequestDTO);

        return contaMapper.toDTO(conta);
    }

    @Transactional
    @LimparCachesDeConta
    public void deletar(UUID id) {
        log.info("Deletando a conta... - ID: [{}]", id);
        contaRepository.travarSaldos();

        var conta = buscar(id);

        validarHistorico(id);
        validarCartoesVinculados(id);

        contaRepository.delete(conta);
    }

    private Conta buscar(UUID id) {
        return contaRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Conta não encontrada! - ID: [{}]", id);
                    return new ContaNaoEncontradaException("Conta não encontrada!");
                });
    }

    private void validarDuplicidade(ContaRequestDTO contaRequestDTO, UUID id) {
        var nome = contaRequestDTO.nome();
        var instituicao = contaRequestDTO.instituicao();

        var duplicada = id == null
                ? contaRepository.existsByNomeIgnoreCaseAndInstituicaoIgnoreCase(nome, instituicao)
                : contaRepository.existsByNomeIgnoreCaseAndInstituicaoIgnoreCaseAndIdNot(nome, instituicao, id);

        if (duplicada) {
            log.error("Já existe uma conta com esse nome nessa instituição!");
            throw new ContaDuplicadaException("Já existe uma conta com esse nome nessa instituição!");
        }
    }

    private void validarHistorico(UUID id) {
        var quantidade = lancamentoRepository.countByContaIdOrContaDestinoIdOrContaPagamentoFaturaId(id, id, id) + recorrenteRepository.countByContaId(id);

        if (quantidade > 0) {
            var registros = quantidade == 1 ? "registro" : "registros";
            log.error("Esta conta tem {} {} no histórico. Marque-a como inativa para tirá-la do saldo sem apagar o passado!", quantidade, registros);
            throw new ContaComHistoricoException("Esta conta tem %d %s no histórico. Marque-a como inativa para tirá-la do saldo sem apagar o passado!".formatted(quantidade, registros));
        }
    }

    private void validarCartoesVinculados(UUID id) {
        var quantidade = cartaoRepository.countByContaId(id);

        if (quantidade == 1) {
            log.error("Esta conta está vinculada a um cartão. Troque a conta desse cartão ou exclua-o antes de excluir a conta!");
            throw new ContaComCartaoVinculadoException("Esta conta está vinculada a um cartão. Troque a conta desse cartão ou exclua-o antes de excluir a conta!");
        }

        if (quantidade > 1) {
            log.error("Esta conta está vinculada a {} cartões. Troque a conta desses cartões ou exclua-os antes de excluir a conta!", quantidade);
            throw new ContaComCartaoVinculadoException("Esta conta está vinculada a %d cartões. Troque a conta desses cartões ou exclua-os antes de excluir a conta!".formatted(quantidade));
        }
    }

    private void ajustarInclusaoNoTotal(Conta conta, ContaRequestDTO contaRequestDTO) {
        conta.setIncluirNoTotal(contaRequestDTO.situacao() == Situacao.ATIVO && contaRequestDTO.incluirNoTotal());
    }
}