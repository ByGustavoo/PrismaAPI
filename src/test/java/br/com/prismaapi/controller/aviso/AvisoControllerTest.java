package br.com.prismaapi.controller.aviso;

import br.com.prismaapi.config.AbstractControllerTest;
import br.com.prismaapi.service.aviso.AvisoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

@SpringBootTest
class AvisoControllerTest extends AbstractControllerTest {

    private String salvarAdiamentoAvisoRequest;
    private String atualizarPreferenciasAvisosRequest;

    @Autowired
    private AvisoService avisoService;

    @BeforeEach
    void setUp() throws IOException {
        if (salvarAdiamentoAvisoRequest == null) {
            salvarAdiamentoAvisoRequest = new String(Files.readAllBytes(Paths.get("src/test/resources/requests/aviso/salvarAdiamentoAvisoRequest.json")));
        }

        if (atualizarPreferenciasAvisosRequest == null) {
            atualizarPreferenciasAvisosRequest = new String(Files.readAllBytes(Paths.get("src/test/resources/requests/aviso/atualizarPreferenciasAvisosRequest.json")));
        }
    }

    @Test
    void listarAvisosTest() throws Exception {
        testGet("/v1/avisos");
    }

    @Test
    void salvarLeituraAvisoTest() throws Exception {
        var idAviso = avisoService.listar().getFirst().id();

        testPost("/v1/avisos/" + idAviso + "/leitura", "");
    }

    @Test
    void salvarAdiamentoAvisoTest() throws Exception {
        var idAviso = avisoService.listar().getFirst().id();

        testPost("/v1/avisos/" + idAviso + "/adiamento", salvarAdiamentoAvisoRequest);
    }

    @Test
    void deletarLeituraAvisoTest() throws Exception {
        var idAviso = avisoService.listar().getFirst().id();

        avisoService.salvarLeitura(idAviso);

        testDelete("/v1/avisos/" + idAviso + "/leitura");
    }

    @Test
    void salvarLeituraAvisosTest() throws Exception {
        testPost("/v1/avisos/leitura", "");
    }

    @Test
    void deletarLeiturasAvisosTest() throws Exception {
        testDelete("/v1/avisos/leitura");
    }

    @Test
    void buscarPreferenciasAvisosTest() throws Exception {
        testGet("/v1/avisos/preferencias");
    }

    @Test
    void atualizarPreferenciasAvisosTest() throws Exception {
        testPut("/v1/avisos/preferencias", atualizarPreferenciasAvisosRequest);
    }
}