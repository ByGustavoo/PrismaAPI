package br.com.prismaapi.model.dto.limitegasto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Representa o modelo de requisição para atualizar as regras do limite de gastos do mês.")
public record LimiteGastoRequestDTO(

        Boolean rendaAtiva,

        @Schema(description = "Quanto da renda do mês pode ser gasto, de 10 a 100.")
        Integer percentualRenda,

        Boolean costumeAtivo,

        @Schema(description = "Quanto gastar a menos que a média dos últimos três meses, de 0 a 50.")
        Integer percentualCostume

) {}