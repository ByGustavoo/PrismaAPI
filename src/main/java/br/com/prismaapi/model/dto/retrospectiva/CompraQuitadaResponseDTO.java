package br.com.prismaapi.model.dto.retrospectiva;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Schema(description = "Representa uma compra parcelada cuja última parcela foi paga no ano.")
public record CompraQuitadaResponseDTO(

        UUID id,

        String descricao,

        BigDecimal valorTotal,

        Short parcelas,

        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate quitadaEm

) {}