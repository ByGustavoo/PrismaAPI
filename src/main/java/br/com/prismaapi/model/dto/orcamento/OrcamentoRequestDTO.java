package br.com.prismaapi.model.dto.orcamento;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Representa o modelo de requisição para salvar um Orçamento.")
public record OrcamentoRequestDTO(

        UUID idCategoria,

        BigDecimal limiteMensal

) {}