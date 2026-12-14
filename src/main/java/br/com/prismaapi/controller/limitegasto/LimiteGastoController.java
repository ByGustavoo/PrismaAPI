package br.com.prismaapi.controller.limitegasto;

import br.com.prismaapi.model.dto.limitegasto.LimiteGastoRequestDTO;
import br.com.prismaapi.model.dto.limitegasto.LimiteGastoResponseDTO;
import br.com.prismaapi.service.limitegasto.LimiteGastoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/v1/limite-gastos")
public class LimiteGastoController implements LimiteGastoDocs {

    private final LimiteGastoService limiteGastoService;

    @Override
    public ResponseEntity<LimiteGastoResponseDTO> buscarLimiteGasto() {
        return ResponseEntity.ok(limiteGastoService.buscar());
    }

    @Override
    public ResponseEntity<LimiteGastoResponseDTO> atualizarLimiteGasto(LimiteGastoRequestDTO limiteGastoRequestDTO) {
        return ResponseEntity.ok(limiteGastoService.atualizar(limiteGastoRequestDTO));
    }
}