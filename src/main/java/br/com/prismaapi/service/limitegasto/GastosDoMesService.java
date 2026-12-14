package br.com.prismaapi.service.limitegasto;

import br.com.prismaapi.enums.SituacaoLancamento;
import br.com.prismaapi.model.dto.limitegasto.GastosDoMes;
import br.com.prismaapi.model.entity.compraparcelada.CompraParcelada;
import br.com.prismaapi.model.entity.lancamento.Lancamento;
import br.com.prismaapi.repository.compraparcelada.CompraParceladaRepository;
import br.com.prismaapi.repository.lancamento.LancamentoRepository;
import br.com.prismaapi.repository.recorrente.RecorrenteRepository;
import br.com.prismaapi.service.fatura.FaturaService;
import br.com.prismaapi.service.previsao.MovimentosPrevistosService;
import br.com.prismaapi.util.ValorUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class GastosDoMesService {

    private final FaturaService faturaService;
    private final LancamentoRepository lancamentoRepository;
    private final RecorrenteRepository recorrenteRepository;
    private final CompraParceladaRepository compraParceladaRepository;
    private final MovimentosPrevistosService movimentosPrevistosService;

    @Transactional(readOnly = true)
    public GastosDoMes calcular(LocalDate hoje) {
        var mes = YearMonth.from(hoje);
        var fim = mes.atEndOfMonth();
        var compras = compraParceladaRepository.findAll();
        var recorrentes = recorrenteRepository.buscarComOrigemECategoria();
        var mesesDaBase = Stream.iterate(mes.minusMonths(3), anterior -> anterior.isBefore(mes), anterior -> anterior.plusMonths(1)).toList();
        var lancamentos = lancamentoRepository.buscarComOrigemEntre(mesesDaBase.getFirst().atDay(1), fim.plusDays(3));

        var renda = somar(lancamentos, mes, movimentosPrevistosService::receitaDoTotal)
                .add(movimentosPrevistosService.receitasAReceber(recorrentes, lancamentos, hoje, fim));

        var previsto = somar(lancamentos, mes, lancamento -> movimentosPrevistosService.despesaDoTotal(lancamento) && !pago(lancamento))
                .add(movimentosPrevistosService.despesasALancar(recorrentes, lancamentos, hoje, fim));

        var feito = somar(lancamentos, mes, lancamento -> movimentosPrevistosService.despesaDoTotal(lancamento) && pago(lancamento))
                .add(parcelasDoMes(compras, mes));

        return new GastosDoMes(
                renda.signum() > 0 ? ValorUtil.dinheiro(renda) : media(receitas(lancamentos, mesesDaBase)),
                media(despesas(lancamentos, compras, mesesDaBase)),
                ValorUtil.dinheiro(feito),
                ValorUtil.dinheiro(previsto));
    }

    private List<BigDecimal> receitas(List<Lancamento> lancamentos, List<YearMonth> meses) {
        return meses.stream()
                .map(mes -> somar(lancamentos, mes, movimentosPrevistosService::receitaDoTotal))
                .toList();
    }

    private List<BigDecimal> despesas(List<Lancamento> lancamentos, List<CompraParcelada> compras, List<YearMonth> meses) {
        return meses.stream()
                .map(mes -> somar(lancamentos, mes, movimentosPrevistosService::despesaDoTotal).add(parcelasDoMes(compras, mes)))
                .toList();
    }

    private BigDecimal media(List<BigDecimal> valores) {
        var comHistorico = valores.stream().dropWhile(valor -> valor.signum() == 0).toList();

        return comHistorico.isEmpty() ? null : ValorUtil.somar(comHistorico.stream()).divide(BigDecimal.valueOf(comHistorico.size()), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal parcelasDoMes(List<CompraParcelada> compras, YearMonth mes) {
        return ValorUtil.somar(compras.stream().map(compra -> parcelaDoMes(compra, mes)));
    }

    private BigDecimal parcelaDoMes(CompraParcelada compra, YearMonth mes) {
        var indice = ChronoUnit.MONTHS.between(YearMonth.from(compra.getDataCompra()), mes);

        return indice >= 0 && indice < compra.getParcelas() ? faturaService.valorDaParcela(compra.getValorTotal(), compra.getParcelas(), indice) : BigDecimal.ZERO;
    }

    private BigDecimal somar(List<Lancamento> lancamentos, YearMonth mes, Predicate<Lancamento> criterio) {
        return ValorUtil.somar(lancamentos.stream()
                .filter(lancamento -> YearMonth.from(lancamento.getData()).equals(mes))
                .filter(criterio)
                .map(Lancamento::getValor));
    }

    private boolean pago(Lancamento lancamento) {
        return lancamento.getSituacao() == SituacaoLancamento.PAGO;
    }
}