package br.com.prismaapi.service.limitegasto;

import br.com.prismaapi.config.AbstractTest;
import br.com.prismaapi.enums.RegraDoLimite;
import br.com.prismaapi.model.dto.limitegasto.GastosDoMes;
import br.com.prismaapi.model.dto.limitegasto.LimiteGastoRequestDTO;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

@SpringBootTest
class LimiteGastoServiceTest extends AbstractTest {

    @Autowired
    private LimiteGastoService limiteGastoService;

    @Test
    void buscarTest() {
        var limiteGasto = Assertions.assertDoesNotThrow(() -> limiteGastoService.buscar());
        Assertions.assertTrue(limiteGasto.rendaAtiva());
        Assertions.assertEquals(80, limiteGasto.percentualRenda());
        Assertions.assertTrue(limiteGasto.costumeAtivo());
        Assertions.assertEquals(10, limiteGasto.percentualCostume());
    }

    @Test
    void atualizarTest() {
        Assertions.assertDoesNotThrow(() -> limiteGastoService.atualizar(new LimiteGastoRequestDTO(true, 70, false, 15)));
        var limiteGasto = limiteGastoService.atualizar(new LimiteGastoRequestDTO(false, 60, true, 20));

        Assertions.assertFalse(limiteGasto.rendaAtiva());
        Assertions.assertEquals(60, limiteGasto.percentualRenda());
        Assertions.assertTrue(limiteGastoService.buscar().costumeAtivo());
        Assertions.assertEquals(20, limiteGastoService.buscar().percentualCostume());
    }

    @Test
    void doMesTest() {
        var gastosDoMes = gastosDoMes(new BigDecimal("8130.00"), new BigDecimal("6106.33"));
        var menor = limiteGastoService.doMes(gastosDoMes).orElseThrow();

        Assertions.assertEquals(RegraDoLimite.COSTUME, menor.regra());
        Assertions.assertEquals(new BigDecimal("5495.70"), menor.valor());

        limiteGastoService.atualizar(new LimiteGastoRequestDTO(true, 80, false, 10));
        var pelaRenda = limiteGastoService.doMes(gastosDoMes).orElseThrow();

        Assertions.assertEquals(RegraDoLimite.RENDA, pelaRenda.regra());
        Assertions.assertEquals(new BigDecimal("6504.00"), pelaRenda.valor());
    }

    @Test
    void doMesSemLimiteTest() {
        Assertions.assertTrue(limiteGastoService.doMes(gastosDoMes(null, null)).isEmpty());

        limiteGastoService.atualizar(new LimiteGastoRequestDTO(false, 80, false, 10));

        Assertions.assertTrue(limiteGastoService.doMes(gastosDoMes(BigDecimal.TEN, BigDecimal.TEN)).isEmpty());
    }

    private GastosDoMes gastosDoMes(BigDecimal renda, BigDecimal costume) {
        return new GastosDoMes(renda, costume, BigDecimal.ZERO, BigDecimal.ZERO);
    }
}