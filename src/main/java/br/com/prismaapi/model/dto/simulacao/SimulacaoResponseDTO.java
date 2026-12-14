package br.com.prismaapi.model.dto.simulacao;

import br.com.prismaapi.enums.FormaCompra;
import br.com.prismaapi.model.dto.previsao.MenorSaldoResponseDTO;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Representa a simulação de uma compra sobre o saldo previsto dos próximos meses.")
public record SimulacaoResponseDTO(

        BigDecimal saldoAtual,

        BigDecimal saldoMinimo,

        MenorSaldoResponseDTO menorSaldoSemCompra,

        FormaCompra recomendacao,

        OpcaoCompraResponseDTO aVista,

        OpcaoCompraResponseDTO parcelado,

        List<MesSimulacaoResponseDTO> meses

) {}