package br.com.prismaapi.controller.compraparcelada;

import br.com.prismaapi.model.dto.compraparcelada.CompraParceladaRequestDTO;
import br.com.prismaapi.model.dto.compraparcelada.CompraParceladaResponseDTO;
import br.com.prismaapi.model.dto.compraparcelada.PagamentoParcelaResponseDTO;
import br.com.prismaapi.model.dto.compraparcelada.PlanoCompraParceladaResponseDTO;
import br.com.prismaapi.service.compraparcelada.CompraParceladaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/v1/compras-parceladas")
public class CompraParceladaController implements CompraParceladaDocs {

    private final CompraParceladaService compraParceladaService;

    @Override
    public ResponseEntity<List<PlanoCompraParceladaResponseDTO>> listarComprasParceladas(UUID idCartao) {
        return ResponseEntity.ok(compraParceladaService.listar(idCartao));
    }

    @Override
    public ResponseEntity<CompraParceladaResponseDTO> salvarCompraParcelada(CompraParceladaRequestDTO compraParceladaRequestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(compraParceladaService.salvar(compraParceladaRequestDTO));
    }

    @Override
    public ResponseEntity<PagamentoParcelaResponseDTO> salvarPagamentoParcela(UUID id, Integer numero) {
        return ResponseEntity.status(HttpStatus.CREATED).body(compraParceladaService.salvarPagamento(id, numero));
    }

    @Override
    public ResponseEntity<CompraParceladaResponseDTO> atualizarCompraParcelada(UUID id, CompraParceladaRequestDTO compraParceladaRequestDTO) {
        return ResponseEntity.ok(compraParceladaService.atualizar(id, compraParceladaRequestDTO));
    }

    @Override
    public ResponseEntity<Void> deletarCompraParcelada(UUID id) {
        compraParceladaService.deletar(id);
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<Void> deletarPagamentoParcela(UUID id, Integer numero) {
        compraParceladaService.deletarPagamento(id, numero);
        return ResponseEntity.noContent().build();
    }
}