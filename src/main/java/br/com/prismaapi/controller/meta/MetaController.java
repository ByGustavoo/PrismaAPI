package br.com.prismaapi.controller.meta;

import br.com.prismaapi.model.dto.meta.AtualizarMetaRequestDTO;
import br.com.prismaapi.model.dto.meta.FiltroMetaRequestDTO;
import br.com.prismaapi.model.dto.meta.MetaRequestDTO;
import br.com.prismaapi.model.dto.meta.MetaResponseDTO;
import br.com.prismaapi.model.dto.meta.ResumoMetasResponseDTO;
import br.com.prismaapi.model.dto.metapreco.MetaPrecoRequestDTO;
import br.com.prismaapi.service.meta.MetaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/v1/metas")
public class MetaController implements MetaDocs {

    private final MetaService metaService;

    @Override
    public ResponseEntity<ResumoMetasResponseDTO> listarMetas(FiltroMetaRequestDTO filtroMetaRequestDTO) {
        return ResponseEntity.ok(metaService.listar(filtroMetaRequestDTO));
    }

    @Override
    public ResponseEntity<MetaResponseDTO> salvarMeta(MetaRequestDTO metaRequestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(metaService.salvar(metaRequestDTO));
    }

    @Override
    public ResponseEntity<MetaResponseDTO> salvarPreco(UUID id, MetaPrecoRequestDTO metaPrecoRequestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(metaService.salvarPreco(id, metaPrecoRequestDTO));
    }

    @Override
    public ResponseEntity<MetaResponseDTO> atualizarMeta(UUID id, AtualizarMetaRequestDTO atualizarMetaRequestDTO) {
        return ResponseEntity.ok(metaService.atualizar(id, atualizarMetaRequestDTO));
    }

    @Override
    public ResponseEntity<Void> deletarMeta(UUID id) {
        metaService.deletar(id);
        return ResponseEntity.noContent().build();
    }
}