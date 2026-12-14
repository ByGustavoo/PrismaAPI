package br.com.prismaapi.controller.tela;

import br.com.prismaapi.model.dto.tela.TelasOcultasRequestDTO;
import br.com.prismaapi.model.dto.tela.TelasOcultasResponseDTO;
import br.com.prismaapi.service.tela.TelaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/v1/telas")
public class TelaController implements TelaDocs {

    private final TelaService telaService;

    @Override
    public ResponseEntity<TelasOcultasResponseDTO> buscarTelasOcultas() {
        return ResponseEntity.ok(telaService.buscarOcultas());
    }

    @Override
    public ResponseEntity<TelasOcultasResponseDTO> atualizarTelasOcultas(TelasOcultasRequestDTO telasOcultasRequestDTO) {
        return ResponseEntity.ok(telaService.atualizarOcultas(telasOcultasRequestDTO));
    }
}