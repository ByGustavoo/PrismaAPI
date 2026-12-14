package br.com.prismaapi.model.dto.aviso;

import br.com.prismaapi.enums.TipoAviso;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Representa as preferências dos avisos do sino: tipos desligados, antecedência e lembretes.")
public record PreferenciasAvisosResponseDTO(

        List<TipoAviso> tiposDesligados,

        Integer diasAntecedencia,

        Integer percentualLimiteCartao,

        Integer diasLembreteInvestimento,

        Integer diasLembreteMeta

) {}