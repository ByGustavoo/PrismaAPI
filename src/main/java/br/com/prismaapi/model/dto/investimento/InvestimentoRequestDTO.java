package br.com.prismaapi.model.dto.investimento;

import br.com.prismaapi.enums.ClasseAtivo;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Schema(description = "Representa o modelo de requisição para salvar um Investimento.")
public record InvestimentoRequestDTO(

        String nome,

        ClasseAtivo classeAtivo,

        String instituicao,

        BigDecimal aportado,

        BigDecimal valorAtual,

        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate dataInicio,

        Boolean reservaEmergencia,

        UUID idConta,

        String observacoes

) {}