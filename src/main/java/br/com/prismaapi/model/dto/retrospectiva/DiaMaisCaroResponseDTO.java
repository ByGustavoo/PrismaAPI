package br.com.prismaapi.model.dto.retrospectiva;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Schema(description = "Representa o dia do ano com mais despesas e o que foi gasto nele.")
public record DiaMaisCaroResponseDTO(

        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate data,

        BigDecimal valor,

        List<GastoDoDiaResponseDTO> gastos

) {}