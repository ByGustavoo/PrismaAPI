package br.com.prismaapi.service.retrospectiva;

import br.com.prismaapi.config.AbstractTest;
import br.com.prismaapi.exceptions.RequisicaoInvalidaException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Year;

@SpringBootTest
class RetrospectivaServiceTest extends AbstractTest {

    @Autowired
    private RetrospectivaService retrospectivaService;

    @Test
    void buscarTest() {
        var retrospectiva = Assertions.assertDoesNotThrow(() -> retrospectivaService.buscar(Year.now().getValue()));
        Assertions.assertNotNull(retrospectiva);
    }

    @Test
    void buscarAnoFechadoTest() {
        var retrospectiva = Assertions.assertDoesNotThrow(() -> retrospectivaService.buscar(Year.now().getValue() - 1));
        Assertions.assertFalse(retrospectiva.emAndamento());
    }

    @Test
    void buscarAnoSemLancamentosTest() {
        var retrospectiva = Assertions.assertDoesNotThrow(() -> retrospectivaService.buscar(2000));
        Assertions.assertNull(retrospectiva.numeros());
    }

    @Test
    void buscarAnoFuturoTest() {
        Assertions.assertThrows(RequisicaoInvalidaException.class, () -> retrospectivaService.buscar(Year.now().getValue() + 1));
    }
}