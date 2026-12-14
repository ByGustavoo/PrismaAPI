package br.com.prismaapi.model.dto.tela;

import br.com.prismaapi.enums.Tela;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Representa o modelo de requisição para definir as telas ocultas do menu lateral.")
public record TelasOcultasRequestDTO(

        List<Tela> telas

) {}