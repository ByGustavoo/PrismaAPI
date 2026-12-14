package br.com.prismaapi.model.dto.dashboard;

import br.com.prismaapi.model.dto.dashboard.fatura.FaturaResponseDTO;
import br.com.prismaapi.model.dto.dashboard.fluxo.FluxoResponseDTO;
import br.com.prismaapi.model.dto.dashboard.gasto.categoria.GastoCategoriaResponseDTO;
import br.com.prismaapi.model.dto.dashboard.gasto.diario.GastoDiarioResponseDTO;
import br.com.prismaapi.model.dto.lancamento.LancamentoResponseDTO;
import br.com.prismaapi.model.dto.dashboard.saldo.SaldoResponseDTO;
import br.com.prismaapi.model.dto.dashboard.variacao.VariacaoResponseDTO;

import java.math.BigDecimal;
import java.util.List;

public record DashboardResponseDTO(

        String dataInicial,

        String dataFinal,

        BigDecimal saldoAtual,

        VariacaoResponseDTO variacaoSaldo,

        BigDecimal receitasMes,

        VariacaoResponseDTO variacaoReceitas,

        BigDecimal despesasMes,

        VariacaoResponseDTO variacaoDespesas,

        BigDecimal totalInvestido,

        VariacaoResponseDTO variacaoInvestimentos,

        BigDecimal patrimonio,

        VariacaoResponseDTO variacaoPatrimonio,

        FaturaResponseDTO faturaAtual,

        List<SaldoResponseDTO> historicoSaldo,

        List<FluxoResponseDTO> fluxoCaixa,

        List<GastoDiarioResponseDTO> gastoDiario,

        List<GastoCategoriaResponseDTO> gastoPorCategoria,

        List<LancamentoResponseDTO> lancamentosRecentes

) {}