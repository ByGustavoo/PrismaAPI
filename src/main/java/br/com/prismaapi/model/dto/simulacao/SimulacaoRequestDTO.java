package br.com.prismaapi.model.dto.simulacao;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Representa a compra a ser simulada.")
public record SimulacaoRequestDTO(

        @Parameter(description = "Preço à vista; sem ele, a resposta diz só quanto cabe em cada forma", example = "3600.00")
        BigDecimal valorAVista,

        @Parameter(description = "Total a prazo, com os juros; sem ele, vale o preço à vista", example = "4000.00")
        BigDecimal valorParcelado,

        @Parameter(description = "Quantidade de parcelas, de 1 a 24; vem junto com idCartao", example = "10")
        Short parcelas,

        @Parameter(description = "Id do cartão de crédito; sem ele, só a compra à vista é simulada")
        UUID idCartao,

        @Parameter(description = "Valor que o saldo deve manter no fim de cada mês; sem ele, zero", example = "1000.00")
        BigDecimal saldoMinimo

) {}