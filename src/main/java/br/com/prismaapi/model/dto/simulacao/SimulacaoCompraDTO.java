package br.com.prismaapi.model.dto.simulacao;

import br.com.prismaapi.enums.FormaCompra;
import br.com.prismaapi.model.dto.previsao.MenorSaldoDTO;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Representa a simulação de uma compra sobre o saldo previsto dos próximos meses.")
public record SimulacaoCompraDTO(

        BigDecimal saldoAtual,

        BigDecimal saldoMinimo,

        MenorSaldoDTO menorSaldoSemCompra,

        FormaCompra recomendacao,

        OpcaoCompraDTO aVista,

        OpcaoCompraDTO parcelado,

        List<MesSimulacaoDTO> meses

) {}