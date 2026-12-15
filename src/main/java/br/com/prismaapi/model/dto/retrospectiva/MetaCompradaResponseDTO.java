package br.com.prismaapi.model.dto.retrospectiva;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Representa uma meta marcada como comprada no ano, com o primeiro e o último preço registrados.")
public record MetaCompradaResponseDTO(

        UUID id,

        String nome,

        BigDecimal precoInicial,

        BigDecimal precoFinal

) {}