package br.com.prismaapi.service.agenda;

import br.com.prismaapi.enums.SituacaoEventoAgenda;
import br.com.prismaapi.enums.SituacaoFatura;
import br.com.prismaapi.enums.SituacaoLancamento;
import br.com.prismaapi.enums.TipoEventoAgenda;
import br.com.prismaapi.enums.TipoLancamento;
import br.com.prismaapi.model.dto.agenda.EventoAgendaResponseDTO;
import br.com.prismaapi.model.dto.agenda.MovimentoDaAgenda;
import br.com.prismaapi.model.dto.agenda.PagamentoNaFatura;
import br.com.prismaapi.model.dto.fatura.FaturaCartaoResponseDTO;
import br.com.prismaapi.model.dto.recorrente.RecorrentesLancadas;
import br.com.prismaapi.model.entity.cartao.Cartao;
import br.com.prismaapi.model.entity.lancamento.Lancamento;
import br.com.prismaapi.model.entity.recorrente.Recorrente;
import br.com.prismaapi.repository.cartao.CartaoRepository;
import br.com.prismaapi.repository.lancamento.LancamentoRepository;
import br.com.prismaapi.repository.recorrente.RecorrenteRepository;
import br.com.prismaapi.service.fatura.FaturaService;
import br.com.prismaapi.service.previsao.MovimentosPrevistosService;
import br.com.prismaapi.util.ValorUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class EventosAgendaService {

    private final FaturaService faturaService;
    private final CartaoRepository cartaoRepository;
    private final LancamentoRepository lancamentoRepository;
    private final RecorrenteRepository recorrenteRepository;
    private final MovimentosPrevistosService movimentosPrevistosService;

    @Transactional(readOnly = true)
    public List<MovimentoDaAgenda> realizados(LocalDate inicio, LocalDate fim) {
        var pagos = lancamentoRepository.buscarPagosForaDoCartaoEntre(inicio, fim)
                .stream()
                .filter(lancamento -> valorNoTotal(lancamento).signum() != 0)
                .toList();

        var avulsos = pagos.stream()
                .filter(lancamento -> lancamento.getParcelaPaga() == null)
                .map(lancamento -> movimentoDoLancamento(lancamento, fim));

        var parcelas = pagos.stream()
                .filter(lancamento -> lancamento.getParcelaPaga() != null)
                .map(this::pagamentoDaParcela);

        var compras = lancamentoRepository.buscarPagosNaFaturaEntre(inicio, fim)
                .stream()
                .filter(compra -> movimentosPrevistosService.pesaNoTotal(compra.getContaPagamentoFatura()))
                .map(this::pagamentoDaCompra);

        return Stream.concat(avulsos, faturasPagas(Stream.concat(parcelas, compras).toList())).toList();
    }

    @Transactional(readOnly = true)
    public List<MovimentoDaAgenda> previstos(LocalDate hoje, LocalDate fim) {
        var recorrentes = recorrenteRepository.buscarComOrigemECategoria();
        var lancamentos = lancamentoRepository.buscarComOrigemEntre(hoje.withDayOfMonth(1).minusDays(3), fim.plusDays(3));
        var despesasLancadas = RecorrentesLancadas.de(TipoLancamento.DESPESA, lancamentos);
        var receitasLancadas = RecorrentesLancadas.de(TipoLancamento.RECEITA, lancamentos);

        var despesas = movimentosPrevistosService.despesasDoTotal(recorrentes)
                .stream()
                .collect(Collectors.partitioningBy(despesa -> despesa.getCartao() != null));

        return Stream.of(
                        emAberto(hoje, fim),
                        ocorrencias(movimentosPrevistosService.receitasDoTotal(recorrentes), receitasLancadas, hoje, fim),
                        ocorrencias(despesas.get(false), despesasLancadas, hoje, fim),
                        faturasAPagar(recorrentesPorFatura(despesas.get(true), despesasLancadas, hoje, fim), hoje, fim))
                .flatMap(Function.identity())
                .toList();
    }

    private Stream<MovimentoDaAgenda> emAberto(LocalDate hoje, LocalDate fim) {
        return movimentosPrevistosService.emAbertoNoMes(YearMonth.from(fim))
                .stream()
                .filter(lancamento -> valorNoTotal(lancamento).signum() != 0)
                .map(lancamento -> movimentoDoLancamento(lancamento, hoje));
    }

    private Stream<MovimentoDaAgenda> ocorrencias(List<Recorrente> recorrentes, RecorrentesLancadas lancadas, LocalDate hoje, LocalDate fim) {
        return recorrentes.stream()
                .flatMap(recorrente -> movimentosPrevistosService.aLancar(recorrente, lancadas, hoje, fim)
                        .stream()
                        .map(vencimento -> new MovimentoDaAgenda(vencimento, eventoDaRecorrente(recorrente))));
    }

    private Map<String, BigDecimal> recorrentesPorFatura(List<Recorrente> despesas, RecorrentesLancadas lancadas, LocalDate hoje, LocalDate fim) {
        var porFatura = new HashMap<String, BigDecimal>();

        despesas.stream()
                .filter(despesa -> faturaService.deCreditoComCiclo(despesa.getCartao()))
                .forEach(despesa -> movimentosPrevistosService.aLancar(despesa, lancadas, hoje, fim)
                        .forEach(vencimento -> porFatura.merge(idDaFatura(despesa.getCartao(), vencimento), despesa.getValor(), BigDecimal::add)));

        return porFatura;
    }

    private Stream<MovimentoDaAgenda> faturasAPagar(Map<String, BigDecimal> recorrentes, LocalDate hoje, LocalDate fim) {
        var cartoes = cartaoRepository.buscarComConta()
                .stream()
                .filter(faturaService::deCreditoComCiclo)
                .filter(movimentosPrevistosService::pagoPeloTotal)
                .toList();

        var faturas = faturaService.faturasRecentes(cartoes, hoje)
                .stream()
                .collect(Collectors.toMap(FaturaCartaoResponseDTO::id, Function.identity()));

        return cartoes.stream()
                .flatMap(cartao -> mesesComVencimento(cartao, hoje, fim).map(mes -> faturaAPagar(cartao, mes, faturas, recorrentes)))
                .filter(movimento -> movimento.valor().signum() < 0);
    }

    private MovimentoDaAgenda faturaAPagar(Cartao cartao, YearMonth mes, Map<String, FaturaCartaoResponseDTO> faturas, Map<String, BigDecimal> recorrentes) {
        var id = faturaService.idDaFatura(cartao, mes);
        var fatura = faturas.get(id);
        var recorrentesPrevistas = recorrentes.get(id);
        var restante = fatura != null ? fatura.valorRestante() : BigDecimal.ZERO;
        var fechada = fatura != null && fatura.situacao() == SituacaoFatura.FECHADA;

        return new MovimentoDaAgenda(faturaService.vencimento(cartao, mes), new EventoAgendaResponseDTO(
                TipoEventoAgenda.FATURA,
                nomeDaFatura(cartao),
                ValorUtil.dinheiro(restante.add(ValorUtil.zeroSeNulo(recorrentesPrevistas)).negate()),
                fechada ? SituacaoEventoAgenda.PENDENTE : SituacaoEventoAgenda.PREVISTO,
                false,
                null,
                recorrentesPrevistas,
                fatura != null ? rotaDaFatura(id) : "/faturas"));
    }

    private Stream<MovimentoDaAgenda> faturasPagas(Collection<PagamentoNaFatura> pagamentos) {
        return pagamentos.stream()
                .collect(Collectors.groupingBy(pagamento -> List.of(pagamento.data(), faturaService.idDaFatura(pagamento.cartao(), pagamento.mes()))))
                .values()
                .stream()
                .map(this::faturaPaga);
    }

    private MovimentoDaAgenda faturaPaga(List<PagamentoNaFatura> pagamentos) {
        var primeiro = pagamentos.getFirst();

        if (pagamentos.size() == 1 && primeiro.lancamento().getParcelaPaga() != null) {
            return movimentoDoLancamento(primeiro.lancamento(), primeiro.data());
        }

        return new MovimentoDaAgenda(primeiro.data(), new EventoAgendaResponseDTO(
                TipoEventoAgenda.FATURA,
                nomeDaFatura(primeiro.cartao()),
                ValorUtil.somarEmReais(pagamentos.stream().map(pagamento -> pagamento.lancamento().getValor())).negate(),
                SituacaoEventoAgenda.PAGO,
                false,
                null,
                null,
                rotaDaFatura(faturaService.idDaFatura(primeiro.cartao(), primeiro.mes()))));
    }

    private PagamentoNaFatura pagamentoDaParcela(Lancamento lancamento) {
        var pagamento = lancamento.getParcelaPaga();
        var compra = pagamento.getCompraParcelada();
        var mes = YearMonth.from(compra.getPrimeiroMes()).plusMonths(pagamento.getNumero() - 1L);

        return new PagamentoNaFatura(compra.getCartao(), mes, lancamento.getData(), lancamento);
    }

    private PagamentoNaFatura pagamentoDaCompra(Lancamento compra) {
        return new PagamentoNaFatura(
                compra.getCartao(),
                faturaService.mesDaFatura(compra.getCartao(), compra.getData()),
                compra.getDataPagamentoFatura(),
                compra);
    }

    private MovimentoDaAgenda movimentoDoLancamento(Lancamento lancamento, LocalDate hoje) {
        var emAberto = lancamento.getSituacao() != SituacaoLancamento.PAGO;
        var atrasado = emAberto && lancamento.getData().isBefore(hoje);

        return new MovimentoDaAgenda(atrasado ? hoje : lancamento.getData(), new EventoAgendaResponseDTO(
                TipoEventoAgenda.valueOf(lancamento.getTipo().name()),
                lancamento.getDescricao(),
                valorNoTotal(lancamento),
                atrasado ? SituacaoEventoAgenda.ATRASADO : SituacaoEventoAgenda.valueOf(lancamento.getSituacao().name()),
                lancamento.getRecorrente() != null,
                atrasado ? lancamento.getData() : null,
                null,
                "/lancamentos?editar=" + lancamento.getId()));
    }

    private EventoAgendaResponseDTO eventoDaRecorrente(Recorrente recorrente) {
        var tipo = TipoEventoAgenda.valueOf(recorrente.getTipo().name());

        return new EventoAgendaResponseDTO(
                tipo,
                recorrente.getDescricao(),
                tipo == TipoEventoAgenda.RECEITA ? recorrente.getValor() : recorrente.getValor().negate(),
                SituacaoEventoAgenda.PREVISTO,
                true,
                null,
                null,
                "/planejamento/recorrentes");
    }

    private BigDecimal valorNoTotal(Lancamento lancamento) {
        var daConta = movimentosPrevistosService.pesaNoTotal(lancamento.getConta());
        var doDestino = movimentosPrevistosService.pesaNoTotal(lancamento.getContaDestino());

        return switch (lancamento.getTipo()) {
            case RECEITA -> daConta ? lancamento.getValor() : BigDecimal.ZERO;
            case DESPESA -> daConta ? lancamento.getValor().negate() : BigDecimal.ZERO;
            case TRANSFERENCIA -> {
                if (daConta == doDestino) yield BigDecimal.ZERO;
                yield daConta ? lancamento.getValor().negate() : lancamento.getValor();
            }
        };
    }

    private Stream<YearMonth> mesesComVencimento(Cartao cartao, LocalDate inicio, LocalDate fim) {
        return Stream.iterate(YearMonth.from(inicio).minusMonths(1), mes -> !mes.isAfter(YearMonth.from(fim)), mes -> mes.plusMonths(1))
                .filter(mes -> !faturaService.vencimento(cartao, mes).isBefore(inicio) && !faturaService.vencimento(cartao, mes).isAfter(fim));
    }

    private String idDaFatura(Cartao cartao, LocalDate dataDaCompra) {
        return faturaService.idDaFatura(cartao, faturaService.mesDaFatura(cartao, dataDaCompra));
    }

    private String nomeDaFatura(Cartao cartao) {
        return "Fatura do " + cartao.getNome();
    }

    private String rotaDaFatura(String id) {
        return "/faturas?fatura=" + id;
    }
}