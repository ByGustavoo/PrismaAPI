package br.com.prismaapi.service.simulacao;

import br.com.prismaapi.enums.FormaCompra;
import br.com.prismaapi.enums.TipoCartao;
import br.com.prismaapi.enums.VereditoCompra;
import br.com.prismaapi.exceptions.CartaoInexistenteException;
import br.com.prismaapi.exceptions.CartaoNaoAceitaParcelamentoException;
import br.com.prismaapi.model.dto.previsao.MenorSaldoResponseDTO;
import br.com.prismaapi.model.dto.previsao.MesPrevisaoResponseDTO;
import br.com.prismaapi.model.dto.previsao.PrevisaoResponseDTO;
import br.com.prismaapi.model.dto.simulacao.LimiteSimulacaoResponseDTO;
import br.com.prismaapi.model.dto.simulacao.MesSimulacaoResponseDTO;
import br.com.prismaapi.model.dto.simulacao.OpcaoCompraResponseDTO;
import br.com.prismaapi.model.dto.simulacao.PagamentosSimulados;
import br.com.prismaapi.model.dto.simulacao.SimulacaoRequestDTO;
import br.com.prismaapi.model.dto.simulacao.SimulacaoResponseDTO;
import br.com.prismaapi.model.entity.cartao.Cartao;
import br.com.prismaapi.repository.cartao.CartaoRepository;
import br.com.prismaapi.service.fatura.FaturaService;
import br.com.prismaapi.service.previsao.PrevisaoService;
import br.com.prismaapi.util.ValorUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class SimulacaoCompraService {

    private final FaturaService faturaService;
    private static final int MESES_EXIBIDOS = 6;
    private static final int MESES_DE_ESPERA = 6;
    private final PrevisaoService previsaoService;
    private final CartaoRepository cartaoRepository;

    @Cacheable("previsao")
    @Transactional(readOnly = true)
    public SimulacaoResponseDTO simular(SimulacaoRequestDTO filtro) {
        log.info("Simulando a compra... - Parcelas: {} - ID do Cartão: [{}]", filtro.parcelas(), filtro.idCartao());

        var hoje = LocalDate.now();
        var mesAtual = YearMonth.from(hoje);
        var valorAVista = ValorUtil.dinheiro(filtro.valorAVista());
        var saldoMinimo = ValorUtil.dinheiro(filtro.saldoMinimo());
        var cartao = filtro.idCartao() != null ? buscarCartao(filtro.idCartao()) : null;

        var pagamentosAVista = new PagamentosSimulados(new TreeMap<>(Map.of(hoje, valorAVista)));
        var pagamentosParcelados = cartao != null ? pagamentosNoCartao(cartao, filtro, hoje) : null;

        var mesesExibidos = mesesExibidos(pagamentosParcelados, mesAtual);
        var previsao = previsaoService.prever(mesesExibidos + MESES_DE_ESPERA);
        var projecao = projecao(previsao);
        var janela = projecao.subList(0, mesesExibidos + 1);

        var aVista = opcaoAVista(valorAVista, pagamentosAVista, janela, projecao, saldoMinimo);
        var parcelado = cartao != null ? opcaoParcelada(cartao, valorParcelado(filtro), pagamentosParcelados, janela, projecao, saldoMinimo, hoje) : null;

        return new SimulacaoResponseDTO(
                previsao.saldoAtual(),
                saldoMinimo,
                menorSaldo(janela, null),
                recomendacao(aVista, parcelado),
                aVista,
                parcelado,
                meses(janela, pagamentosAVista, pagamentosParcelados));
    }

    private Cartao buscarCartao(UUID id) {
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

    private BigDecimal valorParcelado(SimulacaoRequestDTO filtro) {
        return ValorUtil.dinheiro(filtro.valorParcelado() != null ? filtro.valorParcelado() : filtro.valorAVista());
    }

    private PagamentosSimulados pagamentosNoCartao(Cartao cartao, SimulacaoRequestDTO filtro, LocalDate hoje) {
        return new PagamentosSimulados(faturaService.parcelasDaCompra(cartao, valorParcelado(filtro), filtro.parcelas(), hoje));
    }

    private int mesesExibidos(PagamentosSimulados parcelados, YearMonth mesAtual) {
        if (parcelados == null) return MESES_EXIBIDOS;

        return Math.max(MESES_EXIBIDOS, (int) mesAtual.until(parcelados.ultimoMes(), ChronoUnit.MONTHS));
    }

    private List<MesPrevisaoResponseDTO> projecao(PrevisaoResponseDTO previsao) {
        return Stream.concat(Stream.of(previsao.restanteMesAtual()), previsao.meses().stream()).toList();
    }

    private OpcaoCompraResponseDTO opcaoAVista(BigDecimal valor, PagamentosSimulados pagamentos, List<MesPrevisaoResponseDTO> janela, List<MesPrevisaoResponseDTO> projecao, BigDecimal saldoMinimo) {
        var menorSaldo = menorSaldo(janela, pagamentos);
        var veredito = veredito(menorSaldo, saldoMinimo, true);

        return new OpcaoCompraResponseDTO(
                FormaCompra.A_VISTA,
                veredito,
                ValorUtil.dinheiro(valor),
                null,
                null,
                pagamentos.porData().firstKey(),
                pagamentos.porData().lastKey(),
                menorSaldo,
                valorMaximo(janela, pagamentos, saldoMinimo),
                cabeAPartirDe(veredito, projecao, janela.size(), pagamentos, saldoMinimo),
                null);
    }

    private OpcaoCompraResponseDTO opcaoParcelada(Cartao cartao, BigDecimal valor, PagamentosSimulados pagamentos, List<MesPrevisaoResponseDTO> janela, List<MesPrevisaoResponseDTO> projecao, BigDecimal saldoMinimo, LocalDate hoje) {
        var limite = limite(cartao, valor, hoje);
        var menorSaldo = menorSaldo(janela, pagamentos);
        var veredito = veredito(menorSaldo, saldoMinimo, limite.cabe());
        var disponivel = limite.limiteCredito().subtract(limite.comprometidoAntes()).max(BigDecimal.ZERO);

        return new OpcaoCompraResponseDTO(
                FormaCompra.PARCELADO,
                veredito,
                ValorUtil.dinheiro(valor),
                pagamentos.quantidade(),
                pagamentos.porData().firstEntry().getValue(),
                pagamentos.porData().firstKey(),
                pagamentos.porData().lastKey(),
                menorSaldo,
                ValorUtil.dinheiro(valorMaximo(janela, pagamentos, saldoMinimo).min(disponivel)),
                limite.cabe() ? cabeAPartirDe(veredito, projecao, janela.size(), pagamentos, saldoMinimo) : null,
                limite);
    }

    private LimiteSimulacaoResponseDTO limite(Cartao cartao, BigDecimal valor, LocalDate hoje) {
        var limiteCredito = ValorUtil.dinheiro(cartao.getLimiteCredito());
        var antes = ValorUtil.dinheiro(faturaService.limitesComprometidos(List.of(cartao), hoje).get(cartao.getId()));
        var depois = antes.add(ValorUtil.dinheiro(valor));

        return new LimiteSimulacaoResponseDTO(limiteCredito, antes, depois, depois.compareTo(limiteCredito) <= 0);
    }

    private MenorSaldoResponseDTO menorSaldo(List<MesPrevisaoResponseDTO> meses, PagamentosSimulados pagamentos) {
        return meses.stream()
                .map(mes -> new MenorSaldoResponseDTO(mes.mes(), saldoCom(mes, pagamentos)))
                .min(Comparator.comparing(MenorSaldoResponseDTO::saldo))
                .orElseThrow();
    }

    private BigDecimal saldoCom(MesPrevisaoResponseDTO mes, PagamentosSimulados pagamentos) {
        return pagamentos == null ? mes.saldoFinal() : ValorUtil.dinheiro(mes.saldoFinal().subtract(pagamentos.pagoAte(mes.mes())));
    }

    private VereditoCompra veredito(MenorSaldoResponseDTO menorSaldo, BigDecimal saldoMinimo, boolean cabeNoLimite) {
        if (!cabeNoLimite || menorSaldo.saldo().signum() < 0) return VereditoCompra.NAO_CABE;

        return menorSaldo.saldo().compareTo(saldoMinimo) < 0 ? VereditoCompra.APERTADO : VereditoCompra.CABE;
    }

    private BigDecimal valorMaximo(List<MesPrevisaoResponseDTO> meses, PagamentosSimulados pagamentos, BigDecimal saldoMinimo) {
        var semFolga = meses.stream().anyMatch(mes -> mes.saldoFinal().compareTo(saldoMinimo) < 0);

        if (semFolga) return ValorUtil.dinheiro(BigDecimal.ZERO);

        return meses.stream()
                .filter(mes -> pagamentos.quantidadeAte(mes.mes()) > 0)
                .map(mes -> mes.saldoFinal().subtract(saldoMinimo)
                        .multiply(BigDecimal.valueOf(pagamentos.quantidade()))
                        .divide(BigDecimal.valueOf(pagamentos.quantidadeAte(mes.mes())), 2, RoundingMode.DOWN))
                .min(Comparator.naturalOrder())
                .orElseThrow();
    }

    private YearMonth cabeAPartirDe(VereditoCompra veredito, List<MesPrevisaoResponseDTO> projecao, int mesesDaJanela, PagamentosSimulados pagamentos, BigDecimal saldoMinimo) {
        if (veredito == VereditoCompra.CABE) return null;

        return IntStream.rangeClosed(1, MESES_DE_ESPERA)
                .filter(espera -> cabeEsperando(projecao.subList(espera, espera + mesesDaJanela), pagamentos, saldoMinimo, espera))
                .mapToObj(espera -> projecao.get(espera).mes())
                .findFirst()
                .orElse(null);
    }

    private boolean cabeEsperando(List<MesPrevisaoResponseDTO> meses, PagamentosSimulados pagamentos, BigDecimal saldoMinimo, int espera) {
        return meses.stream()
                .map(mes -> mes.saldoFinal().subtract(pagamentos.pagoAte(mes.mes().minusMonths(espera))))
                .allMatch(saldo -> saldo.compareTo(saldoMinimo) >= 0);
    }

    private FormaCompra recomendacao(OpcaoCompraResponseDTO aVista, OpcaoCompraResponseDTO parcelado) {
        if (parcelado == null || aVista.veredito() == VereditoCompra.NAO_CABE && parcelado.veredito() == VereditoCompra.NAO_CABE) return null;

        var comparacao = aVista.veredito() != parcelado.veredito()
                ? aVista.veredito().compareTo(parcelado.veredito())
                : compararComMesmoVeredito(aVista, parcelado);

        if (comparacao == 0) return null;

        return comparacao < 0 ? FormaCompra.A_VISTA : FormaCompra.PARCELADO;
    }

    private int compararComMesmoVeredito(OpcaoCompraResponseDTO aVista, OpcaoCompraResponseDTO parcelado) {
        return aVista.veredito() == VereditoCompra.CABE
                ? aVista.valorTotal().compareTo(parcelado.valorTotal())
                : parcelado.menorSaldo().saldo().compareTo(aVista.menorSaldo().saldo());
    }

    private List<MesSimulacaoResponseDTO> meses(List<MesPrevisaoResponseDTO> janela, PagamentosSimulados aVista, PagamentosSimulados parcelados) {
        return janela.stream()
                .map(mes -> new MesSimulacaoResponseDTO(
                        mes.mes(),
                        mes.rotulo(),
                        mes.saldoFinal(),
                        saldoCom(mes, aVista),
                        parcelados == null ? null : saldoCom(mes, parcelados)))
                .toList();
    }
}