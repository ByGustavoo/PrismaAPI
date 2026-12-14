package br.com.prismaapi.controller.previsao;

import br.com.prismaapi.exceptions.dto.ErrorResponseDTO;
import br.com.prismaapi.model.dto.previsao.PrevisaoResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Tag(name = "Previsão", description = "Endpoints relacionados à projeção do saldo nos próximos meses")
public interface PrevisaoDocs {

    @GetMapping
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Previsão retornada com sucesso!"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Horizonte inválido!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno do servidor!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @Operation(
            summary = "Projeta o saldo dos próximos meses",
            description = """
                    Parte do saldo total de hoje e projeta mês a mês, a partir do mês que vem, a receita, \
                    as despesas e o saldo no fim de cada mês, apontando o mês de menor saldo.

                    A receita é a média dos três meses fechados; no resto do mês corrente, são as receitas \
                    em aberto e as recorrentes que ainda vão cair. O gasto variável é a média de despesa \
                    dos três meses fechados menos as recorrentes médias do mesmo período, nunca negativo.

                    Tudo o que é do cartão de crédito sai do saldo no vencimento da fatura. Em comprasCartao \
                    estão as compras já feitas ou agendadas com a fatura em aberto e o gasto variável \
                    esperado em cada cartão; variavel traz só o das contas. A recorrente no cartão segue a \
                    mesma regra, e as demais entram no mês exato em que vencem. As parcelas entram no mês \
                    em que a fatura delas vence.""")
    ResponseEntity<PrevisaoResponseDTO> buscarPrevisao(
            @Parameter(description = "Quantidade de meses projetados, de 1 a 36; sem ele, 6", example = "6")
            @RequestParam(required = false) Integer meses);
}