package br.com.prismaapi.controller.limitegasto;

import br.com.prismaapi.exceptions.dto.ErrorResponseDTO;
import br.com.prismaapi.model.dto.limitegasto.LimiteGastoRequestDTO;
import br.com.prismaapi.model.dto.limitegasto.LimiteGastoResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

@Tag(name = "Limite de gastos", description = "Endpoints relacionados ao limite de gastos do mês, usado pelo livre para gastar")
public interface LimiteGastoDocs {

    @GetMapping
    @Operation(
            summary = "Busca o limite de gastos",
            description = """
                    Retorna as duas regras do limite, ligadas ou não, e os valores do mês em que elas se \
                    aplicam. A primeira limita o gasto a uma parte da renda do mês; a segunda, a menos que a \
                    média dos últimos três meses. Com as duas ligadas vale a menor, e com as duas desligadas \
                    o livre para gastar conta o saldo inteiro.""")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Limite de gastos retornado com sucesso!"),
            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno do servidor!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    ResponseEntity<LimiteGastoResponseDTO> buscarLimiteGasto();

    @PutMapping
    @Operation(
            summary = "Atualiza o limite de gastos",
            description = """
                    Grava as duas regras e devolve os valores do mês. O limite vale só para o livre para \
                    gastar do dashboard: nenhum lançamento é recusado por causa dele.""")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Limite de gastos atualizado com sucesso!"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Requisição inválida!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "409",
                    description = "Conflito de dados!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno do servidor!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    ResponseEntity<LimiteGastoResponseDTO> atualizarLimiteGasto(@RequestBody LimiteGastoRequestDTO limiteGastoRequestDTO);
}