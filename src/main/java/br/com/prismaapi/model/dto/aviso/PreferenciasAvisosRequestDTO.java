package br.com.prismaapi.model.dto.aviso;

import br.com.prismaapi.enums.TipoAviso;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Representa o modelo de requisição para atualizar as preferências dos avisos do sino: tipos desligados, antecedência e lembretes.")
public record PreferenciasAvisosRequestDTO(

        List<TipoAviso> tiposDesligados,

        Integer diasAntecedencia,

        Integer percentualLimiteCartao,

        Integer diasLembreteInvestimento,

        Integer diasLembreteMeta

) {}