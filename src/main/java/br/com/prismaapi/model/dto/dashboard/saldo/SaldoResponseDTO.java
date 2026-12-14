package br.com.prismaapi.model.dto.dashboard.saldo;

import java.math.BigDecimal;

public record SaldoResponseDTO(

        String rotulo,

        BigDecimal saldo

) {}