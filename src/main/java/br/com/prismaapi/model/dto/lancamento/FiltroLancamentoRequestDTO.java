package br.com.prismaapi.model.dto.lancamento;

import br.com.prismaapi.enums.DirecaoOrdenacao;
import br.com.prismaapi.enums.OrdenacaoLancamento;
import br.com.prismaapi.enums.SituacaoLancamento;
import br.com.prismaapi.enums.TipoLancamento;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.UUID;

@Schema(description = "Representa os filtros, a página e a ordenação da listagem de lançamentos.")
public record FiltroLancamentoRequestDTO(

        @Parameter(description = "Tipo do lançamento", example = "DESPESA")
        TipoLancamento tipo,

        @Parameter(description = "Texto buscado na descrição, na observação, na categoria, na origem ou no destino", example = "saude")
        String busca,

        @Parameter(description = "Início do período, inclusivo", example = "2026-09-01")
        @DateTimeFormat(pattern = "yyyy-MM-dd")
        LocalDate dataInicial,

        @Parameter(description = "Fim do período, inclusivo", example = "2026-09-30")
        @DateTimeFormat(pattern = "yyyy-MM-dd")
        LocalDate dataFinal,

        @Parameter(description = "Id da categoria")
        UUID idCategoria,

        @Parameter(description = "Id da conta ou do cartão de origem; em transferências, casa também com a conta de destino")
        UUID idOrigem,

        @Parameter(description = "Situação do lançamento", example = "PAGO")
        SituacaoLancamento situacao,

        @Parameter(description = "Número da página, começando em zero", example = "0", schema = @Schema(implementation = Integer.class, defaultValue = "0"))
        Integer pagina,

        @Parameter(description = "Quantidade de lançamentos por página, de 1 a 100", example = "25", schema = @Schema(implementation = Integer.class, defaultValue = "25"))
        Integer tamanho,

        @Parameter(description = "Campo da ordenação; empates seguem do mais recente para o mais antigo", example = "DATA", schema = @Schema(implementation = OrdenacaoLancamento.class, defaultValue = "DATA"))
        OrdenacaoLancamento ordenacao,

        @Parameter(description = "Direção da ordenação", example = "DESC", schema = @Schema(implementation = DirecaoOrdenacao.class, defaultValue = "DESC"))
        DirecaoOrdenacao direcao

) {

    public FiltroLancamentoRequestDTO {
        pagina = pagina == null ? 0 : pagina;
        tamanho = tamanho == null ? 25 : tamanho;
        ordenacao = ordenacao == null ? OrdenacaoLancamento.DATA : ordenacao;
        direcao = direcao == null ? DirecaoOrdenacao.DESC : direcao;
    }
}