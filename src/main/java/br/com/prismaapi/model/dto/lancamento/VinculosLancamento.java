package br.com.prismaapi.model.dto.lancamento;

import br.com.prismaapi.model.entity.cartao.Cartao;
import br.com.prismaapi.model.entity.categoria.Categoria;
import br.com.prismaapi.model.entity.conta.Conta;

public record VinculosLancamento(

        Conta conta,

        Cartao cartao,

        Categoria categoria,

        Conta contaDestino

) {

    public static VinculosLancamento de(OrigemLancamento origem, Categoria categoria, Conta contaDestino) {
        return new VinculosLancamento(origem.conta(), origem.cartao(), categoria, contaDestino);
    }
}