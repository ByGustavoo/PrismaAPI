package br.com.prismaapi.model.dto.meta;

import br.com.prismaapi.enums.SituacaoMeta;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Representa o modelo de requisição para cadastrar uma Meta com o primeiro preço.")
public record MetaRequestDTO(

        String nome,

        String url,

        String urlImagem,

        BigDecimal preco,

        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate data,

        SituacaoMeta situacao,

        String observacoes

) {}