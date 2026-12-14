package br.com.prismaapi.service.previsao;

import br.com.prismaapi.enums.MesDoAno;
import br.com.prismaapi.enums.SituacaoLancamento;
import br.com.prismaapi.enums.TipoLancamento;
import br.com.prismaapi.model.dto.previsao.BaseCalculoPrevisaoResponseDTO;
import br.com.prismaapi.model.dto.previsao.CenarioPrevisao;
import br.com.prismaapi.model.dto.previsao.GastoVariavelDoCartao;
import br.com.prismaapi.model.dto.previsao.MenorSaldoResponseDTO;
import br.com.prismaapi.model.dto.previsao.MesPrevisaoResponseDTO;
import br.com.prismaapi.model.dto.previsao.PrevisaoResponseDTO;
import br.com.prismaapi.model.entity.lancamento.Lancamento;
import br.com.prismaapi.model.entity.recorrente.Recorrente;
import br.com.prismaapi.repository.conta.ContaRepository;
import br.com.prismaapi.repository.lancamento.LancamentoRepository;
import br.com.prismaapi.repository.recorrente.RecorrenteRepository;
import br.com.prismaapi.service.fatura.FaturaService;
import br.com.prismaapi.util.TextoUtil;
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
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class PrevisaoService {

    private final FaturaService faturaService;
    private static final int MESES_DA_BASE = 3;
    private final ContaRepository contaRepository;
    private final LancamentoRepository lancamentoRepository;
    private final RecorrenteRepository recorrenteRepository;
    private final PrevisaoCartaoService previsaoCartaoService;
    private final MovimentosPrevistosService movimentosPrevistosService;

    @Cacheable("previsao")
    @Transactional(readOnly = true)
    public PrevisaoResponseDTO prever(Integer meses) {
        log.info("Calculando a previsão... - Meses: {}", meses);
        var horizonte = meses != null ? meses : 6;
        var hoje = LocalDate.now();
        var mesAtual = YearMonth.from(hoje);
        var mesesDaBase = mesesDaBase(mesAtual);
        var fim = mesAtual.plusMonths(horizonte).atEndOfMonth();

        var recorrentes = recorrenteRepository.buscarComOrigemECategoria();
        var lancamentos = lancamentoRepository.buscarComOrigemEntre(mesesDaBase.getFirst().atDay(1), fim);
        var cenario = cenario(mesesDaBase, lancamentos, movimentosPrevistosService.despesasDoTotal(recorrentes), hoje, fim);

        var saldoAtual = ValorUtil.dinheiro(contaRepository.somarSaldoDoTotal());
        var receitasRecorrentes = movimentosPrevistosService.receitasAReceber(recorrentes, lancamentos, hoje.plusDays(1), mesAtual.atEndOfMonth());
        var restanteMesAtual = projetarRestante(cenario, movimentosPrevistosService.emAbertoNoMes(mesAtual), receitasRecorrentes, hoje, saldoAtual);
        var projecao = projetarMeses(cenario, mesAtual, horizonte, restanteMesAtual.saldoFinal());

        return new PrevisaoResponseDTO(
                saldoAtual,
                restanteMesAtual,
                restanteMesAtual.saldoFinal(),
                projecao,
                projecao.getLast().saldoFinal(),
                resultadoMedio(projecao),
                menorSaldo(restanteMesAtual, projecao),
                cenario.base());
    }

    private CenarioPrevisao cenario(List<YearMonth> mesesDaBase, List<Lancamento> lancamentos, List<Recorrente> recorrentes, LocalDate hoje, LocalDate fim) {
        var daBase = lancamentosDaBase(mesesDaBase, lancamentos);
        var base = base(mesesDaBase, daBase, recorrentes);
        var variavel = base.despesaMedia().subtract(base.recorrentesMedia()).max(BigDecimal.ZERO);
        var variaveisNoCartao = previsaoCartaoService.variaveisPorCartao(despesasDaBase(daBase), recorrentesPorCartao(mesesDaBase, recorrentes), variavel, MESES_DA_BASE);
        var futuros = foraDasRepetidas(lancamentos, despesasRepetidas(mesesDaBase, lancamentos), nomes(recorrentes), YearMonth.from(hoje));

        return new CenarioPrevisao(
                agendadosPorMes(futuros),
                movimentosPrevistosService.despesasPorSaida(recorrentes, lancamentos, hoje.plusDays(1), fim),
                faturaService.parcelasPorDataDePagamento(hoje),
                previsaoCartaoService.comprasPorVencimento(futuros, variaveisNoCartao, hoje, fim),
                base,
                variavel.subtract(ValorUtil.somar(variaveisNoCartao.stream().map(GastoVariavelDoCartao::mensal))));
    }

    private List<YearMonth> mesesDaBase(YearMonth mesAtual) {
        return Stream.iterate(mesAtual.minusMonths(MESES_DA_BASE), mes -> mes.isBefore(mesAtual), mes -> mes.plusMonths(1)).toList();
    }

    private List<MesPrevisaoResponseDTO> projetarMeses(CenarioPrevisao cenario, YearMonth mesAtual, int horizonte, BigDecimal saldoInicial) {
        var projecao = new ArrayList<MesPrevisaoResponseDTO>();
        var saldo = saldoInicial;

        for (var mes = mesAtual.plusMonths(1); !mes.isAfter(mesAtual.plusMonths(horizonte)); mes = mes.plusMonths(1)) {
            var projetado = projetarMes(cenario, mes, saldo);
            projecao.add(projetado);
            saldo = projetado.saldoFinal();
        }

        return projecao;
    }

    private MenorSaldoResponseDTO menorSaldo(MesPrevisaoResponseDTO restanteMesAtual, List<MesPrevisaoResponseDTO> projecao) {
        return Stream.concat(Stream.of(restanteMesAtual), projecao.stream())
                .min(Comparator.comparing(MesPrevisaoResponseDTO::saldoFinal))
                .map(mes -> new MenorSaldoResponseDTO(mes.mes(), mes.saldoFinal()))
                .orElseThrow();
    }

    private BigDecimal resultadoMedio(List<MesPrevisaoResponseDTO> projecao) {
        return ValorUtil.somar(projecao.stream().map(MesPrevisaoResponseDTO::resultado))
                .divide(BigDecimal.valueOf(projecao.size()), 2, RoundingMode.HALF_UP);
    }

    private List<Lancamento> lancamentosDaBase(List<YearMonth> mesesDaBase, List<Lancamento> lancamentos) {
        return lancamentos.stream()
                .filter(lancamento -> entre(lancamento.getData(), mesesDaBase.getFirst().atDay(1), mesesDaBase.getLast().atEndOfMonth()))
                .toList();
    }

    private List<Lancamento> despesasDaBase(List<Lancamento> lancamentosDaBase) {
        return lancamentosDaBase.stream().filter(movimentosPrevistosService::despesaDoTotal).toList();
    }

    private BaseCalculoPrevisaoResponseDTO base(List<YearMonth> mesesDaBase, List<Lancamento> daBase, List<Recorrente> recorrentes) {
        return new BaseCalculoPrevisaoResponseDTO(
                mesesDaBase.stream().map(YearMonth::toString).toList(),
                media(somarLancamentos(daBase, movimentosPrevistosService::receitaDoTotal)),
                media(somarLancamentos(daBase, movimentosPrevistosService::despesaDoTotal)),
                media(recorrentesNaBase(mesesDaBase, recorrentes)),
                media(somarLancamentos(daBase, movimentosPrevistosService::aporte)));
    }

    private BigDecimal recorrentesNaBase(List<YearMonth> mesesDaBase, List<Recorrente> recorrentes) {
        return somarRecorrentes(recorrentes, mesesDaBase.getFirst().atDay(1), mesesDaBase.getLast().atEndOfMonth());
    }

    private Map<UUID, BigDecimal> recorrentesPorCartao(List<YearMonth> mesesDaBase, List<Recorrente> recorrentes) {
        return recorrentes.stream()
                .filter(despesa -> despesa.getCartao() != null)
                .collect(Collectors.groupingBy(
                        despesa -> despesa.getCartao().getId(),
                        Collectors.collectingAndThen(Collectors.toList(), doCartao -> recorrentesNaBase(mesesDaBase, doCartao))));
    }

    private MesPrevisaoResponseDTO projetarRestante(CenarioPrevisao cenario, List<Lancamento> emAberto, BigDecimal receitasRecorrentes, LocalDate hoje, BigDecimal saldoAtual) {
        var mes = YearMonth.from(hoje);
        var fim = mes.atEndOfMonth();

        var diasRestantes = BigDecimal.valueOf(mes.lengthOfMonth() - hoje.getDayOfMonth());
        var variavel = cenario.variavel().multiply(diasRestantes).divide(BigDecimal.valueOf(mes.lengthOfMonth()), 10, RoundingMode.HALF_UP);

        return montarMes(
                mes,
                somarLancamentos(emAberto, movimentosPrevistosService::receitaDoTotal).add(receitasRecorrentes),
                somarEntre(cenario.recorrentes(), hoje.plusDays(1), fim),
                somarEntre(cenario.parcelas(), hoje.plusDays(1), fim),
                somarEntre(cenario.comprasCartao(), hoje, fim),
                variavel,
                somarLancamentos(emAberto, movimentosPrevistosService::despesaDoTotal),
                somarLancamentos(emAberto, movimentosPrevistosService::aporte),
                saldoAtual);
    }

    private MesPrevisaoResponseDTO projetarMes(CenarioPrevisao cenario, YearMonth mes, BigDecimal saldoInicial) {
        var inicio = mes.atDay(1);
        var fim = mes.atEndOfMonth();
        var agendados = cenario.agendadosPorMes().getOrDefault(mes, List.of());

        return montarMes(
                mes,
                cenario.base().receitaMedia().add(somarLancamentos(agendados, movimentosPrevistosService::receitaDoTotal)),
                somarEntre(cenario.recorrentes(), inicio, fim),
                somarEntre(cenario.parcelas(), inicio, fim),
                somarEntre(cenario.comprasCartao(), inicio, fim),
                cenario.variavel(),
                somarLancamentos(agendados, movimentosPrevistosService::despesaDoTotal),
                cenario.base().aportesMedia().add(somarLancamentos(agendados, movimentosPrevistosService::aporte)),
                saldoInicial);
    }

    private List<Lancamento> foraDasRepetidas(List<Lancamento> lancamentos, Set<String> repetidas, Set<String> nomesDasRecorrentes, YearMonth mesAtual) {
        return lancamentos.stream()
                .filter(lancamento -> {
                    var descricao = TextoUtil.normalizar(lancamento.getDescricao());
                    var jaNaMedia = lancamento.getTipo() == TipoLancamento.DESPESA && repetidas.contains(descricao) && !nomesDasRecorrentes.contains(descricao);
                    return !jaNaMedia || !YearMonth.from(lancamento.getData()).isAfter(mesAtual);
                })
                .toList();
    }

    private MesPrevisaoResponseDTO montarMes(YearMonth mes, BigDecimal receita, BigDecimal recorrentes, BigDecimal parcelas, BigDecimal comprasCartao, BigDecimal variavel, BigDecimal agendados, BigDecimal aportes, BigDecimal saldoInicial) {
        var despesa = ValorUtil.somar(Stream.of(recorrentes, parcelas, comprasCartao, variavel, agendados).map(ValorUtil::dinheiro));
        var resultado = ValorUtil.dinheiro(receita).subtract(despesa).subtract(ValorUtil.dinheiro(aportes));

        return new MesPrevisaoResponseDTO(
                mes,
                MesDoAno.rotulo(mes),
                ValorUtil.dinheiro(receita),
                ValorUtil.dinheiro(recorrentes),
                ValorUtil.dinheiro(parcelas),
                ValorUtil.dinheiro(comprasCartao),
                ValorUtil.dinheiro(variavel),
                ValorUtil.dinheiro(agendados),
                despesa,
                ValorUtil.dinheiro(aportes),
                resultado,
                saldoInicial.add(resultado));
    }

    private Set<String> nomes(List<Recorrente> recorrentes) {
        return recorrentes.stream().map(despesa -> TextoUtil.normalizar(despesa.getDescricao())).collect(Collectors.toSet());
    }

    private Set<String> despesasRepetidas(List<YearMonth> mesesDaBase, List<Lancamento> lancamentos) {
        return mesesDaBase.stream()
                .map(mes -> lancamentos.stream()
                        .filter(movimentosPrevistosService::despesaDoTotal)
                        .filter(lancamento -> YearMonth.from(lancamento.getData()).equals(mes))
                        .map(lancamento -> TextoUtil.normalizar(lancamento.getDescricao()))
                        .collect(Collectors.toSet()))
                .reduce((acumuladas, doMes) -> acumuladas.stream().filter(doMes::contains).collect(Collectors.toSet()))
                .orElse(Set.of());
    }

    private Map<YearMonth, List<Lancamento>> agendadosPorMes(List<Lancamento> lancamentos) {
        return lancamentos.stream()
                .filter(lancamento -> lancamento.getSituacao() != SituacaoLancamento.PAGO)
                .filter(lancamento -> !previsaoCartaoService.compraNoCredito(lancamento))
                .collect(Collectors.groupingBy(lancamento -> YearMonth.from(lancamento.getData())));
    }

    private BigDecimal somarEntre(NavigableMap<LocalDate, BigDecimal> valores, LocalDate inicio, LocalDate fim) {
        if (inicio.isAfter(fim)) return BigDecimal.ZERO;

        return ValorUtil.somar(valores.subMap(inicio, true, fim, true).values().stream());
    }

    private BigDecimal somarRecorrentes(Collection<Recorrente> recorrentes, LocalDate inicio, LocalDate fim) {
        return ValorUtil.somar(recorrentes.stream()
                .map(recorrente -> recorrente.getValor().multiply(BigDecimal.valueOf(recorrente.getFrequencia().ocorrenciasEntre(recorrente.getProximoVencimento(), inicio, fim, recorrente.getDiaVencimento()).size()))));
    }

    private BigDecimal somarLancamentos(List<Lancamento> lancamentos, Predicate<Lancamento> criterio) {
        return ValorUtil.somar(lancamentos.stream()
                .filter(criterio)
                .map(Lancamento::getValor));
    }

    private boolean entre(LocalDate data, LocalDate inicio, LocalDate fim) {
        return !data.isBefore(inicio) && !data.isAfter(fim);
    }

    private BigDecimal media(BigDecimal total) {
        return ValorUtil.dinheiro(total.divide(BigDecimal.valueOf(MESES_DA_BASE), 10, RoundingMode.HALF_UP));
    }
}