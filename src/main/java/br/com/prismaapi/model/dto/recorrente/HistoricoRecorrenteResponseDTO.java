package br.com.prismaapi.model.dto.recorrente;

import br.com.prismaapi.enums.Tendencia;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

@Schema(description = "Representa as cobranças de uma Recorrente nos últimos 12 meses e a análise delas.")
public record HistoricoRecorrenteResponseDTO(

        List<CobrancaRecorrenteResponseDTO> cobrancas,

        Integer quantidade,

        BigDecimal totalPago,

        BigDecimal primeiroValor,

        BigDecimal ultimoValor,

        BigDecimal menorValor,

        BigDecimal maiorValor,

        BigDecimal valorMedio,

        @Schema(description = "Último valor menos o primeiro.")
        BigDecimal variacao,

        @JsonInclude(JsonInclude.Include.NON_NULL)
        BigDecimal variacaoPercentual,

        Tendencia tendencia,

        @Schema(description = "Só nas assinaturas, quando o valor mudou nos últimos 12 meses.")
        @JsonInclude(JsonInclude.Include.NON_NULL)
        MudancaPrecoRecorrenteResponseDTO mudanca

) {}
