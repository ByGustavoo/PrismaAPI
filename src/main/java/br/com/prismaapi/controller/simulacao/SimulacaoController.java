package br.com.prismaapi.controller.simulacao;

import br.com.prismaapi.model.dto.simulacao.FiltroSimulacaoCompraDTO;
import br.com.prismaapi.model.dto.simulacao.SimulacaoCompraDTO;
import br.com.prismaapi.service.simulacao.SimulacaoCompraService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/v1/simulacoes")
public class SimulacaoController implements SimulacaoDocs {

    private final SimulacaoCompraService simulacaoCompraService;

    @Override
    public ResponseEntity<SimulacaoCompraDTO> buscarSimulacaoCompra(BigDecimal valorAVista, BigDecimal valorParcelado, Short parcelas, UUID idCartao, BigDecimal saldoMinimo) {
        return ResponseEntity.ok(simulacaoCompraService.simular(new FiltroSimulacaoCompraDTO(valorAVista, valorParcelado, parcelas, idCartao, saldoMinimo)));
    }
}