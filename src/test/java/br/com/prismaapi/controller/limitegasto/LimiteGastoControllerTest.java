package br.com.prismaapi.controller.limitegasto;

import br.com.prismaapi.config.AbstractControllerTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

@SpringBootTest
class LimiteGastoControllerTest extends AbstractControllerTest {

    private String atualizarLimiteGastoRequest;

    @BeforeEach
    void setUp() throws IOException {
        if (atualizarLimiteGastoRequest == null) {
            atualizarLimiteGastoRequest = new String(Files.readAllBytes(Paths.get("src/test/resources/requests/limitegasto/atualizarLimiteGastoRequest.json")));
        }
    }

    @Test
    void buscarLimiteGastoTest() throws Exception {
        testGet("/v1/limite-gastos");
    }

    @Test
    void atualizarLimiteGastoTest() throws Exception {
        testPut("/v1/limite-gastos", atualizarLimiteGastoRequest);
    }
}