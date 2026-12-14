package br.com.prismaapi.model.dto.investimento;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Schema(description = "Representa o modelo de requisição para registrar um resgate num Investimento.")
public record ResgateInvestimentoRequestDTO(

        BigDecimal valor,

        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate data,

        UUID idConta,

        String descricao

) {}