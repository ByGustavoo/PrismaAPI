package br.com.prismaapi.model.dto.limitegasto;

import java.math.BigDecimal;

public record GastosDoMes(

        BigDecimal renda,

        BigDecimal costume,

        BigDecimal feito,

        BigDecimal previsto

) {}