package br.com.prismaapi.model.dto.retrospectiva;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.YearMonth;

@Schema(description = "Representa um mês da retrospectiva: o que entrou, o que saiu e o saldo e o patrimônio no fim dele.")
public record MesRetrospectivaResponseDTO(

        @JsonFormat(pattern = "yyyy-MM")
        YearMonth mes,

        String rotulo,

        BigDecimal entrou,

        BigDecimal saiu,

        BigDecimal sobrou,

        @Schema(description = "Saldo das contas do total no fim do mês, ou hoje no mês corrente.")
        BigDecimal saldo,

        @Schema(description = "Saldo somado à carteira de investimentos no fim do mês.")
        BigDecimal patrimonio,

        Boolean fechado

) {}