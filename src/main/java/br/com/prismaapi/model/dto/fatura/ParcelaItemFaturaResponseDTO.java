package br.com.prismaapi.model.dto.fatura;

import br.com.prismaapi.enums.SituacaoParcela;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Identifica qual parcela de uma compra parcelada o item da fatura representa.")
public record ParcelaItemFaturaResponseDTO(

        Integer numero,

        Integer total,

        UUID idCompra,

        SituacaoParcela situacao,

        Boolean pagamentoAntecipado

) {}