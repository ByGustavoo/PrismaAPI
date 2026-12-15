package br.com.prismaapi.service.retrospectiva;

import br.com.prismaapi.enums.MesDoAno;
import br.com.prismaapi.enums.SituacaoMeta;
import br.com.prismaapi.enums.TipoLancamento;
import br.com.prismaapi.exceptions.RequisicaoInvalidaException;
import br.com.prismaapi.model.dto.compraparcelada.ParcelaResponseDTO;
import br.com.prismaapi.model.dto.compraparcelada.PlanoCompraParceladaResponseDTO;
import br.com.prismaapi.model.dto.dashboard.LinhaDoSaldo;
import br.com.prismaapi.model.dto.dashboard.gasto.categoria.GastoCategoriaResponseDTO;
import br.com.prismaapi.model.dto.dashboard.projection.MovimentoDiarioProjecao;
import br.com.prismaapi.model.dto.dashboard.variacao.VariacaoResponseDTO;
import br.com.prismaapi.model.dto.investimento.PontoEvolucaoResponseDTO;
import br.com.prismaapi.model.dto.retrospectiva.CompraQuitadaResponseDTO;
import br.com.prismaapi.model.dto.retrospectiva.ConclusoesRetrospectivaResponseDTO;
import br.com.prismaapi.model.dto.retrospectiva.DiaMaisCaroResponseDTO;
import br.com.prismaapi.model.dto.retrospectiva.GastoDoDiaResponseDTO;
import br.com.prismaapi.model.dto.retrospectiva.MesRetrospectivaResponseDTO;
import br.com.prismaapi.model.dto.retrospectiva.MetaCompradaResponseDTO;
import br.com.prismaapi.model.dto.retrospectiva.NumerosRetrospectivaResponseDTO;
import br.com.prismaapi.model.dto.retrospectiva.PatrimonioRetrospectivaResponseDTO;
import br.com.prismaapi.model.dto.retrospectiva.RetrospectivaResponseDTO;
import br.com.prismaapi.model.entity.metapreco.MetaPreco;
import br.com.prismaapi.model.mapper.categoria.CategoriaMapper;
import br.com.prismaapi.repository.lancamento.LancamentoRepository;
import br.com.prismaapi.repository.meta.MetaRepository;
import br.com.prismaapi.repository.metapreco.MetaPrecoRepository;
import br.com.prismaapi.service.compraparcelada.CompraParceladaService;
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
import java.time.Year;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class RetrospectivaService {

    private final SaldoService saldoService;
    private final MetaRepository metaRepository;
    private final CategoriaMapper categoriaMapper;
    private final InvestimentoService investimentoService;
    private final MetaPrecoRepository metaPrecoRepository;
    private final LancamentoRepository lancamentoRepository;
    private final CompraParceladaService compraParceladaService;

    @Cacheable("retrospectivas")
    @Transactional(readOnly = true)
    public RetrospectivaResponseDTO buscar(Integer ano) {
        log.info("Buscando a retrospectiva do ano... - Ano: {}", ano);

        var hoje = LocalDate.now();
        if (ano > hoje.getYear()) throw new RequisicaoInvalidaException("A retrospectiva de um ano que ainda não começou não existe!");

        var dataInicial = Year.of(ano).atDay(1);
        var emAndamento = ano == hoje.getYear();
        var dataFinal = emAndamento ? hoje : Year.of(ano).atMonth(12).atEndOfMonth();
        var movimentos = lancamentoRepository.agruparReceitasEDespesasPorDia(dataInicial, dataFinal);
        var mesesComLancamentos = mesesComLancamentos(movimentos).size();

        if (mesesComLancamentos < 3) {
            return new RetrospectivaResponseDTO(ano, dataInicial, dataFinal, emAndamento, mesesComLancamentos, null, null, null, null, null, null, null);
        }

        var meses = meses(ano, movimentos, hoje);

        return new RetrospectivaResponseDTO(
                ano,
                dataInicial,
                dataFinal,
                emAndamento,
                mesesComLancamentos,
                numeros(dataInicial, dataFinal, movimentos),
                meses,
                melhorMes(meses),
                paraOndeFoi(dataInicial, dataFinal),
                diaMaisCaro(movimentos),
                concluido(dataInicial, dataFinal),
                patrimonio(ano, meses, hoje));
    }

    private Set<YearMonth> mesesComLancamentos(List<MovimentoDiarioProjecao> movimentos) {
        return movimentos.stream()
                .map(movimento -> YearMonth.from(movimento.data()))
                .collect(Collectors.toSet());
    }

    private NumerosRetrospectivaResponseDTO numeros(LocalDate inicio, LocalDate fim, List<MovimentoDiarioProjecao> movimentos) {
        var inicioAnterior = inicio.minusYears(1);
        var fimAnterior = fim.minusYears(1);
        var resumo = lancamentoRepository.resumirPeriodos(inicio, fim, inicioAnterior, fimAnterior);
        var entrou = ValorUtil.dinheiro(ValorUtil.zeroSeNulo(resumo.receitas()));
        var saiu = ValorUtil.dinheiro(ValorUtil.zeroSeNulo(resumo.despesas()));
        var comparavel = anoAnteriorComparavel(movimentos, inicioAnterior, fimAnterior);

        return new NumerosRetrospectivaResponseDTO(
                entrou,
                saiu,
                entrou.subtract(saiu),
                resumo.quantidade().intValue(),
                comparavel ? VariacaoResponseDTO.entre(entrou, anterior(resumo.receitasAnteriores())) : null,
                comparavel ? VariacaoResponseDTO.entre(saiu, anterior(resumo.despesasAnteriores())) : null);
    }

    private boolean anoAnteriorComparavel(List<MovimentoDiarioProjecao> movimentos, LocalDate inicioAnterior, LocalDate fimAnterior) {
        var mesesDoAno = mesesComLancamentos(movimentos).stream()
                .map(mes -> mes.minusYears(1))
                .collect(Collectors.toSet());
        var mesesDoAnterior = mesesComLancamentos(lancamentoRepository.agruparReceitasEDespesasPorDia(inicioAnterior, fimAnterior));

        return mesesDoAnterior.containsAll(mesesDoAno);
    }

    private BigDecimal anterior(BigDecimal valor) {
        return ValorUtil.dinheiro(ValorUtil.zeroSeNulo(valor));
    }

    private List<MesRetrospectivaResponseDTO> meses(Integer ano, List<MovimentoDiarioProjecao> movimentos, LocalDate hoje) {
        var meses = mesesDoAno(ano, hoje);
        var linhaDoSaldo = saldoService.linhaDoSaldo(meses.stream().map(mes -> fechamento(mes, hoje)).toList(), hoje);
        var carteira = carteiraPorMes(meses);

        return meses.stream()
                .map(mes -> mesDaRetrospectiva(mes, movimentos, linhaDoSaldo, carteira, hoje))
                .toList();
    }

    private List<YearMonth> mesesDoAno(Integer ano, LocalDate hoje) {
        var ultimo = ano == hoje.getYear() ? YearMonth.from(hoje) : Year.of(ano).atMonth(12);

        return Stream.iterate(Year.of(ano).atMonth(1), mes -> !mes.isAfter(ultimo), mes -> mes.plusMonths(1)).toList();
    }

    private Map<YearMonth, BigDecimal> carteiraPorMes(List<YearMonth> meses) {
        return investimentoService.evolucaoNosMeses(meses)
                .stream()
                .collect(Collectors.toMap(PontoEvolucaoResponseDTO::mes, PontoEvolucaoResponseDTO::valor, (primeiro, segundo) -> segundo));
    }

    private MesRetrospectivaResponseDTO mesDaRetrospectiva(YearMonth mes, List<MovimentoDiarioProjecao> movimentos, LinhaDoSaldo linhaDoSaldo, Map<YearMonth, BigDecimal> carteira, LocalDate hoje) {
        var entrou = somarNoMes(movimentos, mes, TipoLancamento.RECEITA);
        var saiu = somarNoMes(movimentos, mes, TipoLancamento.DESPESA);
        var saldo = ValorUtil.dinheiro(linhaDoSaldo.em(fechamento(mes, hoje)));

        return new MesRetrospectivaResponseDTO(
                mes,
                MesDoAno.rotulo(mes),
                entrou,
                saiu,
                entrou.subtract(saiu),
                saldo,
                saldo.add(carteira.getOrDefault(mes, BigDecimal.ZERO)),
                mes.isBefore(YearMonth.from(hoje)));
    }

    private BigDecimal somarNoMes(List<MovimentoDiarioProjecao> movimentos, YearMonth mes, TipoLancamento tipo) {
        return ValorUtil.dinheiro(ValorUtil.somar(movimentos.stream()
                .filter(movimento -> movimento.tipo() == tipo)
                .filter(movimento -> YearMonth.from(movimento.data()).equals(mes))
                .map(MovimentoDiarioProjecao::valor)));
    }

    private MesRetrospectivaResponseDTO melhorMes(List<MesRetrospectivaResponseDTO> meses) {
        return meses.stream()
                .filter(MesRetrospectivaResponseDTO::fechado)
                .filter(mes -> mes.entrou().signum() > 0 || mes.saiu().signum() > 0)
                .max(Comparator.comparing(MesRetrospectivaResponseDTO::sobrou))
                .orElse(null);
    }

    private List<GastoCategoriaResponseDTO> paraOndeFoi(LocalDate inicio, LocalDate fim) {
        var categorias = lancamentoRepository.agruparPorCategoria(TipoLancamento.DESPESA, inicio, fim);
        var total = ValorUtil.somar(categorias.stream().map(grupo -> grupo.valor()));

        if (categorias.isEmpty()) return null;

        return categorias.stream()
                .map(grupo -> new GastoCategoriaResponseDTO(
                        categoriaMapper.toDTO(grupo.categoria()),
                        ValorUtil.dinheiro(grupo.valor()),
                        ValorUtil.fracao(grupo.valor(), total)))
                .toList();
    }

    private DiaMaisCaroResponseDTO diaMaisCaro(List<MovimentoDiarioProjecao> movimentos) {
        return movimentos.stream()
                .filter(movimento -> movimento.tipo() == TipoLancamento.DESPESA)
                .max(Comparator.comparing(MovimentoDiarioProjecao::valor).thenComparing(MovimentoDiarioProjecao::data))
                .map(movimento -> new DiaMaisCaroResponseDTO(movimento.data(), ValorUtil.dinheiro(movimento.valor()), gastosDoDia(movimento.data())))
                .orElse(null);
    }

    private List<GastoDoDiaResponseDTO> gastosDoDia(LocalDate data) {
        return lancamentoRepository.buscarDespesasDoDia(data)
                .stream()
                .map(lancamento -> new GastoDoDiaResponseDTO(
                        lancamento.getId(),
                        lancamento.getDescricao(),
                        ValorUtil.dinheiro(lancamento.getValor()),
                        Optional.ofNullable(lancamento.getCategoria()).map(categoriaMapper::toDTO).orElse(null)))
                .toList();
    }

    private ConclusoesRetrospectivaResponseDTO concluido(LocalDate inicio, LocalDate fim) {
        var compras = comprasQuitadas(inicio, fim);
        var metas = metasCompradas(inicio, fim);

        if (compras.isEmpty() && metas.isEmpty()) return null;

        return new ConclusoesRetrospectivaResponseDTO(compras, metas);
    }

    private List<CompraQuitadaResponseDTO> comprasQuitadas(LocalDate inicio, LocalDate fim) {
        return compraParceladaService.listar(null)
                .stream()
                .filter(plano -> plano.parcelasRestantes() == 0)
                .map(plano -> compraQuitada(plano, fim))
                .flatMap(Optional::stream)
                .filter(compra -> !compra.quitadaEm().isBefore(inicio))
                .sorted(Comparator.comparing(CompraQuitadaResponseDTO::quitadaEm))
                .toList();
    }

    private Optional<CompraQuitadaResponseDTO> compraQuitada(PlanoCompraParceladaResponseDTO plano, LocalDate fim) {
        return plano.cronograma()
                .stream()
                .map(ParcelaResponseDTO::dataVencimento)
                .max(Comparator.naturalOrder())
                .filter(ultima -> !ultima.isAfter(Year.from(fim).atMonth(12).atEndOfMonth()))
                .map(ultima -> new CompraQuitadaResponseDTO(
                        plano.compra().id(),
                        plano.compra().descricao(),
                        plano.compra().valorTotal(),
                        plano.compra().parcelas(),
                        ultima.isAfter(fim) ? fim : ultima));
    }

    private List<MetaCompradaResponseDTO> metasCompradas(LocalDate inicio, LocalDate fim) {
        var fuso = ZoneId.systemDefault();
        var metas = metaRepository.findBySituacaoAndDataAtualizacaoBetweenOrderByDataAtualizacaoAsc(
                SituacaoMeta.COMPRADA,
                inicio.atStartOfDay(fuso).toOffsetDateTime(),
                fim.plusDays(1).atStartOfDay(fuso).toOffsetDateTime());

        if (metas.isEmpty()) return List.of();

        var precos = metaPrecoRepository.findByMetaIdInOrderByDataAscDataCriacaoAsc(metas.stream().map(meta -> meta.getId()).toList())
                .stream()
                .collect(Collectors.groupingBy(preco -> preco.getMeta().getId()));

        return metas.stream()
                .filter(meta -> precos.containsKey(meta.getId()))
                .map(meta -> metaComprada(meta.getId(), meta.getNome(), precos.get(meta.getId())))
                .toList();
    }

    private MetaCompradaResponseDTO metaComprada(UUID id, String nome, List<MetaPreco> precos) {
        return new MetaCompradaResponseDTO(id, nome, precos.getFirst().getPreco(), precos.getLast().getPreco());
    }

    private PatrimonioRetrospectivaResponseDTO patrimonio(Integer ano, List<MesRetrospectivaResponseDTO> meses, LocalDate hoje) {
        var dezembroAnterior = Year.of(ano - 1).atMonth(12);
        var saldoInicial = saldoService.linhaDoSaldo(List.of(dezembroAnterior.atEndOfMonth()), hoje).em(dezembroAnterior.atEndOfMonth());
        var carteiraInicial = carteiraPorMes(List.of(dezembroAnterior)).getOrDefault(dezembroAnterior, BigDecimal.ZERO);
        var ultimo = meses.getLast();
        var inicio = ValorUtil.dinheiro(saldoInicial.add(carteiraInicial));

        return new PatrimonioRetrospectivaResponseDTO(
                inicio,
                ultimo.patrimonio(),
                ultimo.patrimonio().subtract(inicio),
                ultimo.saldo(),
                ultimo.patrimonio().subtract(ultimo.saldo()));
    }

    private LocalDate fechamento(YearMonth mes, LocalDate hoje) {
        return mes.equals(YearMonth.from(hoje)) ? hoje : mes.atEndOfMonth();
    }
}