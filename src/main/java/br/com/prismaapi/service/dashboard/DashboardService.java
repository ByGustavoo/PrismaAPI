package br.com.prismaapi.service.dashboard;

import br.com.prismaapi.enums.MesDoAno;
import br.com.prismaapi.enums.TipoLancamento;
import br.com.prismaapi.model.dto.dashboard.DashboardRequestDTO;
import br.com.prismaapi.model.dto.dashboard.DashboardResponseDTO;
import br.com.prismaapi.model.dto.dashboard.LinhaDoSaldo;
import br.com.prismaapi.model.dto.dashboard.PeriodoDashboard;
import br.com.prismaapi.model.dto.dashboard.fluxo.FluxoResponseDTO;
import br.com.prismaapi.model.dto.dashboard.gasto.categoria.GastoCategoriaResponseDTO;
import br.com.prismaapi.model.dto.dashboard.gasto.diario.GastoDiarioResponseDTO;
import br.com.prismaapi.model.dto.dashboard.projection.MovimentoDiarioProjecao;
import br.com.prismaapi.model.dto.dashboard.saldo.SaldoResponseDTO;
import br.com.prismaapi.model.dto.dashboard.variacao.VariacaoResponseDTO;
import br.com.prismaapi.model.dto.investimento.PontoEvolucaoResponseDTO;
import br.com.prismaapi.model.dto.lancamento.LancamentoResponseDTO;
import br.com.prismaapi.model.mapper.categoria.CategoriaMapper;
import br.com.prismaapi.model.mapper.lancamento.LancamentoMapper;
import br.com.prismaapi.repository.lancamento.LancamentoRepository;
import br.com.prismaapi.service.fatura.FaturaService;
import br.com.prismaapi.service.investimento.InvestimentoService;
import br.com.prismaapi.service.saldo.SaldoService;
import br.com.prismaapi.util.ValorUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final SaldoService saldoService;
    private final FaturaService faturaService;
    private final CategoriaMapper categoriaMapper;
    private final LancamentoMapper lancamentoMapper;
    private final InvestimentoService investimentoService;
    private final LancamentoRepository lancamentoRepository;
    private final LivreParaGastarService livreParaGastarService;

    @Cacheable("dashboard")
    @Transactional(readOnly = true)
    public DashboardResponseDTO resumir(DashboardRequestDTO dashboardRequestDTO) {
        log.info("Resumindo o dashboard... - Data Inicial: {} - Data Final: {}", dashboardRequestDTO.dataInicial(), dashboardRequestDTO.dataFinal());

        var periodo = PeriodoDashboard.resolver(dashboardRequestDTO.dataInicial(), dashboardRequestDTO.dataFinal(), LocalDate.now());
        var anterior = periodo.anterior();
        var linhaDoSaldo = montarLinhaDoSaldo(periodo, anterior);
        var movimentosDaJanela = lancamentoRepository.agruparReceitasEDespesasPorDia(periodo.primeiroDiaDaJanela(), periodo.ultimoDiaDaJanela());

        var saldoAtual = linhaDoSaldo.em(periodo.dataDeCorte());
        var saldoAnterior = linhaDoSaldo.em(anterior.dataDeCorte());

        var resumo = lancamentoRepository.resumirPeriodos(periodo.primeiroDia(), periodo.ultimoDia(), anterior.primeiroDia(), anterior.ultimoDia());
        var receitas = ValorUtil.zeroSeNulo(resumo.receitas());
        var despesas = ValorUtil.zeroSeNulo(resumo.despesas());

        var carteiraNosCortes = carteiraNosCortes(periodo, anterior);
        var carteira = carteiraNosCortes.getFirst();
        var patrimonio = saldoAtual.add(carteira.valor());
        var patrimonioAnterior = saldoAnterior.add(carteiraNosCortes.getLast().valor());

        return new DashboardResponseDTO(
                periodo.dataInicial().toString(),
                periodo.dataFinal().toString(),
                ValorUtil.dinheiro(saldoAtual),
                VariacaoResponseDTO.entre(saldoAtual, saldoAnterior),
                ValorUtil.dinheiro(receitas),
                VariacaoResponseDTO.entre(receitas, ValorUtil.zeroSeNulo(resumo.receitasAnteriores())),
                ValorUtil.dinheiro(despesas),
                VariacaoResponseDTO.entre(despesas, ValorUtil.zeroSeNulo(resumo.despesasAnteriores())),
                ValorUtil.dinheiro(carteira.valor()),
                VariacaoResponseDTO.entre(carteira.valor(), carteira.aportado()),
                ValorUtil.dinheiro(patrimonio),
                VariacaoResponseDTO.entre(patrimonio, patrimonioAnterior),
                faturaService.faturaEmDestaque(periodo.dataFinal(), periodo.hoje()),
                periodo.mesCorrente() ? livreParaGastarService.calcular(saldoAtual, periodo.hoje()) : null,
                historicoSaldo(periodo, linhaDoSaldo),
                fluxoCaixa(periodo, movimentosDaJanela),
                gastoDiario(periodo, movimentosDaJanela),
                gastoPorCategoria(periodo, despesas),
                lancamentosRecentes(periodo));
    }

    private List<PontoEvolucaoResponseDTO> carteiraNosCortes(PeriodoDashboard periodo, PeriodoDashboard anterior) {
        return investimentoService.evolucaoNosMeses(List.of(YearMonth.from(periodo.dataDeCorte()), YearMonth.from(anterior.dataDeCorte())));
    }

    private LinhaDoSaldo montarLinhaDoSaldo(PeriodoDashboard periodo, PeriodoDashboard anterior) {
        var datasDeCorte = new ArrayList<LocalDate>();
        datasDeCorte.add(periodo.dataDeCorte());
        datasDeCorte.add(anterior.dataDeCorte());
        periodo.mesesDaJanela().forEach(mes -> datasDeCorte.add(periodo.dataDeCorte(mes)));

        return saldoService.linhaDoSaldo(datasDeCorte, periodo.hoje());
    }

    private List<SaldoResponseDTO> historicoSaldo(PeriodoDashboard periodo, LinhaDoSaldo linhaDoSaldo) {
        return periodo.mesesDaJanela().stream()
                .map(mes -> new SaldoResponseDTO(MesDoAno.rotulo(mes), ValorUtil.dinheiro(linhaDoSaldo.em(periodo.dataDeCorte(mes)))))
                .toList();
    }

    private List<FluxoResponseDTO> fluxoCaixa(PeriodoDashboard periodo, List<MovimentoDiarioProjecao> movimentos) {
        var totais = movimentos.stream()
                .collect(Collectors.groupingBy(
                        movimento -> YearMonth.from(movimento.data()),
                        Collectors.toMap(MovimentoDiarioProjecao::tipo, MovimentoDiarioProjecao::valor, BigDecimal::add)));

        return periodo.mesesDaJanela().stream()
                .map(mes -> fluxoDoMes(mes, totais.getOrDefault(mes, Map.of())))
                .toList();
    }

    private FluxoResponseDTO fluxoDoMes(YearMonth mes, Map<TipoLancamento, BigDecimal> totais) {
        return new FluxoResponseDTO(
                MesDoAno.rotulo(mes),
                ValorUtil.dinheiro(totais.get(TipoLancamento.RECEITA)),
                ValorUtil.dinheiro(totais.get(TipoLancamento.DESPESA)));
    }

    private List<GastoDiarioResponseDTO> gastoDiario(PeriodoDashboard periodo, List<MovimentoDiarioProjecao> movimentos) {
        var inicio = periodo.primeiroDiaDaJanela();
        var fim = periodo.ultimoDiaDaJanela();

        var gastos = movimentos.stream()
                .filter(movimento -> movimento.tipo() == TipoLancamento.DESPESA)
                .collect(Collectors.toMap(MovimentoDiarioProjecao::data, MovimentoDiarioProjecao::valor));

        var serie = new ArrayList<GastoDiarioResponseDTO>();
        for (var dia = inicio; !dia.isAfter(fim); dia = dia.plusDays(1)) {
            serie.add(new GastoDiarioResponseDTO(dia.toString(), ValorUtil.dinheiro(gastos.get(dia))));
        }
        return serie;
    }

    private List<GastoCategoriaResponseDTO> gastoPorCategoria(PeriodoDashboard periodo, BigDecimal totalDeDespesas) {
        return lancamentoRepository.agruparPorCategoria(TipoLancamento.DESPESA, periodo.primeiroDia(), periodo.ultimoDia())
                .stream()
                .map(gasto -> new GastoCategoriaResponseDTO(
                        categoriaMapper.toDTO(gasto.categoria()),
                        ValorUtil.dinheiro(gasto.valor()),
                        ValorUtil.fracao(gasto.valor(), totalDeDespesas)))
                .toList();
    }

    private List<LancamentoResponseDTO> lancamentosRecentes(PeriodoDashboard periodo) {
        return lancamentoRepository
                .buscarRecentes(periodo.primeiroDia(), periodo.ultimoDia(), PageRequest.ofSize(6))
                .stream()
                .map(lancamentoMapper::toDTO)
                .toList();
    }
}