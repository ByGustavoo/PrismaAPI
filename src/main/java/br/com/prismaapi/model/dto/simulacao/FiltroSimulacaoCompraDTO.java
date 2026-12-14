package br.com.prismaapi.model.dto.simulacao;

import java.math.BigDecimal;
import java.util.UUID;

public record FiltroSimulacaoCompraDTO(

        BigDecimal valorAVista,

        BigDecimal valorParcelado,

        Short parcelas,

        UUID idCartao,

        BigDecimal saldoMinimo

) {}