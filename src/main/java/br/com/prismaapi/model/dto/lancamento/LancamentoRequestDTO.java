package br.com.prismaapi.model.dto.lancamento;

import br.com.prismaapi.enums.FormaLancamento;
import br.com.prismaapi.enums.Frequencia;
import br.com.prismaapi.enums.SituacaoLancamento;
import br.com.prismaapi.enums.TipoLancamento;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Schema(description = "Representa o modelo de requisição para salvar um Lançamento.")
public record LancamentoRequestDTO(

        String descricao,

        BigDecimal valor,

        TipoLancamento tipo,

        SituacaoLancamento situacao,

        FormaLancamento forma,

        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate data,

        UUID idCategoria,

        UUID idOrigem,

        UUID idContaDestino,

        Frequencia repeticao,

        String observacoes

) {}