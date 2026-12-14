package br.com.prismaapi.model.dto.recorrente;

import br.com.prismaapi.enums.Frequencia;
import br.com.prismaapi.enums.SituacaoRecorrente;
import br.com.prismaapi.enums.TipoRecorrente;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Schema(description = "Representa o modelo de requisição para salvar uma Recorrente.")
public record RecorrenteRequestDTO(

        TipoRecorrente tipo,

        String descricao,

        BigDecimal valor,

        UUID idCategoria,

        Frequencia frequencia,

        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate proximoVencimento,

        UUID idOrigem,

        SituacaoRecorrente situacao,

        Boolean lancarAutomaticamente,

        String observacoes

) {}