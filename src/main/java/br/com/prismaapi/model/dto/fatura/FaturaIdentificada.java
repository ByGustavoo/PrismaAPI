package br.com.prismaapi.model.dto.fatura;

import br.com.prismaapi.model.entity.cartao.Cartao;

import java.time.YearMonth;

public record FaturaIdentificada(

        String id,

        Cartao cartao,

        YearMonth mes

) {}