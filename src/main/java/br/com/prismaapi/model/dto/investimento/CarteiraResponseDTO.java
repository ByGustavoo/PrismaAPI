package br.com.prismaapi.model.dto.investimento;

import br.com.prismaapi.model.dto.dashboard.variacao.VariacaoResponseDTO;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

@Schema(description = "Representa a carteira de investimentos consolidada.")
public record CarteiraResponseDTO(

        BigDecimal aportado,

        BigDecimal valorAtual,

        BigDecimal rendimento,

        BigDecimal rentabilidade,

        VariacaoResponseDTO variacaoValorAtual,

        ReservaEmergenciaResponseDTO reserva,

        List<AlocacaoResponseDTO> alocacao,

        List<PontoEvolucaoResponseDTO> historico,

        List<PosicaoResponseDTO> posicoes

) {}