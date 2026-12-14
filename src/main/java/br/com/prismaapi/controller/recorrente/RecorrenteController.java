package br.com.prismaapi.controller.recorrente;

import br.com.prismaapi.model.dto.recorrente.RecorrenteRequestDTO;
import br.com.prismaapi.model.dto.recorrente.RecorrenteResponseDTO;
import br.com.prismaapi.model.dto.recorrente.ResumoRecorrentesResponseDTO;
import br.com.prismaapi.service.recorrente.RecorrenteService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/v1/recorrentes")
public class RecorrenteController implements RecorrenteDocs {

    private final RecorrenteService recorrenteService;

    @Override
    public ResponseEntity<ResumoRecorrentesResponseDTO> listarRecorrentes() {
        return ResponseEntity.ok(recorrenteService.resumir());
    }

    @Override
    public ResponseEntity<RecorrenteResponseDTO> salvarRecorrente(RecorrenteRequestDTO recorrenteRequestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(recorrenteService.salvar(recorrenteRequestDTO));
    }

    @Override
    public ResponseEntity<RecorrenteResponseDTO> atualizarRecorrente(UUID id, RecorrenteRequestDTO recorrenteRequestDTO) {
        return ResponseEntity.ok(recorrenteService.atualizar(id, recorrenteRequestDTO));
    }

    @Override
    public ResponseEntity<Void> deletarRecorrente(UUID id) {
        recorrenteService.deletar(id);
        return ResponseEntity.noContent().build();
    }
}