package br.com.prismaapi.controller.lancamento;

import br.com.prismaapi.exceptions.dto.ErrorResponseDTO;
import br.com.prismaapi.model.dto.lancamento.FiltroLancamentoRequestDTO;
import br.com.prismaapi.model.dto.lancamento.LancamentoRequestDTO;
import br.com.prismaapi.model.dto.lancamento.LancamentoResponseDTO;
import br.com.prismaapi.model.dto.lancamento.PaginaLancamentosResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "Lançamento", description = "Endpoints relacionados a receitas, despesas e transferências")
public interface LancamentoDocs {

    @GetMapping
    @Operation(
            summary = "Lista os lançamentos, uma página por vez",
            description = """
                    Retorna uma página de lançamentos, do mais recente para o mais antigo por padrão. \
                    Receitas, despesas e transferências usam esta mesma rota, mudando apenas o tipo.

                    Todos os filtros são opcionais e se combinam com E lógico. A busca casa com a \
                    descrição, a observação, o nome da categoria e o nome da conta de origem ou de \
                    destino, sem diferenciar maiúscula nem acento.

                    A resposta traz, além dos itens da página, a quantidade total e o resultado \
                    (receitas menos despesas) de todos os lançamentos que passam no filtro.""")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Lançamentos retornados com sucesso!"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Filtros, página ou ordenação inválidos!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno do servidor!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    ResponseEntity<PaginaLancamentosResponseDTO> listarLancamentos(@ParameterObject FiltroLancamentoRequestDTO filtroLancamentoRequestDTO);

    @GetMapping("/{id}")
    @Operation(
            summary = "Busca um lançamento",
            description = "Retorna um lançamento pelo id, no mesmo formato dos itens da listagem.")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Lançamento retornado com sucesso!"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Id inválido!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Lançamento não encontrado!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno do servidor!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    ResponseEntity<LancamentoResponseDTO> buscarLancamento(
            @Parameter(description = "Id do lançamento")
            @PathVariable UUID id);

    @PostMapping
    @Operation(
            summary = "Cadastra um lançamento",
            description = """
                    Recebe os ids de origem, destino e categoria e devolve o lançamento com os nomes \
                    já resolvidos pelo servidor. A origem pode ser uma conta ou um cartão.

                    Transferência não tem categoria: o idCategoria é ignorado, a origem precisa ser \
                    uma conta e a conta de destino é obrigatória e diferente da origem.""")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Lançamento cadastrado com sucesso!"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Corpo da requisição inválido!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "422",
                    description = "Origem, destino ou categoria recusados pela regra de negócio!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno do servidor!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    ResponseEntity<LancamentoResponseDTO> salvarLancamento(@RequestBody LancamentoRequestDTO lancamentoRequestDTO);

    @PutMapping("/{id}")
    @Operation(
            summary = "Atualiza um lançamento",
            description = """
                    Substitui o lançamento inteiro pelo corpo enviado, com as mesmas regras do cadastro.

                    Origem, destino e categoria são refeitos a partir dos ids: o que não vier no corpo \
                    é limpo, e não preservado. Trocar uma despesa por transferência remove a categoria.

                    O lançamento gerado pelo pagamento de uma parcela, que vem com o campo parcela, não \
                    pode ser alterado nem excluído por aqui: o pagamento é desfeito na compra parcelada. \
                    O mesmo vale para a transferência gerada por aporte ou resgate de investimento, que \
                    vem com o campo investimento: ela só sai junto com o investimento.""")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Lançamento atualizado com sucesso!"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Corpo da requisição ou id inválido!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Lançamento não encontrado!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "409",
                    description = "Lançamento gerado pelo pagamento de uma parcela ou por um investimento!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "422",
                    description = "Origem, destino ou categoria recusados pela regra de negócio!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno do servidor!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    ResponseEntity<LancamentoResponseDTO> atualizarLancamento(
            @Parameter(description = "Id do lançamento")
            @PathVariable UUID id,

            @RequestBody LancamentoRequestDTO lancamentoRequestDTO);

    @DeleteMapping("/{id}")
    @Operation(
            summary = "Exclui um lançamento",
            description = """
                    Remove o lançamento de forma definitiva e responde sem corpo. O lançamento gerado \
                    pelo pagamento de uma parcela ou por aporte e resgate de investimento responde 409.""")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "204",
                    description = "Lançamento excluído com sucesso!"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Id inválido!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Lançamento não encontrado!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "409",
                    description = "Lançamento gerado pelo pagamento de uma parcela ou por um investimento!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno do servidor!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    ResponseEntity<Void> deletarLancamento(
            @Parameter(description = "Id do lançamento")
            @PathVariable UUID id);
}