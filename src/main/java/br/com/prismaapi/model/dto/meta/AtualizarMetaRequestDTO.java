package br.com.prismaapi.model.dto.meta;

import br.com.prismaapi.enums.SituacaoMeta;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Representa o modelo de requisição para atualizar uma Meta, sem mexer no preço.")
public record AtualizarMetaRequestDTO(

        String nome,

        String url,

        String urlImagem,

        SituacaoMeta situacao,

        String observacoes

) {}