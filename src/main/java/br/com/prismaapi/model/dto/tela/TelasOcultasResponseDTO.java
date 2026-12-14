package br.com.prismaapi.model.dto.tela;

import br.com.prismaapi.enums.Tela;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Representa as telas ocultas do menu lateral, na ordem em que aparecem nele.")
public record TelasOcultasResponseDTO(

        List<Tela> telas

) {}