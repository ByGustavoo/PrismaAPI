package br.com.prismaapi.service.agenda;

import br.com.prismaapi.enums.SituacaoEventoAgenda;
import br.com.prismaapi.enums.SituacaoSaldo;
import br.com.prismaapi.model.dto.agenda.AgendaResponseDTO;
import br.com.prismaapi.model.dto.agenda.DiaAgendaResponseDTO;
import br.com.prismaapi.model.dto.agenda.EventoAgendaResponseDTO;
import br.com.prismaapi.model.dto.agenda.MenorSaldoDoDiaResponseDTO;
import br.com.prismaapi.model.dto.agenda.MovimentoDaAgenda;
import br.com.prismaapi.model.dto.agenda.SaldoDoDia;
import br.com.prismaapi.repository.conta.ContaRepository;
import br.com.prismaapi.repository.recorrente.RecorrenteRepository;
import br.com.prismaapi.service.previsao.MovimentosPrevistosService;
import br.com.prismaapi.service.previsao.PrevisaoService;
import br.com.prismaapi.service.saldo.SaldoService;
import br.com.prismaapi.util.TextoUtil;
import br.com.prismaapi.util.ValorUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class AgendaService {

    private final SaldoService saldoService;
    private final ContaRepository contaRepository;
    private final PrevisaoService previsaoService;
    private final EventosAgendaService eventosAgendaService;
    private final RecorrenteRepository recorrenteRepository;
    private final MovimentosPrevistosService movimentosPrevistosService;

    @Cacheable("previsao")
    @Transactional(readOnly = true)
    public AgendaResponseDTO buscar(YearMonth mes) {
        log.info("Montando a agenda... - Mês: {}", mes);
        var hoje = LocalDate.now();
        var consultado = mes != null ? mes : YearMonth.from(hoje);
        var saldoAtual = saldoDoTotal();
        var movimentos = movimentos(consultado, hoje);
        var doMes = movimentos.stream().filter(movimento -> YearMonth.from(movimento.data()).equals(consultado)).toList();
        var emAberto = doMes.stream().filter(movimento -> movimento.evento().situacao() != SituacaoEventoAgenda.PAGO).toList();
        var saldoInicial = saldoInicial(consultado, hoje, saldoAtual, movimentos);
        var dias = dias(consultado, saldoInicial, doMes);
        var gastoVariavel = gastoVariavelMedio();

        return new AgendaResponseDTO(
                consultado,
                hoje,
                saldoAtual,
                saldoInicial,
                entradas(doMes),
                saidas(doMes),
                entradas(emAberto),
                saidas(emAberto),
                dias.getLast().saldoFinal(),
                menorSaldo(dias, consultado, hoje, gastoVariavel),
                gastoVariavel,
                temReceitaRecorrente(),
                dias);
    }

    @Transactional(readOnly = true)
    public Optional<SaldoDoDia> primeiroDiaNegativo(LocalDate hoje) {
        var saldo = saldoDoTotal();

        if (saldo.signum() < 0) return Optional.empty();

        var fim = YearMonth.from(hoje).plusMonths(temReceitaRecorrente() ? 1 : 0).atEndOfMonth();
        var porDia = eventosAgendaService.previstos(hoje, fim)
                .stream()
                .collect(Collectors.groupingBy(MovimentoDaAgenda::data));

        for (var dia = hoje; !dia.isAfter(fim); dia = dia.plusDays(1)) {
            saldo = saldo.add(somar(porDia.getOrDefault(dia, List.of()).stream()));
            if (saldo.signum() < 0) return Optional.of(new SaldoDoDia(dia, saldo));
        }

        return Optional.empty();
    }

    private List<MovimentoDaAgenda> movimentos(YearMonth mes, LocalDate hoje) {
        var mesAtual = YearMonth.from(hoje);

        if (mes.isAfter(mesAtual)) return eventosAgendaService.previstos(hoje, mes.atEndOfMonth());
        if (mes.isBefore(mesAtual)) return eventosAgendaService.realizados(mes.atDay(1), mes.atEndOfMonth());

        return Stream.concat(
                        eventosAgendaService.realizados(mes.atDay(1), hoje).stream(),
                        eventosAgendaService.previstos(hoje, mes.atEndOfMonth()).stream())
                .toList();
    }

    private BigDecimal saldoInicial(YearMonth mes, LocalDate hoje, BigDecimal saldoAtual, List<MovimentoDaAgenda> movimentos) {
        var vespera = mes.atDay(1).minusDays(1);

        if (mes.isAfter(YearMonth.from(hoje))) {
            return saldoAtual.add(somar(movimentos.stream().filter(movimento -> !movimento.data().isAfter(vespera))));
        }

        return ValorUtil.dinheiro(saldoService.linhaDoSaldo(List.of(vespera), hoje).em(vespera));
    }

    private List<DiaAgendaResponseDTO> dias(YearMonth mes, BigDecimal saldoInicial, List<MovimentoDaAgenda> movimentos) {
        var porDia = movimentos.stream().collect(Collectors.groupingBy(MovimentoDaAgenda::data));
        var dias = new ArrayList<DiaAgendaResponseDTO>();
        var saldo = saldoInicial;

        for (var dia = mes.atDay(1); !dia.isAfter(mes.atEndOfMonth()); dia = dia.plusDays(1)) {
            var doDia = porDia.getOrDefault(dia, List.of());
            var saldoFinal = saldo.add(somar(doDia.stream()));

            dias.add(new DiaAgendaResponseDTO(dia, saldo, saldoFinal, eventos(doDia)));
            saldo = saldoFinal;
        }

        return dias;
    }

    private List<EventoAgendaResponseDTO> eventos(List<MovimentoDaAgenda> movimentos) {
        return movimentos.stream()
                .map(MovimentoDaAgenda::evento)
                .sorted(Comparator.comparing((EventoAgendaResponseDTO evento) -> evento.valor().signum() < 0)
                        .thenComparing(evento -> evento.valor().abs(), Comparator.reverseOrder())
                        .thenComparing(EventoAgendaResponseDTO::descricao, TextoUtil.ORDEM_ALFABETICA))
                .toList();
    }

    private MenorSaldoDoDiaResponseDTO menorSaldo(List<DiaAgendaResponseDTO> dias, YearMonth mes, LocalDate hoje, BigDecimal gastoVariavel) {
        var desde = mes.equals(YearMonth.from(hoje)) ? hoje : mes.atDay(1);

        return dias.stream()
                .filter(dia -> !dia.data().isBefore(desde))
                .min(Comparator.comparing(DiaAgendaResponseDTO::saldoFinal))
                .map(dia -> new MenorSaldoDoDiaResponseDTO(dia.data(), dia.saldoFinal(), situacaoDoSaldo(dia.saldoFinal(), gastoVariavel)))
                .orElseThrow();
    }

    private SituacaoSaldo situacaoDoSaldo(BigDecimal saldo, BigDecimal gastoVariavel) {
        if (saldo.signum() < 0) return SituacaoSaldo.NEGATIVO;

        return saldo.compareTo(gastoVariavel) < 0 ? SituacaoSaldo.APERTADO : SituacaoSaldo.TRANQUILO;
    }

    private BigDecimal gastoVariavelMedio() {
        var base = previsaoService.prever(null).base();
        return ValorUtil.dinheiro(base.despesaMedia().subtract(base.recorrentesMedia()).max(BigDecimal.ZERO));
    }

    private boolean temReceitaRecorrente() {
        return !movimentosPrevistosService.receitasDoTotal(recorrenteRepository.buscarComOrigemECategoria()).isEmpty();
    }

    private BigDecimal saldoDoTotal() {
        return ValorUtil.dinheiro(contaRepository.somarSaldoDoTotal());
    }

    private BigDecimal entradas(List<MovimentoDaAgenda> movimentos) {
        return somar(movimentos.stream().filter(movimento -> movimento.valor().signum() > 0));
    }

    private BigDecimal saidas(List<MovimentoDaAgenda> movimentos) {
        return somar(movimentos.stream().filter(movimento -> movimento.valor().signum() < 0)).negate();
    }

    private BigDecimal somar(Stream<MovimentoDaAgenda> movimentos) {
        return ValorUtil.somarEmReais(movimentos.map(MovimentoDaAgenda::valor));
    }
}