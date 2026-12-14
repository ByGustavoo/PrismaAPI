package br.com.prismaapi.service.previsao;

import br.com.prismaapi.enums.MesDoAno;
import br.com.prismaapi.enums.Situacao;
import br.com.prismaapi.enums.SituacaoLancamento;
import br.com.prismaapi.enums.SituacaoRecorrente;
import br.com.prismaapi.enums.TipoLancamento;
import br.com.prismaapi.enums.TipoRecorrente;
import br.com.prismaapi.exceptions.RequisicaoInvalidaException;
import br.com.prismaapi.model.dto.previsao.BaseCalculoPrevisaoDTO;
import br.com.prismaapi.model.dto.previsao.CenarioPrevisao;
import br.com.prismaapi.model.dto.previsao.GastoVariavelDoCartao;
import br.com.prismaapi.model.dto.previsao.MenorSaldoDTO;
import br.com.prismaapi.model.dto.previsao.MesPrevisaoDTO;
import br.com.prismaapi.model.dto.previsao.PrevisaoDTO;
import br.com.prismaapi.model.dto.recorrente.RecorrentesLancadasPorMes;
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
import java.util.NavigableMap;
import java.util.Set;
import java.util.TreeMap;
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

    @Cacheable("previsao")
    @Transactional(readOnly = true)
    public PrevisaoDTO prever(Integer meses) {
        log.info("Calculando a previsão... - Meses: {}", meses);
        var horizonte = horizonte(meses);
        var hoje = LocalDate.now();
        var mesAtual = YearMonth.from(hoje);
        var mesesDaBase = mesesDaBase(mesAtual);
        var fim = mesAtual.plusMonths(horizonte).atEndOfMonth();

        var recorrentes = recorrenteRepository.buscarComOrigemECategoria();
        var lancamentos = lancamentoRepository.buscarComOrigemEntre(mesesDaBase.getFirst().atDay(1), fim);
        var cenario = cenario(mesesDaBase, lancamentos, despesasDoTotal(recorrentes), hoje, fim);

        var saldoAtual = ValorUtil.dinheiro(contaRepository.somarSaldoDoTotal());
        var receitasRecorrentes = receitasAReceber(recorrentes, lancamentos, hoje);
        var restanteMesAtual = projetarRestante(cenario, emAbertoNoMes(mesAtual), receitasRecorrentes, hoje, saldoAtual);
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

    private CenarioPrevisao cenario(List<YearMonth> mesesDaBase, List<Lancamento> lancamentos, List<Recorrente> recorrentes, LocalDate hoje, LocalDate fim) {
        var daBase = lancamentosDaBase(mesesDaBase, lancamentos);
        var base = base(mesesDaBase, daBase, recorrentes);
        var variavel = base.despesaMedia().subtract(base.recorrentesMedia()).max(BigDecimal.ZERO);
        var variaveisNoCartao = previsaoCartaoService.variaveisPorCartao(despesasDaBase(daBase), recorrentesPorCartao(mesesDaBase, recorrentes), variavel, MESES_DA_BASE);
        var futuros = foraDasRepetidas(lancamentos, despesasRepetidas(mesesDaBase, lancamentos), nomes(recorrentes), YearMonth.from(hoje));

        return new CenarioPrevisao(
                agendadosPorMes(futuros),
                recorrentesPorSaida(recorrentes, lancamentos, hoje, fim),
                faturaService.parcelasPorDataDePagamento(hoje),
                previsaoCartaoService.comprasPorVencimento(futuros, variaveisNoCartao, hoje, fim),
                base,
                variavel.subtract(ValorUtil.somar(variaveisNoCartao.stream().map(GastoVariavelDoCartao::mensal))));
    }

    private List<Recorrente> despesasDoTotal(List<Recorrente> recorrentes) {
        return recorrentes.stream()
                .filter(recorrente -> ativa(recorrente, TipoRecorrente.DESPESA))
                .filter(despesa -> pesaNoTotal(despesa.getConta()) || previsaoCartaoService.noCredito(despesa.getCartao()))
                .toList();
    }

    private BigDecimal receitasAReceber(List<Recorrente> recorrentes, List<Lancamento> lancamentos, LocalDate hoje) {
        var lancadas = RecorrentesLancadasPorMes.de(TipoLancamento.RECEITA, lancamentos);
        var mes = YearMonth.from(hoje);

        var aReceber = recorrentes.stream()
                .filter(recorrente -> ativa(recorrente, TipoRecorrente.RECEITA))
                .filter(receita -> pesaNoTotal(receita.getConta()))
                .filter(receita -> !lancadas.contem(receita, mes))
                .toList();

        return somarRecorrentes(aReceber, hoje.plusDays(1), mes.atEndOfMonth());
    }

    private NavigableMap<LocalDate, BigDecimal> recorrentesPorSaida(List<Recorrente> recorrentes, List<Lancamento> lancamentos, LocalDate hoje, LocalDate fim) {
        var saidas = new TreeMap<LocalDate, BigDecimal>();
        var lancadas = RecorrentesLancadasPorMes.de(TipoLancamento.DESPESA, lancamentos);

        recorrentes.forEach(despesa -> ocorrenciasEntre(despesa, hoje.plusDays(1), fim)
                .stream()
                .filter(vencimento -> !lancadas.contem(despesa, YearMonth.from(vencimento)))
                .forEach(vencimento -> saidas.merge(dataDaSaida(despesa, vencimento), despesa.getValor(), BigDecimal::add)));

        return saidas;
    }

    private LocalDate dataDaSaida(Recorrente despesa, LocalDate vencimento) {
        return previsaoCartaoService.noCredito(despesa.getCartao()) ? faturaService.vencimentoDaCompra(despesa.getCartao(), vencimento) : vencimento;
    }

    private List<Lancamento> emAbertoNoMes(YearMonth mes) {
        return lancamentoRepository.buscarNaoPagosAte(mes.atEndOfMonth())
                .stream()
                .filter(lancamento -> !previsaoCartaoService.compraNoCredito(lancamento))
                .toList();
    }

    private int horizonte(Integer meses) {
        var horizonte = meses != null ? meses : 6;

        if (horizonte < 1 || horizonte > 36) {
            log.warn("Informe um horizonte entre 1 e 36 meses!");
            throw new RequisicaoInvalidaException("Informe um horizonte entre 1 e 36 meses!");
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

    private List<Lancamento> lancamentosDaBase(List<YearMonth> mesesDaBase, List<Lancamento> lancamentos) {
        return lancamentos.stream()
                .filter(lancamento -> entre(lancamento.getData(), mesesDaBase.getFirst().atDay(1), mesesDaBase.getLast().atEndOfMonth()))
                .toList();
    }

    private List<Lancamento> despesasDaBase(List<Lancamento> lancamentosDaBase) {
        return lancamentosDaBase.stream().filter(this::despesaDoTotal).toList();
    }

    private BaseCalculoPrevisaoDTO base(List<YearMonth> mesesDaBase, List<Lancamento> daBase, List<Recorrente> recorrentes) {
        return new BaseCalculoPrevisaoDTO(
                mesesDaBase.stream().map(YearMonth::toString).toList(),
                media(somarLancamentos(daBase, this::receitaDoTotal)),
                media(somarLancamentos(daBase, this::despesaDoTotal)),
                media(recorrentesNaBase(mesesDaBase, recorrentes)),
                media(somarLancamentos(daBase, this::aporte)));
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

    private MesPrevisaoDTO projetarRestante(CenarioPrevisao cenario, List<Lancamento> emAberto, BigDecimal receitasRecorrentes, LocalDate hoje, BigDecimal saldoAtual) {
        var mes = YearMonth.from(hoje);
        var fim = mes.atEndOfMonth();

        var diasRestantes = BigDecimal.valueOf(mes.lengthOfMonth() - hoje.getDayOfMonth());
        var variavel = cenario.variavel().multiply(diasRestantes).divide(BigDecimal.valueOf(mes.lengthOfMonth()), 10, RoundingMode.HALF_UP);

        return montarMes(
                mes,
                somarLancamentos(emAberto, this::receitaDoTotal).add(receitasRecorrentes),
                somarEntre(cenario.recorrentes(), hoje.plusDays(1), fim),
                somarEntre(cenario.parcelas(), hoje.plusDays(1), fim),
                somarEntre(cenario.comprasCartao(), hoje, fim),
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
                somarEntre(cenario.recorrentes(), inicio, fim),
                somarEntre(cenario.parcelas(), inicio, fim),
                somarEntre(cenario.comprasCartao(), inicio, fim),
                cenario.variavel(),
                somarLancamentos(agendados, this::despesaDoTotal),
                cenario.base().aportesMedia().add(somarLancamentos(agendados, this::aporte)),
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

    private MesPrevisaoDTO montarMes(YearMonth mes, BigDecimal receita, BigDecimal recorrentes, BigDecimal parcelas, BigDecimal comprasCartao, BigDecimal variavel, BigDecimal agendados, BigDecimal aportes, BigDecimal saldoInicial) {
        var despesa = ValorUtil.somar(Stream.of(recorrentes, parcelas, comprasCartao, variavel, agendados).map(ValorUtil::dinheiro));
        var resultado = ValorUtil.dinheiro(receita).subtract(despesa).subtract(ValorUtil.dinheiro(aportes));

        return new MesPrevisaoDTO(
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
                .filter(lancamento -> !previsaoCartaoService.compraNoCredito(lancamento))
                .collect(Collectors.groupingBy(lancamento -> YearMonth.from(lancamento.getData())));
    }

    private BigDecimal somarEntre(NavigableMap<LocalDate, BigDecimal> valores, LocalDate inicio, LocalDate fim) {
        if (inicio.isAfter(fim)) return BigDecimal.ZERO;

        return ValorUtil.somar(valores.subMap(inicio, true, fim, true).values().stream());
    }

    private BigDecimal somarRecorrentes(Collection<Recorrente> recorrentes, LocalDate inicio, LocalDate fim) {
        return ValorUtil.somar(recorrentes.stream()
                .map(recorrente -> recorrente.getValor().multiply(BigDecimal.valueOf(ocorrenciasEntre(recorrente, inicio, fim).size()))));
    }

    private List<LocalDate> ocorrenciasEntre(Recorrente recorrente, LocalDate inicio, LocalDate fim) {
        var dia = recorrente.getDiaVencimento();
        var frequencia = recorrente.getFrequencia();
        var ocorrencias = new ArrayList<LocalDate>();

        for (var vencimento = frequencia.ocorrenciaAnterior(recorrente.getProximoVencimento(), dia); !vencimento.isBefore(inicio); vencimento = frequencia.ocorrenciaAnterior(vencimento, dia)) {
            if (!vencimento.isAfter(fim)) ocorrencias.add(vencimento);
        }

        for (var vencimento = recorrente.getProximoVencimento(); !vencimento.isAfter(fim); vencimento = frequencia.proximaOcorrencia(vencimento, dia)) {
            if (!vencimento.isBefore(inicio)) ocorrencias.add(vencimento);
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
        return lancamento.getTipo() == TipoLancamento.DESPESA && lancamento.getParcelaPaga() == null && (pesaNoTotal(lancamento.getConta()) || previsaoCartaoService.noCredito(lancamento.getCartao()));
    }

    private boolean aporte(Lancamento lancamento) {
        return lancamento.getTipo() == TipoLancamento.TRANSFERENCIA && pesaNoTotal(lancamento.getConta()) && !pesaNoTotal(lancamento.getContaDestino());
    }

    private boolean ativa(Recorrente recorrente, TipoRecorrente tipo) {
        return recorrente.getTipo() == tipo && recorrente.getSituacao() == SituacaoRecorrente.ATIVO;
    }

    private boolean pesaNoTotal(Conta conta) {
        return conta != null && conta.getSituacao() == Situacao.ATIVO && Boolean.TRUE.equals(conta.getIncluirNoTotal());
    }

    private boolean entre(LocalDate data, LocalDate inicio, LocalDate fim) {
        return !data.isBefore(inicio) && !data.isAfter(fim);
    }

    private BigDecimal media(BigDecimal total) {
        return ValorUtil.dinheiro(total.divide(BigDecimal.valueOf(MESES_DA_BASE), 10, RoundingMode.HALF_UP));
    }
}