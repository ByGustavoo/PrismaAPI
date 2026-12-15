package br.com.prismaapi.controller.retrospectiva;

import br.com.prismaapi.model.dto.retrospectiva.RetrospectivaResponseDTO;
import br.com.prismaapi.service.retrospectiva.RetrospectivaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/v1/retrospectivas")
public class RetrospectivaController implements RetrospectivaDocs {

    private final RetrospectivaService retrospectivaService;

    @Override
    public ResponseEntity<RetrospectivaResponseDTO> buscarRetrospectiva(Integer ano) {
        return ResponseEntity.ok(retrospectivaService.buscar(ano));
    }
}