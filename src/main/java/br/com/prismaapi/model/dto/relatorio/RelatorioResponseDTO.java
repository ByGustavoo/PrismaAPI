package br.com.prismaapi.model.dto.relatorio;

import br.com.prismaapi.model.dto.dashboard.fluxo.FluxoResponseDTO;
import br.com.prismaapi.model.dto.dashboard.gasto.categoria.GastoCategoriaResponseDTO;
import br.com.prismaapi.model.dto.dashboard.saldo.SaldoResponseDTO;
import br.com.prismaapi.model.dto.dashboard.variacao.VariacaoResponseDTO;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Schema(description = "Representa o relatório consolidado de um período.")
public record RelatorioResponseDTO(

        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate dataInicial,

        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate dataFinal,

        BigDecimal receitas,

        BigDecimal despesas,

        BigDecimal resultado,

        VariacaoResponseDTO variacaoReceitas,

        VariacaoResponseDTO variacaoDespesas,

        Integer quantidadeLancamentos,

        List<GastoCategoriaResponseDTO> despesasPorCategoria,

        List<GastoCategoriaResponseDTO> receitasPorCategoria,

        List<FluxoResponseDTO> fluxoCaixa,

        List<GastoOrigemResponseDTO> despesasPorOrigem,

        List<SaldoResponseDTO> historicoSaldo,

        List<PatrimonioResponseDTO> patrimonio

) {}