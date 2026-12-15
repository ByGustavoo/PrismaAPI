package br.com.prismaapi.model.dto.retrospectiva;

import br.com.prismaapi.model.dto.categoria.CategoriaResponseDTO;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Representa uma despesa do dia mais caro.")
public record GastoDoDiaResponseDTO(

        UUID id,

        String descricao,

        BigDecimal valor,

        @JsonInclude(JsonInclude.Include.NON_NULL)
        CategoriaResponseDTO categoria

) {}