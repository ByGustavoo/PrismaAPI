package br.com.prismaapi.model.dto.investimento;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Representa o modelo de requisição para informar o saldo atual de um Investimento.")
public record SaldoInvestimentoRequestDTO(

        BigDecimal valorAtual,

        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate data,

        String descricao

) {}