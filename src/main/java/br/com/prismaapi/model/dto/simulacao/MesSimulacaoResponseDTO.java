package br.com.prismaapi.model.dto.simulacao;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.YearMonth;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Representa o saldo no fim de um mês sem a compra e com ela em cada forma de pagamento.")
public record MesSimulacaoResponseDTO(

        @JsonFormat(pattern = "yyyy-MM")
        YearMonth mes,

        String rotulo,

        BigDecimal saldoSemCompra,

        BigDecimal saldoAVista,

        BigDecimal saldoParcelado

) {}