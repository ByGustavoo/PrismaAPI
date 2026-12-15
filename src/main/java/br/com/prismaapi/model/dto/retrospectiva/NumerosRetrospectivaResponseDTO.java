package br.com.prismaapi.model.dto.retrospectiva;

import br.com.prismaapi.model.dto.dashboard.variacao.VariacaoResponseDTO;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Representa quanto entrou, quanto saiu e quanto ficou no ano.")
public record NumerosRetrospectivaResponseDTO(

        BigDecimal entrou,

        BigDecimal saiu,

        BigDecimal ficou,

        Integer quantidadeLancamentos,

        @Schema(description = "Comparação do que entrou com o mesmo trecho do ano anterior, só quando ele tem lançamentos nos mesmos meses.")
        @JsonInclude(JsonInclude.Include.NON_NULL)
        VariacaoResponseDTO variacaoEntrou,

        @JsonInclude(JsonInclude.Include.NON_NULL)
        VariacaoResponseDTO variacaoSaiu

) {}