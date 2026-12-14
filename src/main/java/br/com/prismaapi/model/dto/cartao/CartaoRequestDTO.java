package br.com.prismaapi.model.dto.cartao;

import br.com.prismaapi.enums.Situacao;
import br.com.prismaapi.enums.TipoCartao;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Representa o modelo de requisição para salvar um Cartão.")
public record CartaoRequestDTO(

        String nome,

        String instituicao,

        TipoCartao tipo,

        Situacao situacao,

        String bandeira,

        String ultimosDigitos,

        BigDecimal limiteCredito,

        Short diaFechamento,

        Short diaVencimento,

        UUID idConta,

        BigDecimal saldo

) {

    public CartaoRequestDTO semCamposDeOutroTipo() {
        var credito = tipo == TipoCartao.CREDITO;
        var vale = tipo == TipoCartao.VALE_ALIMENTACAO || tipo == TipoCartao.VALE_REFEICAO;

        return new CartaoRequestDTO(
                nome,
                instituicao,
                tipo,
                situacao,
                bandeira,
                ultimosDigitos,
                credito ? limiteCredito : null,
                credito ? diaFechamento : null,
                credito ? diaVencimento : null,
                idConta,
                vale ? saldo : null);
    }
}