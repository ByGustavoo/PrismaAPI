package br.com.prismaapi.model.dto.fatura;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.YearMonth;
import java.util.UUID;

@Schema(description = "Representa os filtros da listagem de faturas.")
public record FiltroFaturaRequestDTO(

        @Parameter(description = "Id do cartão de crédito; sem ele, retorna as faturas de todos")
        UUID idCartao,

        @Parameter(description = "Primeiro mês do recorte, pelo mês em que a fatura fecha", example = "2026-08")
        @DateTimeFormat(pattern = "yyyy-MM")
        YearMonth dataInicial,

        @Parameter(description = "Último mês do recorte, inclusivo", example = "2026-12")
        @DateTimeFormat(pattern = "yyyy-MM")
        YearMonth dataFinal

) {}