package br.com.prismaapi.model.dto.investimento;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Schema(description = "Representa o modelo de requisição para cadastrar uma ação pela quantidade comprada e pelo preço por ação.")
public record AcaoRequestDTO(

        String codigo,

        String nome,

        String instituicao,

        BigDecimal quantidade,

        BigDecimal precoUnitario,

        BigDecimal taxas,

        BigDecimal cotacao,

        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate dataInicio,

        Boolean reservaEmergencia,

        UUID idConta,

        String observacoes

) {}