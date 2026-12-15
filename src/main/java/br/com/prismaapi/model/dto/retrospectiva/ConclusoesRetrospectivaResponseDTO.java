package br.com.prismaapi.model.dto.retrospectiva;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Representa as compras parceladas quitadas e as metas compradas no ano.")
public record ConclusoesRetrospectivaResponseDTO(

        List<CompraQuitadaResponseDTO> comprasQuitadas,

        List<MetaCompradaResponseDTO> metasCompradas

) {}