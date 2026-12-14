package br.com.prismaapi.model.dto.agenda;

import br.com.prismaapi.model.entity.cartao.Cartao;
import br.com.prismaapi.model.entity.lancamento.Lancamento;

import java.time.LocalDate;
import java.time.YearMonth;

public record PagamentoNaFatura(

        Cartao cartao,

        YearMonth mes,

        LocalDate data,

        Lancamento lancamento

) {}