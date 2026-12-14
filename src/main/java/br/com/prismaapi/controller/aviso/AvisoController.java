package br.com.prismaapi.controller.aviso;

import br.com.prismaapi.model.dto.aviso.AdiarAvisoRequestDTO;
import br.com.prismaapi.model.dto.aviso.AvisoResponseDTO;
import br.com.prismaapi.model.dto.aviso.PreferenciasAvisosRequestDTO;
import br.com.prismaapi.model.dto.aviso.PreferenciasAvisosResponseDTO;
import br.com.prismaapi.service.aviso.AvisoService;
import br.com.prismaapi.service.aviso.PreferenciasAvisosService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/v1/avisos")
public class AvisoController implements AvisoDocs {

    private final AvisoService avisoService;
    private final PreferenciasAvisosService preferenciasAvisosService;

    @Override
    public ResponseEntity<List<AvisoResponseDTO>> listarAvisos() {
        return ResponseEntity.ok(avisoService.listar());
    }

    @Override
    public ResponseEntity<PreferenciasAvisosResponseDTO> buscarPreferenciasAvisos() {
        return ResponseEntity.ok(preferenciasAvisosService.buscar());
    }

    @Override
    public ResponseEntity<AvisoResponseDTO> salvarLeituraAviso(String id) {
        return ResponseEntity.status(HttpStatus.CREATED).body(avisoService.salvarLeitura(id));
    }

    @Override
    public ResponseEntity<AvisoResponseDTO> salvarAdiamentoAviso(String id, AdiarAvisoRequestDTO adiarAvisoRequestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(avisoService.salvarAdiamento(id, adiarAvisoRequestDTO));
    }

    @Override
    public ResponseEntity<List<AvisoResponseDTO>> salvarLeituraAvisos() {
        return ResponseEntity.status(HttpStatus.CREATED).body(avisoService.salvarLeituras());
    }

    @Override
    public ResponseEntity<PreferenciasAvisosResponseDTO> atualizarPreferenciasAvisos(PreferenciasAvisosRequestDTO preferenciasAvisosRequestDTO) {
        return ResponseEntity.ok(preferenciasAvisosService.atualizar(preferenciasAvisosRequestDTO));
    }

    @Override
    public ResponseEntity<Void> deletarLeituraAviso(String id) {
        avisoService.deletarLeitura(id);
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<Void> deletarLeiturasAvisos() {
        avisoService.deletarLeituras();
        return ResponseEntity.noContent().build();
    }
}