package br.com.prismaapi.model.dto.limitegasto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Representa as regras do limite de gastos e os valores do mês corrente em que elas se aplicam.")
public record LimiteGastoResponseDTO(

        Boolean rendaAtiva,

        Integer percentualRenda,

        Boolean costumeAtivo,

        Integer percentualCostume,

        @Schema(description = "Mês dos valores, no formato yyyy-MM.")
        String mes,

        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(description = "O que já entrou mais o que ainda vai entrar no mês, ou a média dos últimos três meses quando o mês não tem receita. Omitida quando não há receita nenhuma.")
        BigDecimal renda,

        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(description = "Média de gasto dos últimos três meses. Omitida quando não há histórico.")
        BigDecimal costume

) {}