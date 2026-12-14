package br.com.prismaapi.model.dto.aviso;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Representa o modelo de requisição para adiar um aviso por alguns dias.")
public record AdiarAvisoRequestDTO(

        Integer dias

) {}