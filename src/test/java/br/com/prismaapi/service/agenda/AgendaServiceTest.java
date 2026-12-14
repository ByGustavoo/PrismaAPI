package br.com.prismaapi.service.agenda;

import br.com.prismaapi.config.AbstractTest;
import br.com.prismaapi.enums.FormaLancamento;
import br.com.prismaapi.enums.Frequencia;
import br.com.prismaapi.enums.SituacaoEventoAgenda;
import br.com.prismaapi.enums.SituacaoLancamento;
import br.com.prismaapi.enums.SituacaoRecorrente;
import br.com.prismaapi.enums.SituacaoSaldo;
import br.com.prismaapi.enums.TipoEventoAgenda;
import br.com.prismaapi.enums.TipoLancamento;
import br.com.prismaapi.enums.TipoRecorrente;
import br.com.prismaapi.model.dto.agenda.AgendaResponseDTO;
import br.com.prismaapi.model.dto.agenda.DiaAgendaResponseDTO;
import br.com.prismaapi.model.dto.agenda.EventoAgendaResponseDTO;
import br.com.prismaapi.model.dto.lancamento.LancamentoRequestDTO;
import br.com.prismaapi.model.dto.recorrente.RecorrenteRequestDTO;
import br.com.prismaapi.repository.cartao.CartaoRepository;
import br.com.prismaapi.repository.categoria.CategoriaRepository;
import br.com.prismaapi.repository.conta.ContaRepository;
import br.com.prismaapi.service.fatura.FaturaService;
import br.com.prismaapi.service.lancamento.LancamentoService;
import br.com.prismaapi.service.recorrente.RecorrenteService;
import br.com.prismaapi.service.saldo.SaldoService;
import br.com.prismaapi.util.ValorUtil;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

@SpringBootTest
class AgendaServiceTest extends AbstractTest {

    @Autowired
    private SaldoService saldoService;

    @Autowired
    private AgendaService agendaService;

    @Autowired
    private FaturaService faturaService;

    @Autowired
    private ContaRepository contaRepository;

    @Autowired
    private CartaoRepository cartaoRepository;

    @Autowired
    private LancamentoService lancamentoService;

    @Autowired
    private RecorrenteService recorrenteService;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Test
    void buscarTest() {
        var agenda = Assertions.assertDoesNotThrow(() -> agendaService.buscar(null));
        Assertions.assertNotNull(agenda);

        conferirDias(agenda);
        Assertions.assertEquals(YearMonth.now(), agenda.mes());
        Assertions.assertEquals(saldoDoTotal(), agenda.saldoAtual());
        Assertions.assertEquals(agenda.saldoAtual().add(agenda.aReceber()).subtract(agenda.aPagar()), agenda.saldoFinal());
    }

    @Test
    void buscarSaldoDeHojeTest() {
        var agenda = agendaService.buscar(YearMonth.now());
        var hoje = dia(agenda, LocalDate.now());

        var emAberto = ValorUtil.somarEmReais(hoje.eventos()
                .stream()
                .filter(evento -> evento.situacao() != SituacaoEventoAgenda.PAGO)
                .map(EventoAgendaResponseDTO::valor));

        Assertions.assertEquals(agenda.saldoAtual().add(emAberto), hoje.saldoFinal());
    }

    @Test
    void buscarMesPassadoTest() {
        var mes = YearMonth.now().minusMonths(2);
        var agenda = agendaService.buscar(mes);
        var saldoNoFim = saldoService.linhaDoSaldo(List.of(mes.atEndOfMonth()), LocalDate.now()).em(mes.atEndOfMonth());

        conferirDias(agenda);
        Assertions.assertEquals(ValorUtil.dinheiro(saldoNoFim), agenda.saldoFinal());
        Assertions.assertEquals(0, agenda.aPagar().signum());
        Assertions.assertEquals(0, agenda.aReceber().signum());
    }

    @Test
    void buscarMesFuturoTest() {
        var atual = agendaService.buscar(YearMonth.now());
        var seguinte = agendaService.buscar(YearMonth.now().plusMonths(1));
        var ultimo = agendaService.buscar(YearMonth.now().plusMonths(12));

        conferirDias(ultimo);
        conferirDias(seguinte);
        Assertions.assertEquals(atual.saldoFinal(), seguinte.saldoInicial());
        Assertions.assertEquals(seguinte.entradas(), seguinte.aReceber());
        Assertions.assertEquals(agendaService.buscar(YearMonth.now().plusMonths(11)).saldoFinal(), ultimo.saldoInicial());
    }

    @Test
    void buscarComCompraNoCreditoTest() {
        var valor = new BigDecimal("123.45");
        var cartao = buscar(cartaoRepository, encontrado -> encontrado.getNome().equals("Aurora Platinum"));
        var vencimento = faturaService.vencimentoDaCompra(cartao, LocalDate.now());
        var antes = faturasDoDia(vencimento);

        lancamentoService.salvar(new LancamentoRequestDTO(
                "Compra fora do comum",
                valor,
                TipoLancamento.DESPESA,
                SituacaoLancamento.PAGO,
                FormaLancamento.CARTAO_CREDITO,
                LocalDate.now(),
                idCategoria(),
                cartao.getId(),
                null,
                null,
                null));

        var agenda = agendaService.buscar(YearMonth.from(vencimento));

        Assertions.assertEquals(antes.subtract(valor), faturasDoDia(vencimento));
        Assertions.assertTrue(agenda.dias()
                .stream()
                .flatMap(dia -> dia.eventos().stream())
                .noneMatch(evento -> evento.descricao().equals("Compra fora do comum")));
    }

    @Test
    void buscarComFaturaPagaTest() {
        var idCartao = buscar(cartaoRepository, cartao -> cartao.getNome().equals("Aurora Platinum")).getId();
        var fatura = faturaService.salvarPagamento("%s-%s".formatted(idCartao, YearMonth.now()));
        var agenda = agendaService.buscar(YearMonth.now());

        conferirDias(agenda);
        Assertions.assertTrue(dia(agenda, LocalDate.now()).eventos()
                .stream()
                .anyMatch(evento -> evento.tipo() == TipoEventoAgenda.FATURA
                        && evento.situacao() == SituacaoEventoAgenda.PAGO
                        && evento.rota().equals("/faturas?fatura=" + fatura.id())));
    }

    @Test
    void buscarComLancamentoAtrasadoTest() {
        var vencimento = LocalDate.now().minusDays(40);

        salvarDespesa("Conta esquecida", new BigDecimal("80.00"), SituacaoLancamento.PENDENTE, vencimento);

        var evento = dia(agendaService.buscar(null), LocalDate.now()).eventos()
                .stream()
                .filter(encontrado -> encontrado.descricao().equals("Conta esquecida"))
                .findFirst()
                .orElseThrow();

        Assertions.assertEquals(vencimento, evento.dataOriginal());
        Assertions.assertEquals(new BigDecimal("-80.00"), evento.valor());
        Assertions.assertEquals(SituacaoEventoAgenda.ATRASADO, evento.situacao());
    }

    @Test
    void buscarComRecorrenteNoDia31Test() {
        var fevereiro = YearMonth.now().getMonthValue() >= 2 ? YearMonth.of(YearMonth.now().getYear() + 1, 2) : YearMonth.of(YearMonth.now().getYear(), 2);
        var janeiro = fevereiro.minusMonths(1);

        salvarRecorrente("Curso de música", new BigDecimal("90.00"), janeiro.atEndOfMonth());

        Assertions.assertEquals(fevereiro.atEndOfMonth(), diaDoEvento(fevereiro, "Curso de música"));
        Assertions.assertEquals(fevereiro.plusMonths(1).atEndOfMonth(), diaDoEvento(fevereiro.plusMonths(1), "Curso de música"));
    }

    @Test
    void buscarComMenorSaldoTest() {
        var agenda = agendaService.buscar(null);
        var menor = agenda.menorSaldo();

        Assertions.assertFalse(menor.data().isBefore(LocalDate.now()));
        Assertions.assertEquals(dia(agenda, menor.data()).saldoFinal(), menor.saldo());
        Assertions.assertTrue(agenda.dias()
                .stream()
                .filter(dia -> !dia.data().isBefore(LocalDate.now()))
                .allMatch(dia -> dia.saldoFinal().compareTo(menor.saldo()) >= 0));
    }

    @Test
    void buscarComSaldoNegativoTest() {
        salvarDespesa("Reforma", new BigDecimal("900000.00"), SituacaoLancamento.AGENDADO, YearMonth.now().atEndOfMonth());

        Assertions.assertEquals(SituacaoSaldo.NEGATIVO, agendaService.buscar(null).menorSaldo().situacao());
    }

    @Test
    void primeiroDiaNegativoTest() {
        var vencimento = YearMonth.now().atEndOfMonth();

        salvarDespesa("Reforma", new BigDecimal("900000.00"), SituacaoLancamento.AGENDADO, vencimento);

        var dia = agendaService.primeiroDiaNegativo(LocalDate.now()).orElseThrow();

        Assertions.assertEquals(vencimento, dia.data());
        Assertions.assertEquals(agendaService.buscar(null).saldoFinal(), dia.saldo());
    }

    private void conferirDias(AgendaResponseDTO agenda) {
        var saldo = agenda.saldoInicial();

        Assertions.assertEquals(agenda.mes().lengthOfMonth(), agenda.dias().size());

        for (var dia : agenda.dias()) {
            var movimentado = ValorUtil.somarEmReais(dia.eventos().stream().map(EventoAgendaResponseDTO::valor));

            Assertions.assertEquals(saldo, dia.saldoInicial());
            Assertions.assertEquals(saldo.add(movimentado), dia.saldoFinal());
            saldo = dia.saldoFinal();
        }

        Assertions.assertEquals(saldo, agenda.saldoFinal());
        Assertions.assertEquals(agenda.saldoInicial().add(agenda.entradas()).subtract(agenda.saidas()), agenda.saldoFinal());
    }

    private DiaAgendaResponseDTO dia(AgendaResponseDTO agenda, LocalDate data) {
        return agenda.dias().get(data.getDayOfMonth() - 1);
    }

    private LocalDate diaDoEvento(YearMonth mes, String descricao) {
        return agendaService.buscar(mes)
                .dias()
                .stream()
                .filter(dia -> dia.eventos().stream().anyMatch(evento -> evento.descricao().equals(descricao)))
                .map(DiaAgendaResponseDTO::data)
                .findFirst()
                .orElseThrow();
    }

    private BigDecimal faturasDoDia(LocalDate data) {
        return ValorUtil.somarEmReais(dia(agendaService.buscar(YearMonth.from(data)), data).eventos()
                .stream()
                .filter(evento -> evento.tipo() == TipoEventoAgenda.FATURA)
                .map(EventoAgendaResponseDTO::valor));
    }

    private void salvarDespesa(String descricao, BigDecimal valor, SituacaoLancamento situacao, LocalDate data) {
        lancamentoService.salvar(new LancamentoRequestDTO(
                descricao,
                valor,
                TipoLancamento.DESPESA,
                situacao,
                FormaLancamento.PIX,
                data,
                idCategoria(),
                idConta(),
                null,
                null,
                null));
    }

    private void salvarRecorrente(String descricao, BigDecimal valor, LocalDate vencimento) {
        recorrenteService.salvar(new RecorrenteRequestDTO(
                TipoRecorrente.DESPESA,
                descricao,
                valor,
                idCategoria(),
                Frequencia.MENSAL,
                vencimento,
                idConta(),
                SituacaoRecorrente.ATIVO,
                false,
                null));
    }

    private BigDecimal saldoDoTotal() {
        return ValorUtil.dinheiro(contaRepository.somarSaldoDoTotal());
    }

    private UUID idConta() {
        return buscar(contaRepository, conta -> conta.getNome().equals("Conta principal")).getId();
    }

    private UUID idCategoria() {
        return buscar(categoriaRepository, categoria -> categoria.getNome().equals("Compras")).getId();
    }
}