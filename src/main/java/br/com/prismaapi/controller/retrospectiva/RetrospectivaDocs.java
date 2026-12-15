package br.com.prismaapi.controller.retrospectiva;

import br.com.prismaapi.exceptions.dto.ErrorResponseDTO;
import br.com.prismaapi.model.dto.retrospectiva.RetrospectivaResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Tag(name = "Retrospectiva", description = "Endpoints relacionados à retrospectiva do ano")
public interface RetrospectivaDocs {

    @GetMapping("/{ano}")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Retrospectiva retornada com sucesso!"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Ano inválido ou ainda não começado!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno do servidor!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @Operation(
            summary = "Retrospectiva de um ano",
            description = """
                    Retorna o ano em blocos, um por cena da retrospectiva: quanto entrou, saiu e ficou, cada mês com \
                    o saldo e o patrimônio no fim dele, o melhor mês fechado, as categorias de despesa, o dia mais \
                    caro, as compras quitadas e as metas compradas, e o patrimônio do começo ao fim do ano.

                    No ano corrente, a conta vai de 1º de janeiro até hoje. Bloco sem dado é omitido, e o ano com \
                    menos de três meses de lançamentos vem sem nenhum bloco, só com mesesComLancamentos. A \
                    comparação com o ano anterior só vem quando ele tem lançamentos nos mesmos meses.""")
    ResponseEntity<RetrospectivaResponseDTO> buscarRetrospectiva(
            @Parameter(description = "Ano da retrospectiva", example = "2026")
            @PathVariable Integer ano);
}