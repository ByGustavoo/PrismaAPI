package br.com.prismaapi.model.dto.limitegasto;

import br.com.prismaapi.enums.RegraDoLimite;

import java.math.BigDecimal;

public record LimiteDoMes(

        RegraDoLimite regra,

        Integer percentual,

        BigDecimal valor

) {}