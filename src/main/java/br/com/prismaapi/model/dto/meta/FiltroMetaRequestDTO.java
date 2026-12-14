package br.com.prismaapi.model.dto.meta;

import br.com.prismaapi.enums.SituacaoMeta;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Representa os filtros da listagem de metas.")
public record FiltroMetaRequestDTO(

        @Parameter(description = "Situação da meta", example = "ACOMPANHANDO")
        SituacaoMeta situacao,

        @Parameter(description = "Texto buscado no nome e na observação", example = "notebook")
        String busca

) {}