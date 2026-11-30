package br.com.prismaapi.model.dto.lancamento;

import br.com.prismaapi.model.entity.cartao.Cartao;
import br.com.prismaapi.model.entity.conta.Conta;

public record OrigemLancamento(

        Conta conta,

        Cartao cartao

) {}