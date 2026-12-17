package br.com.prismaapi.service.cartao;

import br.com.prismaapi.config.cache.LimparCachesDeCartao;
import br.com.prismaapi.enums.Situacao;
import br.com.prismaapi.enums.TipoCartao;
import br.com.prismaapi.exceptions.CartaoComHistoricoException;
import br.com.prismaapi.exceptions.CartaoInexistenteException;
import br.com.prismaapi.exceptions.CartaoNaoAceitaParcelamentoException;
import br.com.prismaapi.exceptions.CartaoNaoEncontradoException;
import br.com.prismaapi.exceptions.ContaVinculadaInexistenteException;
import br.com.prismaapi.model.dto.cartao.CartaoRequestDTO;
import br.com.prismaapi.model.dto.cartao.CartaoResponseDTO;
import br.com.prismaapi.model.entity.cartao.Cartao;
import br.com.prismaapi.model.entity.conta.Conta;
import br.com.prismaapi.model.mapper.cartao.CartaoMapper;
import br.com.prismaapi.repository.cartao.CartaoRepository;
import br.com.prismaapi.repository.compraparcelada.CompraParceladaRepository;
import br.com.prismaapi.repository.conta.ContaRepository;
import br.com.prismaapi.repository.lancamento.LancamentoRepository;
import br.com.prismaapi.repository.recorrente.RecorrenteRepository;
import br.com.prismaapi.service.fatura.FaturaService;
import br.com.prismaapi.util.TextoUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CartaoService {

    private final CartaoMapper cartaoMapper;
    private final FaturaService faturaService;
    private final ContaRepository contaRepository;
    private final CartaoRepository cartaoRepository;
    private final LancamentoRepository lancamentoRepository;
    private final RecorrenteRepository recorrenteRepository;
    private final CompraParceladaRepository compraParceladaRepository;
    private static final List<TipoCartao> ORDEM_DOS_TIPOS = List.of(TipoCartao.CREDITO, TipoCartao.DEBITO, TipoCartao.VALE_ALIMENTACAO, TipoCartao.VALE_REFEICAO);

    @Cacheable("cartoes")
    @Transactional(readOnly = true)
    public List<CartaoResponseDTO> listar() {
        log.info("Listando os cartões...");
        var cartoes = cartaoRepository.buscarComConta();
        var limitesComprometidos = faturaService.limitesComprometidos(cartoes, LocalDate.now());

        return cartoes.stream()
                .map(cartao -> cartaoMapper.toDTO(cartao, limitesComprometidos.get(cartao.getId())))
                .sorted(Comparator.comparing((CartaoResponseDTO cartao) -> ORDEM_DOS_TIPOS.indexOf(cartao.tipo()))
                        .thenComparing(cartao -> cartao.situacao() != Situacao.ATIVO)
                        .thenComparing(CartaoResponseDTO::nome, TextoUtil.ORDEM_ALFABETICA)
                        .thenComparing(CartaoResponseDTO::instituicao, TextoUtil.ORDEM_ALFABETICA))
                .toList();
    }

    @Transactional
    @LimparCachesDeCartao
    public CartaoResponseDTO salvar(CartaoRequestDTO cartaoRequestDTO) {
        log.info("Salvando o cartão... - Nome: {} - Tipo: {}", cartaoRequestDTO.nome(), cartaoRequestDTO.tipo());

        var cartao = cartaoMapper.toEntity(cartaoRequestDTO.semCamposDeOutroTipo());
        cartao.setConta(contaDoTipo(cartaoRequestDTO));

        return toDTO(cartaoRepository.save(cartao));
    }

    @Transactional
    @LimparCachesDeCartao
    public CartaoResponseDTO atualizar(UUID id, CartaoRequestDTO cartaoRequestDTO) {
        log.info("Atualizando o cartão... - ID: [{}]", id);
        contaRepository.travarSaldos();

        var cartao = buscar(id);

        cartaoMapper.updateEntity(cartaoRequestDTO.semCamposDeOutroTipo(), cartao);
        cartao.setConta(contaDoTipo(cartaoRequestDTO));

        return toDTO(cartao);
    }

    @Transactional
    @LimparCachesDeCartao
    public void deletar(UUID id) {
        log.info("Deletando o cartão... - ID: [{}]", id);
        contaRepository.travarSaldos();

        var cartao = buscar(id);

        validarHistorico(id);

        cartaoRepository.delete(cartao);
    }

    public Cartao buscarDeCredito(UUID id) {
        var cartao = cartaoRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("O cartão informado não existe!");
                    return new CartaoInexistenteException("O cartão informado não existe!");
                });

        if (cartao.getTipo() != TipoCartao.CREDITO) {
            log.error("Só cartões de crédito aceitam compras parceladas!");
            throw new CartaoNaoAceitaParcelamentoException("Só cartões de crédito aceitam compras parceladas!");
        }

        return cartao;
    }

    private Cartao buscar(UUID id) {
        return cartaoRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Cartão não encontrado! - ID: [{}]", id);
                    return new CartaoNaoEncontradoException("Cartão não encontrado!");
                });
    }

    private void validarHistorico(UUID id) {
        var quantidade = lancamentoRepository.countByCartaoId(id) + compraParceladaRepository.countByCartaoId(id) + recorrenteRepository.countByCartaoId(id);

        if (quantidade > 0) {
            var registros = quantidade == 1 ? "registro" : "registros";
            log.error("Este cartão tem {} {} no histórico. Marque-o como inativo para tirá-lo dos lançamentos sem apagar o passado!", quantidade, registros);
            throw new CartaoComHistoricoException("Este cartão tem %d %s no histórico. Marque-o como inativo para tirá-lo dos lançamentos sem apagar o passado!".formatted(quantidade, registros));
        }
    }

    private CartaoResponseDTO toDTO(Cartao cartao) {
        var limitesComprometidos = faturaService.limitesComprometidos(List.of(cartao), LocalDate.now());
        return cartaoMapper.toDTO(cartao, limitesComprometidos.get(cartao.getId()));
    }

    private Conta contaDoTipo(CartaoRequestDTO cartaoRequestDTO) {
        return switch (cartaoRequestDTO.tipo()) {
            case CREDITO -> buscarContaDePagamento(cartaoRequestDTO.idConta());
            case DEBITO -> buscarContaVinculada(cartaoRequestDTO.idConta());
            case VALE_ALIMENTACAO, VALE_REFEICAO -> null;
        };
    }

    private Conta buscarContaVinculada(UUID idConta) {
        return contaRepository.findById(idConta)
                .orElseThrow(() -> {
                    log.error("Escolha a conta vinculada ao cartão de débito!");
                    return new ContaVinculadaInexistenteException("Escolha a conta vinculada ao cartão de débito!");
                });
    }

    private Conta buscarContaDePagamento(UUID idConta) {
        if (idConta == null) return null;

        return contaRepository.findById(idConta)
                .orElseThrow(() -> {
                    log.error("A conta de pagamento informada não existe!");
                    return new ContaVinculadaInexistenteException("A conta de pagamento informada não existe!");
                });
    }
}