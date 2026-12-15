package br.com.prismaapi.model.dto.recorrente;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Representa a última mudança de valor de uma assinatura nos últimos 12 meses, sem contar cobrança isolada que voltou ao normal na seguinte.")
public record MudancaPrecoRecorrenteResponseDTO(

        BigDecimal valorAnterior,

        BigDecimal valorAtual,

        BigDecimal diferenca,

        BigDecimal percentual,

        @Schema(description = "Data da primeira cobrança com o valor novo.")
        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate data

) {}
