package br.com.prismaapi.service.cartao;

import br.com.prismaapi.config.cache.LimparCachesDeCartao;
import br.com.prismaapi.enums.Situacao;
import br.com.prismaapi.enums.TipoCartao;
import br.com.prismaapi.exceptions.CartaoComHistoricoException;
import br.com.prismaapi.exceptions.CartaoNaoEncontradoException;
import br.com.prismaapi.exceptions.ContaVinculadaInexistenteException;
import br.com.prismaapi.exceptions.RequisicaoInvalidaException;
import br.com.prismaapi.model.dto.cartao.CartaoDTO;
import br.com.prismaapi.model.dto.cartao.SalvarCartaoDTO;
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
import java.util.Optional;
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
    public List<CartaoDTO> listar() {
        log.info("Listando os cartões...");
        var cartoes = cartaoRepository.buscarComConta();
        var limitesComprometidos = faturaService.limitesComprometidos(cartoes, LocalDate.now());

        return cartoes.stream()
                .map(cartao -> cartaoMapper.toDTO(cartao, limitesComprometidos.get(cartao.getId())))
                .sorted(Comparator.comparing((CartaoDTO cartao) -> ORDEM_DOS_TIPOS.indexOf(cartao.tipo()))
                        .thenComparing(cartao -> cartao.situacao() != Situacao.ATIVO)
                        .thenComparing(CartaoDTO::nome, TextoUtil.ORDEM_ALFABETICA)
                        .thenComparing(CartaoDTO::instituicao, TextoUtil.ORDEM_ALFABETICA))
                .toList();
    }

    @Transactional
    @LimparCachesDeCartao
    public CartaoDTO salvar(SalvarCartaoDTO salvarCartaoDTO) {
        log.info("Salvando o cartão... - Nome: {} - Tipo: {}", salvarCartaoDTO.nome(), salvarCartaoDTO.tipo());
        validarCamposDoTipo(salvarCartaoDTO);

        var cartao = cartaoMapper.toEntity(salvarCartaoDTO.semCamposDeOutroTipo());
        cartao.setConta(contaDoTipo(salvarCartaoDTO));

        return toDTO(cartaoRepository.save(cartao));
    }

    @Transactional
    @LimparCachesDeCartao
    public CartaoDTO atualizar(UUID id, SalvarCartaoDTO salvarCartaoDTO) {
        log.info("Atualizando o cartão... - ID: [{}]", id);
        contaRepository.travarSaldos();

        var cartao = buscar(id);

        validarCamposDoTipo(salvarCartaoDTO);
        cartaoMapper.updateEntity(salvarCartaoDTO.semCamposDeOutroTipo(), cartao);
        cartao.setConta(contaDoTipo(salvarCartaoDTO));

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

    private CartaoDTO toDTO(Cartao cartao) {
        var limitesComprometidos = faturaService.limitesComprometidos(List.of(cartao), LocalDate.now());
        return cartaoMapper.toDTO(cartao, limitesComprometidos.get(cartao.getId()));
    }

    private void validarCamposDoTipo(SalvarCartaoDTO salvarCartaoDTO) {
        switch (salvarCartaoDTO.tipo()) {
            case CREDITO -> {
                exigir(salvarCartaoDTO.limiteCredito(), "Informe o limite do cartão!");
                exigir(salvarCartaoDTO.diaFechamento(), "Informe um dia de fechamento entre 1 e 31!");
                exigir(salvarCartaoDTO.diaVencimento(), "Informe um dia de vencimento entre 1 e 31!");
            }
            case DEBITO -> {
            }
            case VALE_ALIMENTACAO, VALE_REFEICAO -> exigir(salvarCartaoDTO.saldo(), "Informe um saldo válido para o cartão!");
        }
    }

    private Conta contaDoTipo(SalvarCartaoDTO salvarCartaoDTO) {
        return switch (salvarCartaoDTO.tipo()) {
            case CREDITO -> buscarContaDePagamento(salvarCartaoDTO.idConta());
            case DEBITO -> buscarContaVinculada(salvarCartaoDTO.idConta());
            case VALE_ALIMENTACAO, VALE_REFEICAO -> null;
        };
    }

    private Conta buscarContaVinculada(UUID idConta) {
        return Optional.ofNullable(idConta)
                .flatMap(contaRepository::findById)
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

    private void exigir(Object valor, String mensagem) {
        if (valor == null) {
            log.warn(mensagem);
            throw new RequisicaoInvalidaException(mensagem);
        }
    }
}