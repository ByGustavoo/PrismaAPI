package br.com.prismaapi.service.agenda;

import br.com.prismaapi.config.AbstractTest;
import br.com.prismaapi.enums.SituacaoEventoAgenda;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.time.YearMonth;

@SpringBootTest
class EventosAgendaServiceTest extends AbstractTest {

    @Autowired
    private EventosAgendaService eventosAgendaService;

    @Test
    void realizadosTest() {
        var realizados = Assertions.assertDoesNotThrow(() -> eventosAgendaService.realizados(LocalDate.now().minusMonths(2), LocalDate.now()));

        Assertions.assertFalse(realizados.isEmpty());
        Assertions.assertTrue(realizados.stream().allMatch(movimento -> movimento.evento().situacao() == SituacaoEventoAgenda.PAGO));
    }

    @Test
    void previstosTest() {
        var previstos = Assertions.assertDoesNotThrow(() -> eventosAgendaService.previstos(LocalDate.now(), YearMonth.now().plusMonths(2).atEndOfMonth()));

        Assertions.assertFalse(previstos.isEmpty());
        Assertions.assertTrue(previstos.stream().noneMatch(movimento -> movimento.data().isBefore(LocalDate.now())));
        Assertions.assertTrue(previstos.stream().noneMatch(movimento -> movimento.evento().situacao() == SituacaoEventoAgenda.PAGO));
    }
}