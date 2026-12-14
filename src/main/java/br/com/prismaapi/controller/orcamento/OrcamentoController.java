package br.com.prismaapi.controller.orcamento;

import br.com.prismaapi.model.dto.orcamento.OrcamentoRequestDTO;
import br.com.prismaapi.model.dto.orcamento.OrcamentoResponseDTO;
import br.com.prismaapi.model.dto.orcamento.VisaoGeralOrcamentoResponseDTO;
import br.com.prismaapi.service.orcamento.OrcamentoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/v1/orcamentos")
public class OrcamentoController implements OrcamentoDocs {

    private final OrcamentoService orcamentoService;

    @Override
    public ResponseEntity<VisaoGeralOrcamentoResponseDTO> buscarVisaoGeral(YearMonth mes) {
        return ResponseEntity.ok(orcamentoService.visaoGeral(mes));
    }

    @Override
    public ResponseEntity<OrcamentoResponseDTO> salvarOrcamento(OrcamentoRequestDTO orcamentoRequestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orcamentoService.salvar(orcamentoRequestDTO));
    }

    @Override
    public ResponseEntity<OrcamentoResponseDTO> atualizarOrcamento(UUID id, OrcamentoRequestDTO orcamentoRequestDTO) {
        return ResponseEntity.ok(orcamentoService.atualizar(id, orcamentoRequestDTO));
    }

    @Override
    public ResponseEntity<Void> deletarOrcamento(UUID id) {
        orcamentoService.deletar(id);
        return ResponseEntity.noContent().build();
    }
}