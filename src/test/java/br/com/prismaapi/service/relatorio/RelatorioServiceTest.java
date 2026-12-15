package br.com.prismaapi.service.relatorio;

import br.com.prismaapi.config.AbstractTest;
import br.com.prismaapi.enums.FormaLancamento;
import br.com.prismaapi.enums.SituacaoLancamento;
import br.com.prismaapi.enums.TipoLancamento;
import br.com.prismaapi.model.dto.investimento.AporteInvestimentoRequestDTO;
import br.com.prismaapi.model.dto.investimento.ResgateInvestimentoRequestDTO;
import br.com.prismaapi.model.dto.lancamento.LancamentoRequestDTO;
import br.com.prismaapi.model.dto.relatorio.RelatorioRequestDTO;
import br.com.prismaapi.repository.conta.ContaRepository;
import br.com.prismaapi.repository.investimento.InvestimentoRepository;
import br.com.prismaapi.service.investimento.InvestimentoService;
import br.com.prismaapi.service.lancamento.LancamentoService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@SpringBootTest
class RelatorioServiceTest extends AbstractTest {

    @Autowired
    private ContaRepository contaRepository;

    @Autowired
    private RelatorioService relatorioService;

    @Autowired
    private LancamentoService lancamentoService;

    @Autowired
    private InvestimentoService investimentoService;

    @Autowired
    private InvestimentoRepository investimentoRepository;

    @Test
    void resumirTest() {
        var relatorio = Assertions.assertDoesNotThrow(() -> relatorioService.resumir(new RelatorioRequestDTO(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 30))));
        Assertions.assertNotNull(relatorio);
        Assertions.assertNotNull(relatorio.investidoNoPeriodo());
    }

    @Test
    void resumirComAporteTest() {
        var antes = investidoHoje();

        aportar(new BigDecimal("300.00"));

        Assertions.assertEquals(antes.add(new BigDecimal("300.00")), investidoHoje());
    }

    @Test
    void resumirComResgateTest() {
        var antes = investidoHoje();

        resgatar(new BigDecimal("120.00"));

        Assertions.assertEquals(antes.subtract(new BigDecimal("120.00")), investidoHoje());
    }

    @Test
    void resumirComAporteEResgateTest() {
        var antes = investidoHoje();

        aportar(new BigDecimal("500.00"));
        resgatar(new BigDecimal("200.00"));

        Assertions.assertEquals(antes.add(new BigDecimal("300.00")), investidoHoje());
    }

    @Test
    void resumirComTransferenciaEntreContasDoTotalTest() {
        var antes = investidoHoje();

        lancamentoService.salvar(new LancamentoRequestDTO(
                "Transferência entre contas",
                new BigDecimal("250.00"),
                TipoLancamento.TRANSFERENCIA,
                SituacaoLancamento.PAGO,
                FormaLancamento.PIX,
                LocalDate.now(),
                null,
                idConta("Conta salário"),
                idConta("Conta principal"),
                null,
                null));

        Assertions.assertEquals(antes, investidoHoje());
    }

    private BigDecimal investidoHoje() {
        return relatorioService.resumir(new RelatorioRequestDTO(LocalDate.now(), LocalDate.now())).investidoNoPeriodo();
    }

    private void aportar(BigDecimal valor) {
        investimentoService.salvarAporte(idInvestimento(), new AporteInvestimentoRequestDTO(valor, LocalDate.now(), idConta("Conta principal"), null));
    }

    private void resgatar(BigDecimal valor) {
        investimentoService.salvarResgate(idInvestimento(), new ResgateInvestimentoRequestDTO(valor, LocalDate.now(), idConta("Conta principal"), null));
    }

    private UUID idInvestimento() {
        return buscar(investimentoRepository, investimento -> investimento.getNome().equals("Tesouro Selic 2029")).getId();
    }

    private UUID idConta(String nome) {
        return buscar(contaRepository, conta -> conta.getNome().equals(nome)).getId();
    }
}
