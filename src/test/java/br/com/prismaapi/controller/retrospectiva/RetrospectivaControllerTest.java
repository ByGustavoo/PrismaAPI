package br.com.prismaapi.controller.retrospectiva;

import br.com.prismaapi.config.AbstractControllerTest;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Year;

@SpringBootTest
class RetrospectivaControllerTest extends AbstractControllerTest {

    @Test
    void buscarRetrospectivaTest() throws Exception {
        testGet("/v1/retrospectivas/" + Year.now().getValue());
    }
}