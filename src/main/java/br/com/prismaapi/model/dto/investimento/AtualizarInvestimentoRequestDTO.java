package br.com.prismaapi.model.dto.investimento;

import br.com.prismaapi.enums.ClasseAtivo;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Representa o modelo de requisição para atualizar o cadastro de um Investimento, sem os valores. A quantidade só vale para ações ainda sem ela.")
public record AtualizarInvestimentoRequestDTO(

        String nome,

        String codigo,

        ClasseAtivo classeAtivo,

        String instituicao,

        Boolean reservaEmergencia,

        BigDecimal quantidade,

        String observacoes

) {}