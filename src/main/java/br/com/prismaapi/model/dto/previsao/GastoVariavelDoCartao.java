package br.com.prismaapi.model.dto.previsao;

import br.com.prismaapi.model.entity.cartao.Cartao;

import java.math.BigDecimal;

public record GastoVariavelDoCartao(

        Cartao cartao,

        BigDecimal mensal

) {}