package br.com.prismaapi.model.dto.retrospectiva;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Representa o patrimônio no começo e no fim do ano, separado entre contas e investimentos.")
public record PatrimonioRetrospectivaResponseDTO(

        @Schema(description = "Saldo somado à carteira no fim do ano anterior.")
        BigDecimal inicio,

        BigDecimal fim,

        BigDecimal diferenca,

        BigDecimal contas,

        BigDecimal investimentos

) {}