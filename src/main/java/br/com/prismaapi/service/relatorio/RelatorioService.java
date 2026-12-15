package br.com.prismaapi.service.relatorio;

import br.com.prismaapi.enums.GrupoOrigem;
import br.com.prismaapi.enums.MesDoAno;
import br.com.prismaapi.enums.TipoLancamento;
import br.com.prismaapi.model.dto.dashboard.LinhaDoSaldo;
import br.com.prismaapi.model.dto.dashboard.fluxo.FluxoResponseDTO;
import br.com.prismaapi.model.dto.dashboard.gasto.categoria.GastoCategoriaResponseDTO;
import br.com.prismaapi.model.dto.dashboard.projection.MovimentoDiarioProjecao;
import br.com.prismaapi.model.dto.dashboard.saldo.SaldoResponseDTO;
import br.com.prismaapi.model.dto.dashboard.variacao.VariacaoResponseDTO;
import br.com.prismaapi.model.dto.relatorio.BaldeRelatorio;
import br.com.prismaapi.model.dto.relatorio.GastoOrigemResponseDTO;
import br.com.prismaapi.model.dto.relatorio.PatrimonioResponseDTO;
import br.com.prismaapi.model.dto.relatorio.RelatorioRequestDTO;
import br.com.prismaapi.model.dto.relatorio.RelatorioResponseDTO;
import br.com.prismaapi.model.dto.relatorio.projection.GastoOrigemProjecao;
import br.com.prismaapi.model.mapper.categoria.CategoriaMapper;
import br.com.prismaapi.repository.lancamento.LancamentoRepository;
import br.com.prismaapi.service.investimento.InvestimentoService;
import br.com.prismaapi.service.saldo.SaldoService;
import br.com.prismaapi.util.ValorUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class RelatorioService {

    private final SaldoService saldoService;
    private final CategoriaMapper categoriaMapper;
    private final InvestimentoService investimentoService;
    private final LancamentoRepository lancamentoRepository;
    private static final DateTimeFormatter FORMATO_DO_DIA = DateTimeFormatter.ofPattern("dd/MM");

    @Cacheable("relatorios")
    @Transactional(readOnly = true)
    public RelatorioResponseDTO resumir(RelatorioRequestDTO relatorioRequestDTO) {
        log.info("Resumindo o relatório... - Data Inicial: {} - Data Final: {}", relatorioRequestDTO.dataInicial(), relatorioRequestDTO.dataFinal());

        var hoje = LocalDate.now();
        var dataInicial = relatorioRequestDTO.dataInicial();
        var dataFinal = relatorioRequestDTO.dataFinal();
        var dias = ChronoUnit.DAYS.between(dataInicial, dataFinal) + 1;
        var fimAnterior = dataInicial.minusDays(1);
        var inicioAnterior = fimAnterior.minusDays(dias - 1);

        var resumo = lancamentoRepository.resumirPeriodos(dataInicial, dataFinal, inicioAnterior, fimAnterior);
        var receitas = ValorUtil.dinheiro(resumo.receitas());
        var despesas = ValorUtil.dinheiro(resumo.despesas());

        var baldes = baldes(dataInicial, dataFinal, dias);
        var mesesDoPatrimonio = mesesDoPatrimonio(dataInicial, dataFinal);
        var linhaDoSaldo = saldoService.linhaDoSaldo(datasDoSaldo(baldes, mesesDoPatrimonio, hoje), hoje);

        return new RelatorioResponseDTO(
                dataInicial,
                dataFinal,
                receitas,
                despesas,
                receitas.subtract(despesas),
                investidoNoPeriodo(dataInicial, dataFinal),
                VariacaoResponseDTO.entre(receitas, ValorUtil.dinheiro(resumo.receitasAnteriores())),
                VariacaoResponseDTO.entre(despesas, ValorUtil.dinheiro(resumo.despesasAnteriores())),
                resumo.quantidade().intValue(),
                porCategoria(TipoLancamento.DESPESA, dataInicial, dataFinal, despesas),
                porCategoria(TipoLancamento.RECEITA, dataInicial, dataFinal, receitas),
                fluxoCaixa(baldes, dataInicial, dataFinal),
                despesasPorOrigem(dataInicial, dataFinal, despesas),
                saldos(baldes, linhaDoSaldo),
                patrimonio(mesesDoPatrimonio, linhaDoSaldo, hoje));
    }

    private BigDecimal investidoNoPeriodo(LocalDate inicio, LocalDate fim) {
        return ValorUtil.dinheiro(ValorUtil.zeroSeNulo(lancamentoRepository.somarInvestidoNoPeriodo(inicio, fim)));
    }

    private List<BaldeRelatorio> baldes(LocalDate inicio, LocalDate fim, long dias) {
        if (dias <= 10) return baldesDiarios(inicio, fim);
        if (dias <= 45) return baldesSemanais(inicio, fim);

        return baldesMensais(inicio, fim);
    }

    private List<BaldeRelatorio> baldesDiarios(LocalDate inicio, LocalDate fim) {
        var baldes = new ArrayList<BaldeRelatorio>();

        for (var dia = inicio; !dia.isAfter(fim); dia = dia.plusDays(1)) {
            baldes.add(new BaldeRelatorio(dia.format(FORMATO_DO_DIA), dia, dia));
        }

        return baldes;
    }

    private List<BaldeRelatorio> baldesSemanais(LocalDate inicio, LocalDate fim) {
        var baldes = new ArrayList<BaldeRelatorio>();

        for (var comeco = inicio; !comeco.isAfter(fim); comeco = comeco.plusWeeks(1)) {
            var termino = comeco.plusDays(6);
            baldes.add(new BaldeRelatorio(comeco.format(FORMATO_DO_DIA), comeco, termino.isAfter(fim) ? fim : termino));
        }

        return baldes;
    }

    private List<BaldeRelatorio> baldesMensais(LocalDate inicio, LocalDate fim) {
        var baldes = new ArrayList<BaldeRelatorio>();

        for (var mes = YearMonth.from(inicio); !mes.isAfter(YearMonth.from(fim)); mes = mes.plusMonths(1)) {
            var comeco = mes.atDay(1).isBefore(inicio) ? inicio : mes.atDay(1);
            var termino = mes.atEndOfMonth().isAfter(fim) ? fim : mes.atEndOfMonth();
            baldes.add(new BaldeRelatorio(MesDoAno.rotulo(mes), comeco, termino));
        }

        return baldes;
    }

    private List<LocalDate> datasDoSaldo(List<BaldeRelatorio> baldes, List<YearMonth> mesesDoPatrimonio, LocalDate hoje) {
        var datas = new ArrayList<LocalDate>();

        baldes.forEach(balde -> datas.add(balde.fim()));
        mesesDoPatrimonio.forEach(mes -> datas.add(fechamento(mes, hoje)));

        return datas;
    }

    private List<SaldoResponseDTO> saldos(List<BaldeRelatorio> baldes, LinhaDoSaldo linhaDoSaldo) {
        return baldes.stream()
                .map(balde -> new SaldoResponseDTO(balde.rotulo(), ValorUtil.dinheiro(linhaDoSaldo.em(balde.fim()))))
                .toList();
    }

    private List<YearMonth> mesesDoPatrimonio(LocalDate inicio, LocalDate fim) {
        var ultimoMes = YearMonth.from(fim);
        var quantidade = Math.max(YearMonth.from(inicio).until(ultimoMes, ChronoUnit.MONTHS) + 1, 6);

        return Stream.iterate(ultimoMes.minusMonths(quantidade - 1), mes -> mes.plusMonths(1))
                .limit(quantidade)
                .toList();
    }

    private List<GastoCategoriaResponseDTO> porCategoria(TipoLancamento tipo, LocalDate inicio, LocalDate fim, BigDecimal total) {
        return lancamentoRepository.agruparPorCategoria(tipo, inicio, fim)
                .stream()
                .map(grupo -> new GastoCategoriaResponseDTO(
                        categoriaMapper.toDTO(grupo.categoria()),
                        ValorUtil.dinheiro(grupo.valor()),
                        ValorUtil.fracao(grupo.valor(), total)))
                .toList();
    }

    private List<FluxoResponseDTO> fluxoCaixa(List<BaldeRelatorio> baldes, LocalDate inicio, LocalDate fim) {
        var movimentos = lancamentoRepository.agruparReceitasEDespesasPorDia(inicio, fim);

        return baldes.stream()
                .map(balde -> new FluxoResponseDTO(
                        balde.rotulo(),
                        somarNoBalde(movimentos, balde, TipoLancamento.RECEITA),
                        somarNoBalde(movimentos, balde, TipoLancamento.DESPESA)))
                .toList();
    }

    private List<GastoOrigemResponseDTO> despesasPorOrigem(LocalDate inicio, LocalDate fim, BigDecimal total) {
        return lancamentoRepository.agruparDespesasPorOrigem(inicio, fim)
                .stream()
                .map(gasto -> gastoDaOrigem(gasto, total))
                .toList();
    }

    private GastoOrigemResponseDTO gastoDaOrigem(GastoOrigemProjecao gasto, BigDecimal total) {
        var valor = ValorUtil.dinheiro(gasto.valor());
        var fracao = ValorUtil.fracao(gasto.valor(), total);

        if (gasto.idConta() != null) return new GastoOrigemResponseDTO(gasto.idConta(), gasto.nomeConta(), GrupoOrigem.CONTA, valor, fracao);

        return new GastoOrigemResponseDTO(gasto.idCartao(), gasto.nomeCartao(), GrupoOrigem.CARTAO, valor, fracao);
    }

    private List<PatrimonioResponseDTO> patrimonio(List<YearMonth> meses, LinhaDoSaldo linhaDoSaldo, LocalDate hoje) {
        return investimentoService.evolucaoNosMeses(meses)
                .stream()
                .map(carteira -> {
                    var contas = ValorUtil.dinheiro(linhaDoSaldo.em(fechamento(carteira.mes(), hoje)));
                    return new PatrimonioResponseDTO(carteira.mes(), carteira.rotulo(), contas, carteira.valor(), contas.add(carteira.valor()));
                })
                .toList();
    }

    private BigDecimal somarNoBalde(List<MovimentoDiarioProjecao> movimentos, BaldeRelatorio balde, TipoLancamento tipo) {
        return ValorUtil.dinheiro(ValorUtil.somar(movimentos.stream()
                .filter(movimento -> movimento.tipo() == tipo)
                .filter(movimento -> balde.contem(movimento.data()))
                .map(MovimentoDiarioProjecao::valor)));
    }

    private LocalDate fechamento(YearMonth mes, LocalDate hoje) {
        return mes.equals(YearMonth.from(hoje)) ? hoje : mes.atEndOfMonth();
    }
}