package br.com.prismaapi.service.previsao;

import br.com.prismaapi.enums.MesDoAno;
import br.com.prismaapi.enums.Situacao;
import br.com.prismaapi.enums.SituacaoLancamento;
import br.com.prismaapi.enums.SituacaoRecorrente;
import br.com.prismaapi.enums.TipoCartao;
import br.com.prismaapi.enums.TipoLancamento;
import br.com.prismaapi.enums.TipoRecorrente;
import br.com.prismaapi.exceptions.RequisicaoInvalidaException;
import br.com.prismaapi.model.dto.previsao.BaseCalculoPrevisaoDTO;
import br.com.prismaapi.model.dto.previsao.CenarioPrevisao;
import br.com.prismaapi.model.dto.previsao.MenorSaldoDTO;
import br.com.prismaapi.model.dto.previsao.MesPrevisaoDTO;
import br.com.prismaapi.model.dto.previsao.PrevisaoDTO;
import br.com.prismaapi.model.dto.recorrente.DespesasLancadasPorMes;
import br.com.prismaapi.model.entity.cartao.Cartao;
import br.com.prismaapi.model.entity.conta.Conta;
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
import java.util.Set;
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

    @Cacheable("previsao")
    @Transactional(readOnly = true)
    public PrevisaoDTO prever(Integer meses) {
        log.info("Calculando a previsão... - Meses: {}", meses);
        var horizonte = horizonte(meses);
        var hoje = LocalDate.now();
        var mesAtual = YearMonth.from(hoje);
        var mesesDaBase = mesesDaBase(mesAtual);

        var lancamentos = lancamentoRepository.buscarComOrigemEntre(mesesDaBase.getFirst().atDay(1), mesAtual.plusMonths(horizonte).atEndOfMonth());
        var cenario = cenario(mesesDaBase, lancamentos, hoje);

        var saldoAtual = ValorUtil.dinheiro(contaRepository.somarSaldoDoTotal());
        var restanteMesAtual = projetarRestante(cenario, emAbertoNoMes(mesAtual), hoje, saldoAtual);
        var projecao = projetarMeses(cenario, mesAtual, horizonte, restanteMesAtual.saldoFinal());

        return new PrevisaoDTO(
                saldoAtual,
                restanteMesAtual,
                restanteMesAtual.saldoFinal(),
                projecao,
                projecao.getLast().saldoFinal(),
                resultadoMedio(projecao),
                menorSaldo(restanteMesAtual, projecao),
                cenario.base());
    }

    private CenarioPrevisao cenario(List<YearMonth> mesesDaBase, List<Lancamento> lancamentos, LocalDate hoje) {
        var recorrentes = recorrentesDoTotal();
        var base = base(mesesDaBase, lancamentos, recorrentes);

        return new CenarioPrevisao(
                agendadosPorMes(lancamentos),
                DespesasLancadasPorMes.de(lancamentos),
                recorrentes,
                faturaService.parcelasPorDataDePagamento(hoje),
                base,
                base.despesaMedia().subtract(base.recorrentesMedia()).max(BigDecimal.ZERO),
                despesasRepetidas(mesesDaBase, lancamentos),
                recorrentes.stream().map(despesa -> TextoUtil.normalizar(despesa.getDescricao())).collect(Collectors.toSet()));
    }

    private List<Recorrente> recorrentesDoTotal() {
        return recorrenteRepository.buscarComOrigemECategoria()
                .stream()
                .filter(despesa -> despesa.getTipo() == TipoRecorrente.DESPESA)
                .filter(despesa -> despesa.getSituacao() == SituacaoRecorrente.ATIVO)
                .filter(despesa -> pesaNoTotal(despesa.getConta()) || noCredito(despesa.getCartao()))
                .toList();
    }

    private List<Lancamento> emAbertoNoMes(YearMonth mes) {
        return lancamentoRepository.buscarNaoPagosAte(mes.atEndOfMonth())
                .stream()
                .filter(this::foraDeFaturaPaga)
                .toList();
    }

    private int horizonte(Integer meses) {
        var horizonte = meses != null ? meses : 6;

        if (horizonte < 1 || horizonte > 24) {
            log.warn("Informe um horizonte entre 1 e 24 meses!");
            throw new RequisicaoInvalidaException("Informe um horizonte entre 1 e 24 meses!");
        }

        return horizonte;
    }

    private List<YearMonth> mesesDaBase(YearMonth mesAtual) {
        return Stream.iterate(mesAtual.minusMonths(MESES_DA_BASE), mes -> mes.isBefore(mesAtual), mes -> mes.plusMonths(1)).toList();
    }

    private List<MesPrevisaoDTO> projetarMeses(CenarioPrevisao cenario, YearMonth mesAtual, int horizonte, BigDecimal saldoInicial) {
        var projecao = new ArrayList<MesPrevisaoDTO>();
        var saldo = saldoInicial;

        for (var mes = mesAtual.plusMonths(1); !mes.isAfter(mesAtual.plusMonths(horizonte)); mes = mes.plusMonths(1)) {
            var projetado = projetarMes(cenario, mes, saldo);
            projecao.add(projetado);
            saldo = projetado.saldoFinal();
        }

        return projecao;
    }

    private MenorSaldoDTO menorSaldo(MesPrevisaoDTO restanteMesAtual, List<MesPrevisaoDTO> projecao) {
        return Stream.concat(Stream.of(restanteMesAtual), projecao.stream())
                .min(Comparator.comparing(MesPrevisaoDTO::saldoFinal))
                .map(mes -> new MenorSaldoDTO(mes.mes(), mes.saldoFinal()))
                .orElseThrow();
    }

    private BigDecimal resultadoMedio(List<MesPrevisaoDTO> projecao) {
        return ValorUtil.somar(projecao.stream().map(MesPrevisaoDTO::resultado))
                .divide(BigDecimal.valueOf(projecao.size()), 2, RoundingMode.HALF_UP);
    }

    private BaseCalculoPrevisaoDTO base(List<YearMonth> mesesDaBase, List<Lancamento> lancamentos, List<Recorrente> recorrentes) {
        var inicio = mesesDaBase.getFirst().atDay(1);
        var fim = mesesDaBase.getLast().atEndOfMonth();
        var daBase = lancamentos.stream().filter(lancamento -> entre(lancamento.getData(), inicio, fim)).toList();

        var recorrentesDaBase = ValorUtil.somar(mesesDaBase.stream()
                .map(mes -> somarRecorrentes(recorrentes, mes.atDay(1), mes.atEndOfMonth())));

        return new BaseCalculoPrevisaoDTO(
                mesesDaBase.stream().map(YearMonth::toString).toList(),
                media(somarLancamentos(daBase, this::receitaDoTotal)),
                media(somarLancamentos(daBase, this::despesaDoTotal)),
                media(recorrentesDaBase),
                media(somarLancamentos(daBase, this::aporte)));
    }

    private MesPrevisaoDTO projetarRestante(CenarioPrevisao cenario, List<Lancamento> emAberto, LocalDate hoje, BigDecimal saldoAtual) {
        var mes = YearMonth.from(hoje);
        var inicio = hoje.plusDays(1);
        var fim = mes.atEndOfMonth();

        var diasRestantes = BigDecimal.valueOf(mes.lengthOfMonth() - hoje.getDayOfMonth());
        var variavel = cenario.variavel().multiply(diasRestantes).divide(BigDecimal.valueOf(mes.lengthOfMonth()), 10, RoundingMode.HALF_UP);

        return montarMes(
                mes,
                somarLancamentos(emAberto, this::receitaDoTotal),
                recorrentesSemLancamento(cenario, mes, inicio, fim),
                parcelasEntre(cenario, inicio, fim),
                variavel,
                somarLancamentos(emAberto, this::despesaDoTotal),
                somarLancamentos(emAberto, this::aporte),
                saldoAtual);
    }

    private MesPrevisaoDTO projetarMes(CenarioPrevisao cenario, YearMonth mes, BigDecimal saldoInicial) {
        var inicio = mes.atDay(1);
        var fim = mes.atEndOfMonth();
        var agendados = cenario.agendadosPorMes().getOrDefault(mes, List.of());

        return montarMes(
                mes,
                cenario.base().receitaMedia().add(somarLancamentos(agendados, this::receitaDoTotal)),
                recorrentesSemLancamento(cenario, mes, inicio, fim),
                parcelasEntre(cenario, inicio, fim),
                cenario.variavel(),
                somarLancamentos(foraDasRepetidas(cenario, agendados), this::despesaDoTotal),
                cenario.base().aportesMedia().add(somarLancamentos(agendados, this::aporte)),
                saldoInicial);
    }

    private List<Lancamento> foraDasRepetidas(CenarioPrevisao cenario, List<Lancamento> agendados) {
        return agendados.stream()
                .filter(lancamento -> {
                    var descricao = TextoUtil.normalizar(lancamento.getDescricao());
                    return !cenario.despesasRepetidasNaBase().contains(descricao) || cenario.nomesDasRecorrentes().contains(descricao);
                })
                .toList();
    }

    private MesPrevisaoDTO montarMes(YearMonth mes, BigDecimal receita, BigDecimal recorrentes, BigDecimal parcelas, BigDecimal variavel, BigDecimal agendados, BigDecimal aportes, BigDecimal saldoInicial) {
        var despesa = ValorUtil.dinheiro(recorrentes).add(ValorUtil.dinheiro(parcelas)).add(ValorUtil.dinheiro(variavel)).add(ValorUtil.dinheiro(agendados));
        var resultado = ValorUtil.dinheiro(receita).subtract(despesa).subtract(ValorUtil.dinheiro(aportes));

        return new MesPrevisaoDTO(
                mes,
                MesDoAno.rotulo(mes),
                ValorUtil.dinheiro(receita),
                ValorUtil.dinheiro(recorrentes),
                ValorUtil.dinheiro(parcelas),
                ValorUtil.dinheiro(variavel),
                ValorUtil.dinheiro(agendados),
                despesa,
                ValorUtil.dinheiro(aportes),
                resultado,
                saldoInicial.add(resultado));
    }

    private BigDecimal recorrentesSemLancamento(CenarioPrevisao cenario, YearMonth mes, LocalDate inicio, LocalDate fim) {
        var semLancamento = cenario.recorrentes().stream()
                .filter(despesa -> !cenario.despesasLancadas().contem(despesa, mes))
                .toList();

        return somarRecorrentes(semLancamento, inicio, fim);
    }

    private Set<String> despesasRepetidas(List<YearMonth> mesesDaBase, List<Lancamento> lancamentos) {
        return mesesDaBase.stream()
                .map(mes -> lancamentos.stream()
                        .filter(this::despesaDoTotal)
                        .filter(lancamento -> YearMonth.from(lancamento.getData()).equals(mes))
                        .map(lancamento -> TextoUtil.normalizar(lancamento.getDescricao()))
                        .collect(Collectors.toSet()))
                .reduce((acumuladas, doMes) -> acumuladas.stream().filter(doMes::contains).collect(Collectors.toSet()))
                .orElse(Set.of());
    }

    private Map<YearMonth, List<Lancamento>> agendadosPorMes(List<Lancamento> lancamentos) {
        return lancamentos.stream()
                .filter(lancamento -> lancamento.getSituacao() != SituacaoLancamento.PAGO)
                .filter(this::foraDeFaturaPaga)
                .collect(Collectors.groupingBy(lancamento -> YearMonth.from(lancamento.getData())));
    }

    private BigDecimal parcelasEntre(CenarioPrevisao cenario, LocalDate inicio, LocalDate fim) {
        if (inicio.isAfter(fim)) return BigDecimal.ZERO;

        return ValorUtil.somar(cenario.parcelas().subMap(inicio, true, fim, true).values().stream());
    }

    private BigDecimal somarRecorrentes(Collection<Recorrente> recorrentes, LocalDate inicio, LocalDate fim) {
        return ValorUtil.somar(recorrentes.stream()
                .map(despesa -> despesa.getValor().multiply(BigDecimal.valueOf(ocorrenciasEntre(despesa, inicio, fim)))));
    }

    private long ocorrenciasEntre(Recorrente despesa, LocalDate inicio, LocalDate fim) {
        var dia = despesa.getDiaVencimento();
        var frequencia = despesa.getFrequencia();
        var ocorrencias = 0L;

        for (var vencimento = frequencia.ocorrenciaAnterior(despesa.getProximoVencimento(), dia); !vencimento.isBefore(inicio); vencimento = frequencia.ocorrenciaAnterior(vencimento, dia)) {
            if (!vencimento.isAfter(fim)) ocorrencias++;
        }

        for (var vencimento = despesa.getProximoVencimento(); !vencimento.isAfter(fim); vencimento = frequencia.proximaOcorrencia(vencimento, dia)) {
            if (!vencimento.isBefore(inicio)) ocorrencias++;
        }

        return ocorrencias;
    }

    private BigDecimal somarLancamentos(List<Lancamento> lancamentos, Predicate<Lancamento> criterio) {
        return ValorUtil.somar(lancamentos.stream()
                .filter(criterio)
                .map(Lancamento::getValor));
    }

    private boolean receitaDoTotal(Lancamento lancamento) {
        return lancamento.getTipo() == TipoLancamento.RECEITA && pesaNoTotal(lancamento.getConta());
    }

    private boolean despesaDoTotal(Lancamento lancamento) {
        return lancamento.getTipo() == TipoLancamento.DESPESA && lancamento.getParcelaPaga() == null && (pesaNoTotal(lancamento.getConta()) || noCredito(lancamento.getCartao()));
    }

    private boolean aporte(Lancamento lancamento) {
        return lancamento.getTipo() == TipoLancamento.TRANSFERENCIA && pesaNoTotal(lancamento.getConta()) && !pesaNoTotal(lancamento.getContaDestino());
    }

    private boolean foraDeFaturaPaga(Lancamento lancamento) {
        return lancamento.getDataPagamentoFatura() == null;
    }

    private boolean pesaNoTotal(Conta conta) {
        return conta != null && conta.getSituacao() == Situacao.ATIVO && Boolean.TRUE.equals(conta.getIncluirNoTotal());
    }

    private boolean noCredito(Cartao cartao) {
        return cartao != null && cartao.getTipo() == TipoCartao.CREDITO;
    }

    private boolean entre(LocalDate data, LocalDate inicio, LocalDate fim) {
        return !data.isBefore(inicio) && !data.isAfter(fim);
    }

    private BigDecimal media(BigDecimal total) {
        return ValorUtil.dinheiro(total.divide(BigDecimal.valueOf(MESES_DA_BASE), 10, RoundingMode.HALF_UP));
    }
}