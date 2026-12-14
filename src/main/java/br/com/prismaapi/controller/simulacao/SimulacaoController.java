package br.com.prismaapi.controller.simulacao;

import br.com.prismaapi.model.dto.simulacao.SimulacaoRequestDTO;
import br.com.prismaapi.model.dto.simulacao.SimulacaoResponseDTO;
import br.com.prismaapi.service.simulacao.SimulacaoCompraService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/v1/simulacoes")
public class SimulacaoController implements SimulacaoDocs {

    private final SimulacaoCompraService simulacaoCompraService;

    @Override
    public ResponseEntity<SimulacaoResponseDTO> buscarSimulacaoCompra(SimulacaoRequestDTO simulacaoRequestDTO) {
        return ResponseEntity.ok(simulacaoCompraService.simular(simulacaoRequestDTO));
    }
}