package br.com.prismaapi.controller.simulacao;

import br.com.prismaapi.config.AbstractControllerTest;
import br.com.prismaapi.repository.cartao.CartaoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class SimulacaoControllerTest extends AbstractControllerTest {

    @Autowired
    private CartaoRepository cartaoRepository;

    @Test
    void buscarSimulacaoCompraTest() throws Exception {
        var idCartao = buscar(cartaoRepository, cartao -> cartao.getNome().equals("Aurora Platinum")).getId();

        testGet("/v1/simulacoes/compra?valorAVista=3600.00&valorParcelado=4000.00&parcelas=10&idCartao=" + idCartao + "&saldoMinimo=1000.00");
    }
}