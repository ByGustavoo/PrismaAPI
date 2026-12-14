package br.com.prismaapi.service.simulacao;

import br.com.prismaapi.config.AbstractTest;
import br.com.prismaapi.enums.FormaCompra;
import br.com.prismaapi.enums.VereditoCompra;
import br.com.prismaapi.model.dto.simulacao.FiltroSimulacaoCompraDTO;
import br.com.prismaapi.repository.cartao.CartaoRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

@SpringBootTest
class SimulacaoCompraServiceTest extends AbstractTest {

    @Autowired
    private CartaoRepository cartaoRepository;

    @Autowired
    private SimulacaoCompraService simulacaoCompraService;

    @Test
    void simularTest() {
        var idCartao = buscar(cartaoRepository, cartao -> cartao.getNome().equals("Aurora Platinum")).getId();

        var filtro = new FiltroSimulacaoCompraDTO(
                new BigDecimal("3600.00"),
                new BigDecimal("4000.00"),
                (short) 10,
                idCartao,
                new BigDecimal("1000.00"));

        var simulacao = Assertions.assertDoesNotThrow(() -> simulacaoCompraService.simular(filtro));
        Assertions.assertNotNull(simulacao);

        var ultimoMes = simulacao.meses().getLast();

        Assertions.assertEquals(new BigDecimal("3600.00"), ultimoMes.saldoSemCompra().subtract(ultimoMes.saldoAVista()));
        Assertions.assertEquals(new BigDecimal("4000.00"), ultimoMes.saldoSemCompra().subtract(ultimoMes.saldoParcelado()));
        Assertions.assertEquals(VereditoCompra.CABE, simulacao.aVista().veredito());
        Assertions.assertEquals(FormaCompra.A_VISTA, simulacao.recomendacao());
    }

    @Test
    void simularNoValorMaximoTest() {
        var saldoMinimo = new BigDecimal("1000.00");
        var maximo = simulacaoCompraService.simular(aVista(new BigDecimal("100.00"), saldoMinimo)).aVista().valorMaximo();

        Assertions.assertEquals(VereditoCompra.CABE, simulacaoCompraService.simular(aVista(maximo, saldoMinimo)).aVista().veredito());
        Assertions.assertEquals(VereditoCompra.APERTADO, simulacaoCompraService.simular(aVista(maximo.add(new BigDecimal("0.01")), saldoMinimo)).aVista().veredito());
        Assertions.assertEquals(VereditoCompra.NAO_CABE, simulacaoCompraService.simular(aVista(maximo.add(new BigDecimal("1000.01")), saldoMinimo)).aVista().veredito());
    }

    @Test
    void simularSemPrecoTest() {
        var saldoMinimo = new BigDecimal("1000.00");
        var semPreco = simulacaoCompraService.simular(aVista(null, saldoMinimo));
        var comPreco = simulacaoCompraService.simular(aVista(new BigDecimal("100.00"), saldoMinimo));

        Assertions.assertEquals(comPreco.aVista().valorMaximo(), semPreco.aVista().valorMaximo());
        Assertions.assertEquals(semPreco.menorSaldoSemCompra(), semPreco.aVista().menorSaldo());
    }

    private FiltroSimulacaoCompraDTO aVista(BigDecimal valor, BigDecimal saldoMinimo) {
        return new FiltroSimulacaoCompraDTO(valor, null, null, null, saldoMinimo);
    }
}