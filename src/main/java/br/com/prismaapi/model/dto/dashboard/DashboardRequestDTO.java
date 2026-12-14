package br.com.prismaapi.model.dto.dashboard;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.YearMonth;

@Schema(description = "Representa o recorte de meses do resumo do dashboard.")
public record DashboardRequestDTO(

        @Parameter(description = "Primeiro mês do recorte", example = "2026-09")
        @DateTimeFormat(pattern = "yyyy-MM")
        YearMonth dataInicial,

        @Parameter(description = "Último mês do recorte, inclusivo", example = "2026-09")
        @DateTimeFormat(pattern = "yyyy-MM")
        YearMonth dataFinal

) {}