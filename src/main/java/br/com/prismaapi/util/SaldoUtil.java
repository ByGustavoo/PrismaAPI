package br.com.prismaapi.util;

import br.com.prismaapi.model.entity.cartao.Cartao;
import br.com.prismaapi.model.entity.conta.Conta;

import java.math.BigDecimal;

public final class SaldoUtil {

    private SaldoUtil() {
    }

    public static void movimentar(Conta conta, BigDecimal valor) {
        if (conta == null) return;

        conta.setSaldo(conta.getSaldo().add(valor));
    }

    public static void movimentarVale(Cartao cartao, BigDecimal valor) {
        if (cartao == null || cartao.getSaldo() == null) return;

        cartao.setSaldo(cartao.getSaldo().add(valor));
    }
}