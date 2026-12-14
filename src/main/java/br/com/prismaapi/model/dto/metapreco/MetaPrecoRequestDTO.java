package br.com.prismaapi.model.dto.metapreco;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Representa o modelo de requisição para registrar um Preço de Meta.")
public record MetaPrecoRequestDTO(

        BigDecimal preco,

        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate data,

        String observacao

) {}