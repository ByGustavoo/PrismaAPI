package br.com.prismaapi.model.dto.simulacao;

import br.com.prismaapi.enums.FormaCompra;
import br.com.prismaapi.enums.VereditoCompra;
import br.com.prismaapi.model.dto.previsao.MenorSaldoResponseDTO;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Representa uma forma de pagar a compra simulada e o efeito dela no saldo previsto.")
public record OpcaoCompraResponseDTO(

        FormaCompra forma,

        VereditoCompra veredito,

        BigDecimal valorTotal,

        Integer parcelas,

        BigDecimal valorParcela,

        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate primeiroPagamento,

        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate ultimoPagamento,

        MenorSaldoResponseDTO menorSaldo,

        BigDecimal valorMaximo,

        @JsonFormat(pattern = "yyyy-MM")
        YearMonth cabeAPartirDe,

        LimiteSimulacaoResponseDTO limite

) {}