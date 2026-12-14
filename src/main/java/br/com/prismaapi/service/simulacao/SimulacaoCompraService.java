package br.com.prismaapi.service.simulacao;

import br.com.prismaapi.enums.FormaCompra;
import br.com.prismaapi.enums.TipoCartao;
import br.com.prismaapi.enums.VereditoCompra;
import br.com.prismaapi.exceptions.CartaoInexistenteException;
import br.com.prismaapi.exceptions.CartaoNaoAceitaParcelamentoException;
import br.com.prismaapi.exceptions.RequisicaoInvalidaException;
import br.com.prismaapi.model.dto.previsao.MenorSaldoDTO;
import br.com.prismaapi.model.dto.previsao.MesPrevisaoDTO;
import br.com.prismaapi.model.dto.previsao.PrevisaoDTO;
import br.com.prismaapi.model.dto.simulacao.FiltroSimulacaoCompraDTO;
import br.com.prismaapi.model.dto.simulacao.LimiteSimulacaoDTO;
import br.com.prismaapi.model.dto.simulacao.MesSimulacaoDTO;
import br.com.prismaapi.model.dto.simulacao.OpcaoCompraDTO;
import br.com.prismaapi.model.dto.simulacao.PagamentosSimulados;
import br.com.prismaapi.model.dto.simulacao.SimulacaoCompraDTO;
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
    public SimulacaoCompraDTO simular(FiltroSimulacaoCompraDTO filtro) {
        log.info("Simulando a compra... - Parcelas: {} - ID do Cartão: [{}]", filtro.parcelas(), filtro.idCartao());
        validar(filtro);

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

        return new SimulacaoCompraDTO(
                previsao.saldoAtual(),
                saldoMinimo,
                menorSaldo(janela, null),
                recomendacao(aVista, parcelado),
                aVista,
                parcelado,
                meses(janela, pagamentosAVista, pagamentosParcelados));
    }

    private void validar(FiltroSimulacaoCompraDTO filtro) {
        exigir(filtro.valorAVista() == null || filtro.valorAVista().signum() > 0, "Informe um valor à vista maior que zero!");
        exigir(filtro.valorParcelado() == null || filtro.valorParcelado().signum() > 0, "Informe um total parcelado maior que zero!");
        exigir(filtro.valorParcelado() == null || filtro.valorAVista() != null, "Informe também o valor à vista!");
        exigir(filtro.saldoMinimo() == null || filtro.saldoMinimo().signum() >= 0, "O valor que você quer manter não pode ser negativo!");
        exigir((filtro.idCartao() == null) == (filtro.parcelas() == null), "Informe o cartão e o número de parcelas juntos!");
        exigir(filtro.parcelas() == null || (filtro.parcelas() >= 1 && filtro.parcelas() <= 24), "Informe entre 1 e 24 parcelas!");
        exigir(dentroDoLimiteDeDigitos(filtro), "Informe valores de até 12 dígitos e duas casas decimais!");
    }

    private boolean dentroDoLimiteDeDigitos(FiltroSimulacaoCompraDTO filtro) {
        return Stream.of(ValorUtil.zeroSeNulo(filtro.valorAVista()), ValorUtil.zeroSeNulo(filtro.valorParcelado()), ValorUtil.zeroSeNulo(filtro.saldoMinimo()))
                .allMatch(valor -> valor.stripTrailingZeros().scale() <= 2 && valor.precision() - valor.scale() <= 12);
    }

    private void exigir(boolean condicao, String mensagem) {
        if (!condicao) {
            log.warn(mensagem);
            throw new RequisicaoInvalidaException(mensagem);
        }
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

    private BigDecimal valorParcelado(FiltroSimulacaoCompraDTO filtro) {
        return ValorUtil.dinheiro(filtro.valorParcelado() != null ? filtro.valorParcelado() : filtro.valorAVista());
    }

    private PagamentosSimulados pagamentosNoCartao(Cartao cartao, FiltroSimulacaoCompraDTO filtro, LocalDate hoje) {
        return new PagamentosSimulados(faturaService.parcelasDaCompra(cartao, valorParcelado(filtro), filtro.parcelas(), hoje));
    }

    private int mesesExibidos(PagamentosSimulados parcelados, YearMonth mesAtual) {
        if (parcelados == null) return MESES_EXIBIDOS;

        return Math.max(MESES_EXIBIDOS, (int) mesAtual.until(parcelados.ultimoMes(), ChronoUnit.MONTHS));
    }

    private List<MesPrevisaoDTO> projecao(PrevisaoDTO previsao) {
        return Stream.concat(Stream.of(previsao.restanteMesAtual()), previsao.meses().stream()).toList();
    }

    private OpcaoCompraDTO opcaoAVista(BigDecimal valor, PagamentosSimulados pagamentos, List<MesPrevisaoDTO> janela, List<MesPrevisaoDTO> projecao, BigDecimal saldoMinimo) {
        var menorSaldo = menorSaldo(janela, pagamentos);
        var veredito = veredito(menorSaldo, saldoMinimo, true);

        return new OpcaoCompraDTO(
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

    private OpcaoCompraDTO opcaoParcelada(Cartao cartao, BigDecimal valor, PagamentosSimulados pagamentos, List<MesPrevisaoDTO> janela, List<MesPrevisaoDTO> projecao, BigDecimal saldoMinimo, LocalDate hoje) {
        var limite = limite(cartao, valor, hoje);
        var menorSaldo = menorSaldo(janela, pagamentos);
        var veredito = veredito(menorSaldo, saldoMinimo, limite.cabe());
        var disponivel = limite.limiteCredito().subtract(limite.comprometidoAntes()).max(BigDecimal.ZERO);

        return new OpcaoCompraDTO(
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

    private LimiteSimulacaoDTO limite(Cartao cartao, BigDecimal valor, LocalDate hoje) {
        var limiteCredito = ValorUtil.dinheiro(cartao.getLimiteCredito());
        var antes = ValorUtil.dinheiro(faturaService.limitesComprometidos(List.of(cartao), hoje).get(cartao.getId()));
        var depois = antes.add(ValorUtil.dinheiro(valor));

        return new LimiteSimulacaoDTO(limiteCredito, antes, depois, depois.compareTo(limiteCredito) <= 0);
    }

    private MenorSaldoDTO menorSaldo(List<MesPrevisaoDTO> meses, PagamentosSimulados pagamentos) {
        return meses.stream()
                .map(mes -> new MenorSaldoDTO(mes.mes(), saldoCom(mes, pagamentos)))
                .min(Comparator.comparing(MenorSaldoDTO::saldo))
                .orElseThrow();
    }

    private BigDecimal saldoCom(MesPrevisaoDTO mes, PagamentosSimulados pagamentos) {
        return pagamentos == null ? mes.saldoFinal() : ValorUtil.dinheiro(mes.saldoFinal().subtract(pagamentos.pagoAte(mes.mes())));
    }

    private VereditoCompra veredito(MenorSaldoDTO menorSaldo, BigDecimal saldoMinimo, boolean cabeNoLimite) {
        if (!cabeNoLimite || menorSaldo.saldo().signum() < 0) return VereditoCompra.NAO_CABE;

        return menorSaldo.saldo().compareTo(saldoMinimo) < 0 ? VereditoCompra.APERTADO : VereditoCompra.CABE;
    }

    private BigDecimal valorMaximo(List<MesPrevisaoDTO> meses, PagamentosSimulados pagamentos, BigDecimal saldoMinimo) {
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

    private YearMonth cabeAPartirDe(VereditoCompra veredito, List<MesPrevisaoDTO> projecao, int mesesDaJanela, PagamentosSimulados pagamentos, BigDecimal saldoMinimo) {
        if (veredito == VereditoCompra.CABE) return null;

        return IntStream.rangeClosed(1, MESES_DE_ESPERA)
                .filter(espera -> cabeEsperando(projecao.subList(espera, espera + mesesDaJanela), pagamentos, saldoMinimo, espera))
                .mapToObj(espera -> projecao.get(espera).mes())
                .findFirst()
                .orElse(null);
    }

    private boolean cabeEsperando(List<MesPrevisaoDTO> meses, PagamentosSimulados pagamentos, BigDecimal saldoMinimo, int espera) {
        return meses.stream()
                .map(mes -> mes.saldoFinal().subtract(pagamentos.pagoAte(mes.mes().minusMonths(espera))))
                .allMatch(saldo -> saldo.compareTo(saldoMinimo) >= 0);
    }

    private FormaCompra recomendacao(OpcaoCompraDTO aVista, OpcaoCompraDTO parcelado) {
        if (parcelado == null || aVista.veredito() == VereditoCompra.NAO_CABE && parcelado.veredito() == VereditoCompra.NAO_CABE) return null;

        var comparacao = aVista.veredito() != parcelado.veredito()
                ? aVista.veredito().compareTo(parcelado.veredito())
                : compararComMesmoVeredito(aVista, parcelado);

        if (comparacao == 0) return null;

        return comparacao < 0 ? FormaCompra.A_VISTA : FormaCompra.PARCELADO;
    }

    private int compararComMesmoVeredito(OpcaoCompraDTO aVista, OpcaoCompraDTO parcelado) {
        return aVista.veredito() == VereditoCompra.CABE
                ? aVista.valorTotal().compareTo(parcelado.valorTotal())
                : parcelado.menorSaldo().saldo().compareTo(aVista.menorSaldo().saldo());
    }

    private List<MesSimulacaoDTO> meses(List<MesPrevisaoDTO> janela, PagamentosSimulados aVista, PagamentosSimulados parcelados) {
        return janela.stream()
                .map(mes -> new MesSimulacaoDTO(
                        mes.mes(),
                        mes.rotulo(),
                        mes.saldoFinal(),
                        saldoCom(mes, aVista),
                        parcelados == null ? null : saldoCom(mes, parcelados)))
                .toList();
    }
}