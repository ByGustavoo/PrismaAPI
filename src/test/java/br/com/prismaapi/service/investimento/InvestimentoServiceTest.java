package br.com.prismaapi.service.investimento;

import br.com.prismaapi.config.AbstractTest;
import br.com.prismaapi.enums.ClasseAtivo;
import br.com.prismaapi.model.dto.investimento.AcaoRequestDTO;
import br.com.prismaapi.model.dto.investimento.AporteInvestimentoRequestDTO;
import br.com.prismaapi.model.dto.investimento.AtualizarInvestimentoRequestDTO;
import br.com.prismaapi.model.dto.investimento.CompraAcaoRequestDTO;
import br.com.prismaapi.model.dto.investimento.CotacaoAcaoRequestDTO;
import br.com.prismaapi.model.dto.investimento.InvestimentoRequestDTO;
import br.com.prismaapi.model.dto.investimento.ResgateInvestimentoRequestDTO;
import br.com.prismaapi.model.dto.investimento.SaldoInvestimentoRequestDTO;
import br.com.prismaapi.model.dto.investimento.VendaAcaoRequestDTO;
import br.com.prismaapi.repository.conta.ContaRepository;
import br.com.prismaapi.repository.investimento.InvestimentoRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@SpringBootTest
class InvestimentoServiceTest extends AbstractTest {

    @Autowired
    private ContaRepository contaRepository;

    @Autowired
    private InvestimentoService investimentoService;

    @Autowired
    private InvestimentoRepository investimentoRepository;

    @Test
    void resumirCarteiraTest() {
        var carteira = Assertions.assertDoesNotThrow(() -> investimentoService.resumirCarteira());
        Assertions.assertNotNull(carteira);
    }

    @Test
    void evolucaoNosMesesTest() {
        var evolucao = Assertions.assertDoesNotThrow(() -> investimentoService.evolucaoNosMeses(List.of(YearMonth.now().minusMonths(1), YearMonth.now())));
        Assertions.assertNotNull(evolucao);
    }

    @Test
    void buscarExtratoTest() {
        var idInvestimento = buscar(investimentoRepository, investimento -> investimento.getNome().equals("CDB 110% do CDI")).getId();

        var extrato = Assertions.assertDoesNotThrow(() -> investimentoService.buscarExtrato(idInvestimento));
        Assertions.assertNotNull(extrato);
    }

    @Test
    void salvarTest() {
        var investimentoRequestDTO = new InvestimentoRequestDTO(
                "Tesouro IPCA+ 2035",
                ClasseAtivo.TESOURO,
                "Corretora Prisma",
                new BigDecimal("3000.00"),
                new BigDecimal("3000.00"),
                LocalDate.of(2026, 9, 1),
                false,
                null,
                "Aposentadoria.");

        var investimento = Assertions.assertDoesNotThrow(() -> investimentoService.salvar(investimentoRequestDTO));
        Assertions.assertNotNull(investimento);
    }

    @Test
    void salvarAcaoTest() {
        var acaoRequestDTO = new AcaoRequestDTO(
                "itub4",
                "Itaú Unibanco",
                "Corretora Prisma",
                new BigDecimal("50"),
                new BigDecimal("34.80"),
                new BigDecimal("2.50"),
                new BigDecimal("35.10"),
                LocalDate.now().minusDays(5),
                false,
                null,
                "Bancos pagam bons dividendos.");

        var investimento = Assertions.assertDoesNotThrow(() -> investimentoService.salvarAcao(acaoRequestDTO));
        Assertions.assertNotNull(investimento);
    }

    @Test
    void atualizarTest() {
        var idInvestimento = buscar(investimentoRepository, investimento -> investimento.getNome().equals("Bitcoin")).getId();

        var atualizarInvestimentoRequestDTO = new AtualizarInvestimentoRequestDTO(
                "Bitcoin",
                null,
                ClasseAtivo.CRIPTO,
                "Corretora Cripto Norte",
                false,
                null,
                "Posição de longo prazo.");

        var investimento = Assertions.assertDoesNotThrow(() -> investimentoService.atualizar(idInvestimento, atualizarInvestimentoRequestDTO));
        Assertions.assertNotNull(investimento);
    }

    @Test
    void salvarAporteTest() {
        var idInvestimento = buscar(investimentoRepository, investimento -> investimento.getNome().equals("Tesouro Selic 2029")).getId();

        var idConta = buscar(contaRepository, conta -> conta.getNome().equals("Conta principal")).getId();

        var aporteInvestimentoRequestDTO = new AporteInvestimentoRequestDTO(
                new BigDecimal("500.00"),
                LocalDate.now(),
                idConta,
                "Aporte mensal");

        var investimento = Assertions.assertDoesNotThrow(() -> investimentoService.salvarAporte(idInvestimento, aporteInvestimentoRequestDTO));
        Assertions.assertNotNull(investimento);
    }

    @Test
    void salvarResgateTest() {
        var idConta = buscar(contaRepository, conta -> conta.getNome().equals("Conta principal")).getId();
        var idInvestimento = buscar(investimentoRepository, investimento -> investimento.getNome().equals("Tesouro Selic 2029")).getId();

        var resgateInvestimentoRequestDTO = new ResgateInvestimentoRequestDTO(
                new BigDecimal("1000.00"),
                LocalDate.now(),
                idConta,
                "Conserto do carro");

        var investimento = Assertions.assertDoesNotThrow(() -> investimentoService.salvarResgate(idInvestimento, resgateInvestimentoRequestDTO));
        Assertions.assertNotNull(investimento);
    }

    @Test
    void salvarSaldoTest() {
        var idInvestimento = buscar(investimentoRepository, investimento -> investimento.getNome().equals("Tesouro Selic 2029")).getId();

        var saldoInvestimentoRequestDTO = new SaldoInvestimentoRequestDTO(
                new BigDecimal("12500.00"),
                LocalDate.now(),
                "Extrato do mês");

        var investimento = Assertions.assertDoesNotThrow(() -> investimentoService.salvarSaldo(idInvestimento, saldoInvestimentoRequestDTO));
        Assertions.assertNotNull(investimento);
    }

    @Test
    void salvarCompraTest() {
        var idConta = buscar(contaRepository, conta -> conta.getNome().equals("Conta principal")).getId();
        var idInvestimento = buscar(investimentoRepository, investimento -> investimento.getNome().equals("Petrobras")).getId();

        var compraAcaoRequestDTO = new CompraAcaoRequestDTO(
                new BigDecimal("20"),
                new BigDecimal("37.40"),
                new BigDecimal("1.90"),
                LocalDate.now(),
                idConta,
                "Aproveitando a queda");

        var investimento = Assertions.assertDoesNotThrow(() -> investimentoService.salvarCompra(idInvestimento, compraAcaoRequestDTO));
        Assertions.assertNotNull(investimento);
    }

    @Test
    void salvarVendaTest() {
        var idConta = buscar(contaRepository, conta -> conta.getNome().equals("Conta principal")).getId();
        var idInvestimento = buscar(investimentoRepository, investimento -> investimento.getNome().equals("Petrobras")).getId();

        var vendaAcaoRequestDTO = new VendaAcaoRequestDTO(
                new BigDecimal("30"),
                new BigDecimal("38.00"),
                new BigDecimal("1.90"),
                LocalDate.now(),
                idConta,
                "Realizando lucro");

        var investimento = Assertions.assertDoesNotThrow(() -> investimentoService.salvarVenda(idInvestimento, vendaAcaoRequestDTO));
        Assertions.assertNotNull(investimento);
    }

    @Test
    void salvarCotacaoTest() {
        var idInvestimento = buscar(investimentoRepository, investimento -> investimento.getNome().equals("Petrobras")).getId();

        var cotacaoAcaoRequestDTO = new CotacaoAcaoRequestDTO(
                new BigDecimal("36.75"),
                LocalDate.now(),
                "Home broker");

        var investimento = Assertions.assertDoesNotThrow(() -> investimentoService.salvarCotacao(idInvestimento, cotacaoAcaoRequestDTO));
        Assertions.assertNotNull(investimento);
    }

    @Test
    void deletarTest() {
        var idInvestimento = buscar(investimentoRepository, investimento -> investimento.getNome().equals("LCI pós-fixada")).getId();

        Assertions.assertDoesNotThrow(() -> investimentoService.deletar(idInvestimento));
    }
}