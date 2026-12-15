package br.com.prismaapi.controller.recorrente;

import br.com.prismaapi.exceptions.dto.ErrorResponseDTO;
import br.com.prismaapi.model.dto.recorrente.RecorrenteRequestDTO;
import br.com.prismaapi.model.dto.recorrente.RecorrenteResponseDTO;
import br.com.prismaapi.model.dto.recorrente.ResumoRecorrentesResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "Recorrente", description = "Endpoints relacionados às receitas e despesas que se repetem")
public interface RecorrenteDocs {

    @GetMapping
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Recorrentes retornadas com sucesso!"),
            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno do servidor!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @Operation(
            summary = "Lista as receitas e despesas recorrentes",
            description = """
                    Retorna as despesas já consolidadas: a lista completa, o custo mensal e anual \
                    equivalentes e as que vencem nos próximos sete dias. A lista vem pelo próximo \
                    vencimento, com as pausadas ao fim; os vencimentos próximos seguem a mesma ordem.

                    O custo mensal normaliza cada frequência para o mês: a semanal é multiplicada por \
                    4,3452, a média real de semanas num mês, a quinzenal por 2,1726, e as demais são \
                    divididas pelo número de meses entre uma ocorrência e outra. Cada item traz o próprio \
                    custo anual, e o do resumo é a soma deles. Os dois contam só as despesas ativas.

                    Cada item traz as cobranças dos últimos 12 meses (os lançamentos ligados a ele e os sem \
                    recorrente com a mesma descrição e o mesmo tipo) com o \
                    primeiro, o menor, o maior e o valor médio. Nas assinaturas (despesas da categoria \
                    Assinaturas) vem também a última mudança de valor, sem contar a cobrança isolada que \
                    voltou ao normal na seguinte; `aumentos` e `aumentoAnual` somam as ativas que ficaram \
                    mais caras.""")
    ResponseEntity<ResumoRecorrentesResponseDTO> listarRecorrentes();

    @PostMapping
    @Operation(
            summary = "Cadastra uma receita ou despesa recorrente",
            description = """
                    Cadastra a despesa e devolve o registro salvo, com a origem e a categoria resolvidas \
                    pelo servidor. A origem pode ser uma conta ou um cartão.

                    A categoria é opcional, mas, se vier, precisa ser de despesa. Descrição e observações \
                    são gravadas sem os espaços das pontas.""")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Recorrente cadastrada com sucesso!"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Corpo da requisição inválido!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "422",
                    description = "Origem ou categoria recusadas pela regra de negócio!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno do servidor!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    ResponseEntity<RecorrenteResponseDTO> salvarRecorrente(@RequestBody RecorrenteRequestDTO recorrenteRequestDTO);

    @PutMapping("/{id}")
    @Operation(
            summary = "Atualiza uma receita ou despesa recorrente",
            description = """
                    Substitui a despesa inteira pelo corpo enviado, com as mesmas regras do cadastro.

                    Pausar e retomar é este mesmo PUT com a situação trocada: a despesa pausada continua \
                    no cadastro e sai do custo mensal e dos vencimentos próximos. Categoria e observações \
                    que não vierem no corpo são limpas, e não preservadas.""")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Recorrente atualizada com sucesso!"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Corpo da requisição ou id inválido!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Recorrente não encontrada!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "422",
                    description = "Origem ou categoria recusadas pela regra de negócio!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno do servidor!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    ResponseEntity<RecorrenteResponseDTO> atualizarRecorrente(
            @Parameter(description = "Id da recorrente")
            @PathVariable UUID id,

            @RequestBody RecorrenteRequestDTO recorrenteRequestDTO);

    @DeleteMapping("/{id}")
    @Operation(
            summary = "Exclui uma receita ou despesa recorrente",
            description = """
                    Remove a despesa de forma definitiva e responde sem corpo.

                    Os lançamentos já feitos continuam no histórico; o que se perde são as próximas \
                    ocorrências na previsão. Para só suspender a despesa, pause-a.""")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "204",
                    description = "Recorrente excluída com sucesso!"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Id inválido!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Recorrente não encontrada!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno do servidor!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    ResponseEntity<Void> deletarRecorrente(
            @Parameter(description = "Id da recorrente")
            @PathVariable UUID id);
}