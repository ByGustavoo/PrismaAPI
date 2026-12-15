package br.com.prismaapi.controller.agenda;

import br.com.prismaapi.config.AbstractControllerTest;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class AgendaControllerTest extends AbstractControllerTest {

    @Test
    void buscarAgendaTest() throws Exception {
        testGet("/v1/agenda");
    }
}