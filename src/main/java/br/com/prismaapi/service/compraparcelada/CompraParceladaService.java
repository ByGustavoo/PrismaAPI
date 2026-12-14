package br.com.prismaapi.service.compraparcelada;

import br.com.prismaapi.config.cache.LimparCachesDeFatura;
import br.com.prismaapi.enums.SituacaoParcela;
import br.com.prismaapi.enums.TipoCartao;
import br.com.prismaapi.enums.TipoCategoria;
import br.com.prismaapi.exceptions.CartaoInexistenteException;
import br.com.prismaapi.exceptions.CartaoNaoAceitaParcelamentoException;
import br.com.prismaapi.exceptions.CompraParceladaNaoEncontradaException;
import br.com.prismaapi.exceptions.PagamentoDeParcelaNaoEncontradoException;
import br.com.prismaapi.exceptions.ParcelaJaPagaException;
import br.com.prismaapi.exceptions.ParcelaNaoEncontradaException;
import br.com.prismaapi.exceptions.PrimeiroMesAnteriorACompraException;
import br.com.prismaapi.model.dto.compraparcelada.CompraParceladaRequestDTO;
import br.com.prismaapi.model.dto.compraparcelada.CompraParceladaResponseDTO;
import br.com.prismaapi.model.dto.compraparcelada.PagamentoParcelaResponseDTO;
import br.com.prismaapi.model.dto.compraparcelada.ParcelaResponseDTO;
import br.com.prismaapi.model.dto.compraparcelada.PlanoCompraParceladaResponseDTO;
import br.com.prismaapi.model.entity.cartao.Cartao;
import br.com.prismaapi.model.entity.categoria.Categoria;
import br.com.prismaapi.model.entity.compraparcelada.CompraParcelada;
import br.com.prismaapi.model.entity.parcelapaga.ParcelaPaga;
import br.com.prismaapi.model.mapper.compraparcelada.CompraParceladaMapper;
import br.com.prismaapi.repository.cartao.CartaoRepository;
import br.com.prismaapi.repository.compraparcelada.CompraParceladaRepository;
import br.com.prismaapi.repository.conta.ContaRepository;
import br.com.prismaapi.repository.parcelapaga.ParcelaPagaRepository;
import br.com.prismaapi.service.categoria.CategoriaService;
import br.com.prismaapi.service.fatura.FaturaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CompraParceladaService {

    private final FaturaService faturaService;
    private final ContaRepository contaRepository;
    private final CartaoRepository cartaoRepository;
    private final CategoriaService categoriaService;
    private final CompraParceladaMapper compraParceladaMapper;
    private final ParcelaPagaRepository parcelaPagaRepository;
    private final CompraParceladaRepository compraParceladaRepository;

    @Transactional(readOnly = true)
    @Cacheable("compras-parceladas")
    public List<PlanoCompraParceladaResponseDTO> listar(UUID idCartao) {
        log.info("Listando as compras parceladas... - ID do Cartão: [{}]", idCartao);
        var hoje = LocalDate.now();
        var pagamentos = faturaService.pagamentosPorCompra();

        return compraParceladaRepository.buscarComCartaoECategoria()
                .stream()
                .filter(compra -> idCartao == null || compra.getCartao().getId().equals(idCartao))
                .map(compra -> planejar(compra, hoje, pagamentos.getOrDefault(compra.getId(), Map.of())))
                .sorted(Comparator.comparing((PlanoCompraParceladaResponseDTO plano) -> plano.parcelasRestantes() == 0)
                        .thenComparing(plano -> plano.compra().dataCompra(), Comparator.reverseOrder()))
                .toList();
    }

    @Transactional
    @LimparCachesDeFatura
    public CompraParceladaResponseDTO salvar(CompraParceladaRequestDTO compraParceladaRequestDTO) {
        log.info("Salvando a compra parcelada... - Descrição: {}", compraParceladaRequestDTO.descricao());
        validarPrimeiroMes(compraParceladaRequestDTO);

        var cartao = buscarCartaoDeCredito(compraParceladaRequestDTO.idCartao());
        var compra = compraParceladaMapper.toEntity(compraParceladaRequestDTO, cartao, categoriaDaCompra(compraParceladaRequestDTO.idCategoria()));

        return compraParceladaMapper.toDTO(compraParceladaRepository.save(compra));
    }

    @Transactional
    @LimparCachesDeFatura
    public CompraParceladaResponseDTO atualizar(UUID id, CompraParceladaRequestDTO compraParceladaRequestDTO) {
        log.info("Atualizando a compra parcelada... - ID: [{}]", id);
        contaRepository.travarSaldos();

        var compra = buscar(id);

        validarPrimeiroMes(compraParceladaRequestDTO);

        var cartao = buscarCartaoDeCredito(compraParceladaRequestDTO.idCartao());
        compraParceladaMapper.updateEntity(compraParceladaRequestDTO, cartao, categoriaDaCompra(compraParceladaRequestDTO.idCategoria()), compra);
        parcelaPagaRepository.deletarAcimaDe(id, compra.getParcelas());

        return compraParceladaMapper.toDTO(compra);
    }

    @Transactional
    @LimparCachesDeFatura
    public void deletar(UUID id) {
        log.info("Deletando a compra parcelada... - ID: [{}]", id);
        contaRepository.travarSaldos();

        compraParceladaRepository.delete(buscar(id));
    }

    @Transactional
    @LimparCachesDeFatura
    public PagamentoParcelaResponseDTO salvarPagamento(UUID id, Integer numero) {
        log.info("Salvando o pagamento da parcela... - ID: [{}] - Parcela: {}", id, numero);
        contaRepository.travarSaldos();

        var compra = buscar(id);
        var hoje = LocalDate.now();

        validarEmAberto(buscarParcela(compra, numero, hoje));

        return compraParceladaMapper.toPagamentoDTO(faturaService.pagarParcela(compra, numero, hoje));
    }

    @Transactional
    @LimparCachesDeFatura
    public void deletarPagamento(UUID id, Integer numero) {
        log.info("Deletando o pagamento da parcela... - ID: [{}] - Parcela: {}", id, numero);
        contaRepository.travarSaldos();

        var pagamento = parcelaPagaRepository.findByCompraParceladaIdAndNumero(id, numero.shortValue())
                .orElseThrow(() -> {
                    log.warn("Pagamento de parcela não encontrado! - ID: [{}] - Parcela: {}", id, numero);
                    return new PagamentoDeParcelaNaoEncontradoException("Essa parcela não tem pagamento registrado!");
                });

        faturaService.desfazerPagamentoDeParcela(pagamento);
    }

    private CompraParcelada buscar(UUID id) {
        return compraParceladaRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Compra parcelada não encontrada! - ID: [{}]", id);
                    return new CompraParceladaNaoEncontradaException("Compra parcelada não encontrada!");
                });
    }

    private ParcelaResponseDTO buscarParcela(CompraParcelada compra, Integer numero, LocalDate hoje) {
        return faturaService.cronograma(compra, hoje, pagamentosDaCompra(compra.getId()))
                .stream()
                .filter(encontrada -> encontrada.numero().equals(numero))
                .findFirst()
                .orElseThrow(() -> {
                    log.warn("Parcela não encontrada! - ID: [{}] - Parcela: {}", compra.getId(), numero);
                    return new ParcelaNaoEncontradaException("Parcela não encontrada!");
                });
    }

    private Map<Integer, LocalDate> pagamentosDaCompra(UUID id) {
        return parcelaPagaRepository.findByCompraParceladaIdIn(List.of(id))
                .stream()
                .collect(Collectors.toMap(pagamento -> pagamento.getNumero().intValue(), ParcelaPaga::getDataPagamento));
    }

    private PlanoCompraParceladaResponseDTO planejar(CompraParcelada compra, LocalDate hoje, Map<Integer, LocalDate> pagamentos) {
        var cronograma = faturaService.cronograma(compra, hoje, pagamentos);
        var pagas = naSituacao(cronograma, SituacaoParcela.PAGA);
        var valorPago = valorPago(pagas);

        return new PlanoCompraParceladaResponseDTO(
                compraParceladaMapper.toDTO(compra),
                cronograma.getFirst().valor(),
                pagas.size(),
                cronograma.size() - pagas.size(),
                valorPago,
                compra.getValorTotal().subtract(valorPago),
                naSituacao(cronograma, SituacaoParcela.ATUAL).stream().findFirst().orElse(null),
                cronograma);
    }

    private Categoria categoriaDaCompra(UUID idCategoria) {
        return idCategoria == null ? null : categoriaService.buscarDoTipo(idCategoria, TipoCategoria.DESPESA);
    }

    private void validarPrimeiroMes(CompraParceladaRequestDTO compraParceladaRequestDTO) {
        if (compraParceladaRequestDTO.primeiroMes().isBefore(YearMonth.from(compraParceladaRequestDTO.dataCompra()))) {
            log.error("A primeira parcela não pode cair antes do mês da compra!");
            throw new PrimeiroMesAnteriorACompraException("A primeira parcela não pode cair antes do mês da compra!");
        }
    }

    private void validarEmAberto(ParcelaResponseDTO parcela) {
        if (parcela.situacao() == SituacaoParcela.PAGA) {
            log.error("Essa parcela já está paga!");
            throw new ParcelaJaPagaException("Essa parcela já está paga!");
        }
    }

    private List<ParcelaResponseDTO> naSituacao(List<ParcelaResponseDTO> cronograma, SituacaoParcela situacao) {
        return cronograma.stream()
                .filter(parcela -> parcela.situacao() == situacao)
                .toList();
    }

    private BigDecimal valorPago(List<ParcelaResponseDTO> pagas) {
        return pagas.stream()
                .map(ParcelaResponseDTO::valor)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private Cartao buscarCartaoDeCredito(UUID idCartao) {
        var cartao = cartaoRepository.findById(idCartao)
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
}