package br.com.prismaapi.controller.investimento;

import br.com.prismaapi.config.AbstractControllerTest;
import br.com.prismaapi.repository.conta.ContaRepository;
import br.com.prismaapi.repository.investimento.InvestimentoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDate;

@SpringBootTest
class InvestimentoControllerTest extends AbstractControllerTest {

    private String salvarAcaoRequest;
    private String salvarSaldoRequest;
    private String salvarVendaRequest;
    private String salvarCompraRequest;
    private String salvarAporteRequest;
    private String salvarCotacaoRequest;
    private String salvarResgateRequest;
    private String salvarInvestimentoRequest;
    private String atualizarInvestimentoRequest;

    @Autowired
    private ContaRepository contaRepository;

    @Autowired
    private InvestimentoRepository investimentoRepository;

    @BeforeEach
    void setUp() throws IOException {
        if (salvarInvestimentoRequest == null) {
            salvarInvestimentoRequest = new String(Files.readAllBytes(Paths.get("src/test/resources/requests/investimento/salvarInvestimentoRequest.json")));
        }

        if (atualizarInvestimentoRequest == null) {
            atualizarInvestimentoRequest = new String(Files.readAllBytes(Paths.get("src/test/resources/requests/investimento/atualizarInvestimentoRequest.json")));
        }

        if (salvarAporteRequest == null) {
            salvarAporteRequest = new String(Files.readAllBytes(Paths.get("src/test/resources/requests/investimento/salvarAporteRequest.json")));
        }

        if (salvarResgateRequest == null) {
            salvarResgateRequest = new String(Files.readAllBytes(Paths.get("src/test/resources/requests/investimento/salvarResgateRequest.json")));
        }

        if (salvarSaldoRequest == null) {
            salvarSaldoRequest = new String(Files.readAllBytes(Paths.get("src/test/resources/requests/investimento/salvarSaldoRequest.json")));
        }

        if (salvarAcaoRequest == null) {
            salvarAcaoRequest = new String(Files.readAllBytes(Paths.get("src/test/resources/requests/investimento/salvarAcaoRequest.json")));
        }

        if (salvarCompraRequest == null) {
            salvarCompraRequest = new String(Files.readAllBytes(Paths.get("src/test/resources/requests/investimento/salvarCompraRequest.json")));
        }

        if (salvarVendaRequest == null) {
            salvarVendaRequest = new String(Files.readAllBytes(Paths.get("src/test/resources/requests/investimento/salvarVendaRequest.json")));
        }

        if (salvarCotacaoRequest == null) {
            salvarCotacaoRequest = new String(Files.readAllBytes(Paths.get("src/test/resources/requests/investimento/salvarCotacaoRequest.json")));
        }
    }

    @Test
    void buscarCarteiraTest() throws Exception {
        testGet("/v1/investimentos/carteira");
    }

    @Test
    void buscarExtratoTest() throws Exception {
        var idInvestimento = buscar(investimentoRepository, investimento -> investimento.getNome().equals("CDB 110% do CDI")).getId();

        testGet("/v1/investimentos/" + idInvestimento + "/extrato");
    }

    @Test
    void salvarInvestimentoTest() throws Exception {
        testPost("/v1/investimentos", salvarInvestimentoRequest);
    }

    @Test
    void salvarAcaoTest() throws Exception {
        testPost("/v1/investimentos/acoes", salvarAcaoRequest.formatted(LocalDate.now()));
    }

    @Test
    void atualizarInvestimentoTest() throws Exception {
        var idInvestimento = buscar(investimentoRepository, investimento -> investimento.getNome().equals("Bitcoin")).getId();

        testPut("/v1/investimentos/" + idInvestimento, atualizarInvestimentoRequest);
    }

    @Test
    void salvarAporteTest() throws Exception {
        var idInvestimento = buscar(investimentoRepository, investimento -> investimento.getNome().equals("Tesouro Selic 2029")).getId();

        testPost("/v1/investimentos/" + idInvestimento + "/aportes", salvarAporteRequest.formatted(LocalDate.now()));
    }

    @Test
    void salvarResgateTest() throws Exception {
        var idConta = buscar(contaRepository, conta -> conta.getNome().equals("Conta principal")).getId();
        var idInvestimento = buscar(investimentoRepository, investimento -> investimento.getNome().equals("Tesouro Selic 2029")).getId();

        testPost("/v1/investimentos/" + idInvestimento + "/resgates", salvarResgateRequest.formatted(LocalDate.now(), idConta));
    }

    @Test
    void salvarSaldoTest() throws Exception {
        var idInvestimento = buscar(investimentoRepository, investimento -> investimento.getNome().equals("Tesouro Selic 2029")).getId();

        testPost("/v1/investimentos/" + idInvestimento + "/saldos", salvarSaldoRequest.formatted(LocalDate.now()));
    }

    @Test
    void salvarCompraTest() throws Exception {
        var idConta = buscar(contaRepository, conta -> conta.getNome().equals("Conta principal")).getId();
        var idInvestimento = buscar(investimentoRepository, investimento -> investimento.getNome().equals("Petrobras")).getId();

        testPost("/v1/investimentos/" + idInvestimento + "/compras", salvarCompraRequest.formatted(LocalDate.now(), idConta));
    }

    @Test
    void salvarVendaTest() throws Exception {
        var idConta = buscar(contaRepository, conta -> conta.getNome().equals("Conta principal")).getId();
        var idInvestimento = buscar(investimentoRepository, investimento -> investimento.getNome().equals("Petrobras")).getId();

        testPost("/v1/investimentos/" + idInvestimento + "/vendas", salvarVendaRequest.formatted(LocalDate.now(), idConta));
    }

    @Test
    void salvarCotacaoTest() throws Exception {
        var idInvestimento = buscar(investimentoRepository, investimento -> investimento.getNome().equals("Petrobras")).getId();

        testPost("/v1/investimentos/" + idInvestimento + "/cotacoes", salvarCotacaoRequest.formatted(LocalDate.now()));
    }

    @Test
    void deletarInvestimentoTest() throws Exception {
        var idInvestimento = buscar(investimentoRepository, investimento -> investimento.getNome().equals("LCI pós-fixada")).getId();

        testDelete("/v1/investimentos/" + idInvestimento);
    }
}