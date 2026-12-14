package br.com.prismaapi.model.dto.compraparcelada;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

@Schema(description = "Representa o modelo de requisição para salvar uma Compra Parcelada.")
public record CompraParceladaRequestDTO(

        String descricao,

        BigDecimal valorTotal,

        Short parcelas,

        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate dataCompra,

        @JsonFormat(pattern = "yyyy-MM")
        YearMonth primeiroMes,

        UUID idCartao,

        UUID idCategoria,

        String observacoes

) {}