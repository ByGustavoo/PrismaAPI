package br.com.prismaapi.controller.relatorio;

import br.com.prismaapi.model.dto.relatorio.RelatorioRequestDTO;
import br.com.prismaapi.model.dto.relatorio.RelatorioResponseDTO;
import br.com.prismaapi.service.relatorio.RelatorioService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/v1/relatorios")
public class RelatorioController implements RelatorioDocs {

    private final RelatorioService relatorioService;

    @Override
    public ResponseEntity<RelatorioResponseDTO> buscarResumo(RelatorioRequestDTO relatorioRequestDTO) {
        return ResponseEntity.ok(relatorioService.resumir(relatorioRequestDTO));
    }
}