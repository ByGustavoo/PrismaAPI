package br.com.prismaapi.model.dto.relatorio;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Schema(description = "Representa o recorte de datas do relatório.")
public record RelatorioRequestDTO(

        @Parameter(description = "Início do recorte, inclusivo", example = "2026-09-01")
        @DateTimeFormat(pattern = "yyyy-MM-dd")
        LocalDate dataInicial,

        @Parameter(description = "Fim do recorte, inclusivo", example = "2026-09-30")
        @DateTimeFormat(pattern = "yyyy-MM-dd")
        LocalDate dataFinal

) {}