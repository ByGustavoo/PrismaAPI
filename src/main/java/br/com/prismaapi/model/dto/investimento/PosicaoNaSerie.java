package br.com.prismaapi.model.dto.investimento;

import java.math.BigDecimal;

public record PosicaoNaSerie(

        BigDecimal saldo,

        BigDecimal aportado,

        BigDecimal quantidade

) {

    public static PosicaoNaSerie inicial() {
        return new PosicaoNaSerie(BigDecimal.ZERO, BigDecimal.ZERO, null);
    }
}