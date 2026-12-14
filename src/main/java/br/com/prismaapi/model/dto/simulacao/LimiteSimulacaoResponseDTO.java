package br.com.prismaapi.model.dto.simulacao;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Representa o limite do cartão antes e depois da compra simulada.")
public record LimiteSimulacaoResponseDTO(

        BigDecimal limiteCredito,

        BigDecimal comprometidoAntes,

        BigDecimal comprometidoDepois,

        Boolean cabe

) {}