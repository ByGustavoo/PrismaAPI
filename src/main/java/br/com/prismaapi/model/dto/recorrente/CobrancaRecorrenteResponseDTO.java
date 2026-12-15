package br.com.prismaapi.model.dto.recorrente;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Representa uma cobrança de uma Recorrente: um lançamento ligado a ela.")
public record CobrancaRecorrenteResponseDTO(

        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate data,

        BigDecimal valor

) {}
