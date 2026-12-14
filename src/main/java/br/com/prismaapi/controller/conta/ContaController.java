package br.com.prismaapi.controller.conta;

import br.com.prismaapi.model.dto.conta.ContaRequestDTO;
import br.com.prismaapi.model.dto.conta.ContaResponseDTO;
import br.com.prismaapi.model.dto.conta.OrigemResponseDTO;
import br.com.prismaapi.service.conta.ContaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/v1/contas")
public class ContaController implements ContaDocs {

    private final ContaService contaService;

    @Override
    public ResponseEntity<List<ContaResponseDTO>> listarContas() {
        return ResponseEntity.ok(contaService.listar());
    }

    @Override
    public ResponseEntity<List<OrigemResponseDTO>> listarOrigens() {
        return ResponseEntity.ok(contaService.listarOrigens());
    }

    @Override
    public ResponseEntity<ContaResponseDTO> salvarConta(ContaRequestDTO contaRequestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(contaService.salvar(contaRequestDTO));
    }

    @Override
    public ResponseEntity<ContaResponseDTO> atualizarConta(UUID id, ContaRequestDTO contaRequestDTO) {
        return ResponseEntity.ok(contaService.atualizar(id, contaRequestDTO));
    }

    @Override
    public ResponseEntity<Void> deletarConta(UUID id) {
        contaService.deletar(id);
        return ResponseEntity.noContent().build();
    }
}