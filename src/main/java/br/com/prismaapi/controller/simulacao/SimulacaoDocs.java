package br.com.prismaapi.controller.simulacao;

import br.com.prismaapi.exceptions.dto.ErrorResponseDTO;
import br.com.prismaapi.model.dto.simulacao.SimulacaoRequestDTO;
import br.com.prismaapi.model.dto.simulacao.SimulacaoResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;

@Tag(name = "Simulação", description = "Endpoints que simulam uma decisão sobre o saldo previsto, sem gravar nada")
public interface SimulacaoDocs {

    @GetMapping("/compra")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Simulação retornada com sucesso!"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Valores, parcelas ou cartão inválidos!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "422",
                    description = "Cartão recusado pela regra de negócio!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno do servidor!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @Operation(
            summary = "Simula uma compra à vista e parcelada",
            description = """
                    Aplica a compra sobre o saldo previsto e devolve o saldo no fim de cada mês sem ela, \
                    à vista e parcelada. À vista o valor sai hoje; no cartão, cada parcela sai no \
                    vencimento da fatura em que cai. A janela vai até a última parcela, com pelo menos \
                    seis meses. Nada é gravado.

                    Sem valorAVista, a resposta é a de uma compra de valor zero: serve para saber, antes \
                    de ter um preço, o valorMaximo em cada forma de pagamento.

                    O veredito é NAO_CABE quando algum mês fecha negativo ou a compra passa do limite do \
                    cartão, APERTADO quando algum mês fecha abaixo de saldoMinimo e CABE nos demais \
                    casos. menorSaldoSemCompra diz se o saldo já ficaria negativo sem a compra.

                    valorMaximo é a maior compra que ainda teria o veredito CABE nessa forma de \
                    pagamento. cabeAPartirDe é o primeiro dos seis meses seguintes em que a mesma compra \
                    caberia; não vem quando ela já cabe, quando nenhum deles serve ou quando o que falta \
                    é limite. recomendacao é a forma de melhor veredito e, se as duas cabem, a mais \
                    barata; não vem quando empatam ou quando nenhuma cabe.""")
    ResponseEntity<SimulacaoResponseDTO> buscarSimulacaoCompra(@ParameterObject SimulacaoRequestDTO simulacaoRequestDTO);
}