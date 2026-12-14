package br.com.prismaapi.controller.fatura;

import br.com.prismaapi.model.dto.fatura.DetalheFaturaResponseDTO;
import br.com.prismaapi.model.dto.fatura.FaturaCartaoResponseDTO;
import br.com.prismaapi.model.dto.fatura.FiltroFaturaRequestDTO;
import br.com.prismaapi.service.fatura.FaturaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/v1/faturas")
public class FaturaController implements FaturaDocs {

    private final FaturaService faturaService;

    @Override
    public ResponseEntity<List<FaturaCartaoResponseDTO>> listarFaturas(FiltroFaturaRequestDTO filtroFaturaRequestDTO) {
        return ResponseEntity.ok(faturaService.listar(filtroFaturaRequestDTO));
    }

    @Override
    public ResponseEntity<DetalheFaturaResponseDTO> buscarFatura(String id) {
        return ResponseEntity.ok(faturaService.detalhar(id));
    }

    @Override
    public ResponseEntity<FaturaCartaoResponseDTO> salvarPagamentoFatura(String id) {
        return ResponseEntity.status(HttpStatus.CREATED).body(faturaService.salvarPagamento(id));
    }

    @Override
    public ResponseEntity<Void> deletarPagamentoFatura(String id) {
        faturaService.deletarPagamento(id);
        return ResponseEntity.noContent().build();
    }
}