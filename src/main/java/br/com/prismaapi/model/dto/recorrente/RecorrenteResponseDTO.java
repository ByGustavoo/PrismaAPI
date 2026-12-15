package br.com.prismaapi.model.dto.recorrente;

import br.com.prismaapi.enums.Frequencia;
import br.com.prismaapi.enums.SituacaoRecorrente;
import br.com.prismaapi.enums.TipoRecorrente;
import br.com.prismaapi.model.dto.categoria.CategoriaResponseDTO;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Schema(description = "Representa o modelo de dados de uma Recorrente.")
public record RecorrenteResponseDTO(

        UUID id,

        TipoRecorrente tipo,

        String descricao,

        BigDecimal valor,

        CategoriaResponseDTO categoria,

        Frequencia frequencia,

        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate proximoVencimento,

        UUID idOrigem,

        String nomeOrigem,

        SituacaoRecorrente situacao,

        Boolean lancarAutomaticamente,

        @JsonInclude(JsonInclude.Include.NON_NULL)
        String observacoes,

        @Schema(description = "Despesa da categoria Assinaturas: só nela o aumento de valor é acompanhado.")
        Boolean assinatura,

        @Schema(description = "Valor por mês, com a frequência convertida, vezes 12.")
        BigDecimal custoAnual,

        @Schema(description = "Omitido quando não há cobrança nos últimos 12 meses.")
        @JsonInclude(JsonInclude.Include.NON_NULL)
        HistoricoRecorrenteResponseDTO historico

) {}