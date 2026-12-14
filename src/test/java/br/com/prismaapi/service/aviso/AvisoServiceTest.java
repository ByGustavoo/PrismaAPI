package br.com.prismaapi.service.aviso;

import br.com.prismaapi.config.AbstractTest;
import br.com.prismaapi.model.dto.aviso.AdiarAvisoRequestDTO;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class AvisoServiceTest extends AbstractTest {

    @Autowired
    private AvisoService avisoService;

    @Test
    void listarTest() {
        var avisos = Assertions.assertDoesNotThrow(() -> avisoService.listar());
        Assertions.assertNotNull(avisos);
    }

    @Test
    void salvarLeituraTest() {
        var idAviso = avisoService.listar().getFirst().id();

        var aviso = Assertions.assertDoesNotThrow(() -> avisoService.salvarLeitura(idAviso));
        Assertions.assertNotNull(aviso);
    }

    @Test
    void salvarAdiamentoTest() {
        var idAviso = avisoService.listar().getFirst().id();
        var adiarAvisoRequestDTO = new AdiarAvisoRequestDTO(
                3);

        var aviso = Assertions.assertDoesNotThrow(() -> avisoService.salvarAdiamento(idAviso, adiarAvisoRequestDTO));
        Assertions.assertNotNull(aviso);
    }

    @Test
    void deletarLeituraTest() {
        var idAviso = avisoService.listar().getFirst().id();

        avisoService.salvarLeitura(idAviso);

        Assertions.assertDoesNotThrow(() -> avisoService.deletarLeitura(idAviso));
    }

    @Test
    void salvarLeiturasTest() {
        var avisos = Assertions.assertDoesNotThrow(() -> avisoService.salvarLeituras());
        Assertions.assertNotNull(avisos);
    }

    @Test
    void deletarLeiturasTest() {
        Assertions.assertDoesNotThrow(() -> avisoService.deletarLeituras());
    }
}