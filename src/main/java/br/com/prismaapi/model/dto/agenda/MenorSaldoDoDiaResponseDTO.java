package br.com.prismaapi.model.dto.agenda;

import br.com.prismaapi.enums.SituacaoSaldo;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Representa o dia de menor saldo do mês; no mês corrente, só de hoje em diante.")
public record MenorSaldoDoDiaResponseDTO(

        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate data,

        BigDecimal saldo,

        @Schema(description = "NEGATIVO abaixo de zero, APERTADO abaixo do gasto variável médio e TRANQUILO no resto")
        SituacaoSaldo situacao

) {}