package br.com.prismaapi.controller.compraparcelada;

import br.com.prismaapi.exceptions.dto.ErrorResponseDTO;
import br.com.prismaapi.model.dto.compraparcelada.CompraParceladaRequestDTO;
import br.com.prismaapi.model.dto.compraparcelada.CompraParceladaResponseDTO;
import br.com.prismaapi.model.dto.compraparcelada.PagamentoParcelaResponseDTO;
import br.com.prismaapi.model.dto.compraparcelada.PlanoCompraParceladaResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "Compra Parcelada", description = "Endpoints relacionados às compras parceladas no cartão de crédito")
public interface CompraParceladaDocs {

    @GetMapping
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Compras parceladas retornadas com sucesso!"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Filtro inválido!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno do servidor!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @Operation(
            summary = "Lista as compras parceladas",
            description = """
                    Retorna cada compra com o cronograma de parcelas e os totais já calculados: as compras \
                    em andamento primeiro, da mais recente para a mais antiga, e as quitadas ao fim.

                    Cada parcela cai na fatura do seu mês e vence junto com ela. As primeiras levam o \
                    valor arredondado para baixo e a última absorve a sobra, para a soma fechar com o \
                    valor total. A parcela vencida ou com pagamento registrado é PAGA, a primeira ainda \
                    em aberto é a ATUAL e as demais são FUTURA; parcelaAtual vem nula quando a compra já \
                    foi quitada. pagamentoAntecipado marca a parcela paga antes do vencimento, a única \
                    cujo pagamento pode ser desfeito.""")
    ResponseEntity<List<PlanoCompraParceladaResponseDTO>> listarComprasParceladas(
            @Parameter(description = "Id do cartão; sem ele, retorna as compras de todos os cartões")
            @RequestParam(required = false) UUID idCartao);

    @PostMapping
    @Operation(
            summary = "Cadastra uma compra parcelada",
            description = """
                    Cadastra a compra e devolve o registro salvo, sem o cronograma calculado. As parcelas \
                    não viram lançamentos: elas entram nas faturas, no limite comprometido do cartão e \
                    no cronograma pelo cálculo, a partir do primeiro mês informado. Uma compra à vista \
                    é uma compra de uma parcela: o cronograma tem uma linha e a compra entra inteira na \
                    fatura do primeiro mês.

                    Só cartões de crédito aceitam compras parceladas. A categoria é opcional, mas, se \
                    vier, precisa existir. Descrição e observações são gravadas sem os espaços das pontas.""")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Compra parcelada cadastrada com sucesso!"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Corpo da requisição inválido!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "422",
                    description = "Cartão ou categoria recusados pela regra de negócio!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno do servidor!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    ResponseEntity<CompraParceladaResponseDTO> salvarCompraParcelada(@RequestBody CompraParceladaRequestDTO compraParceladaRequestDTO);

    @PostMapping("/{id}/parcelas/{numero}/pagamento")
    @Operation(
            summary = "Registra o pagamento antecipado de uma parcela",
            description = """
                    Marca como paga, com a data de hoje, uma parcela que ainda não venceu, e devolve o \
                    pagamento registrado. Não há corpo na requisição.

                    O pagamento gera uma despesa PAGA na conta de pagamento do cartão, com o valor da \
                    parcela, a categoria da compra e a descrição seguida do número da parcela, e debita \
                    o saldo dessa conta. Sem conta de pagamento definida no cartão, o pagamento é recusado.

                    A parcela paga continua na fatura do seu mês, mas sai do que falta pagar nela, do \
                    limite comprometido do cartão, dos avisos e da previsão. A parcela vencida já conta \
                    como paga e é recusada, assim como a que já tem pagamento registrado.""")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Pagamento da parcela registrado com sucesso!"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Id ou número da parcela inválido!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Compra parcelada ou parcela não encontrada!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "409",
                    description = "Parcela já paga, ou cartão sem conta de pagamento!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno do servidor!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    ResponseEntity<PagamentoParcelaResponseDTO> salvarPagamentoParcela(
            @Parameter(description = "Id da compra parcelada")
            @PathVariable UUID id,

            @Parameter(description = "Número da parcela, a partir de 1")
            @PathVariable Integer numero);

    @PutMapping("/{id}")
    @Operation(
            summary = "Atualiza uma compra parcelada",
            description = """
                    Substitui a compra inteira pelo corpo enviado, com as mesmas regras do cadastro, e \
                    devolve o registro salvo sem o cronograma calculado.

                    Categoria e observações que não vierem no corpo são limpas, e não preservadas. Como \
                    as parcelas saem do cálculo, mudar o valor, a quantidade ou o primeiro mês refaz as \
                    faturas e o cronograma na próxima leitura.""")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Compra parcelada atualizada com sucesso!"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Corpo da requisição ou id inválido!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Compra parcelada não encontrada!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "422",
                    description = "Cartão ou categoria recusados pela regra de negócio!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno do servidor!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    ResponseEntity<CompraParceladaResponseDTO> atualizarCompraParcelada(
            @Parameter(description = "Id da compra parcelada")
            @PathVariable UUID id,

            @RequestBody CompraParceladaRequestDTO compraParceladaRequestDTO);

    @DeleteMapping("/{id}")
    @Operation(
            summary = "Exclui uma compra parcelada",
            description = """
                    Remove a compra de forma definitiva e responde sem corpo.

                    Como as parcelas não são lançamentos, excluir a compra tira todas elas das faturas, \
                    do limite comprometido do cartão e do cronograma, inclusive as que já venceram.""")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "204",
                    description = "Compra parcelada excluída com sucesso!"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Id inválido!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Compra parcelada não encontrada!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno do servidor!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    ResponseEntity<Void> deletarCompraParcelada(
            @Parameter(description = "Id da compra parcelada")
            @PathVariable UUID id);

    @DeleteMapping("/{id}/parcelas/{numero}/pagamento")
    @Operation(
            summary = "Desfaz o pagamento antecipado de uma parcela",
            description = """
                    Remove o pagamento registrado e a despesa que ele gerou, devolve o valor ao saldo da \
                    conta e responde sem corpo. A parcela volta a contar no que falta pagar da fatura, no \
                    limite comprometido do cartão e na previsão.

                    A parcela que já venceu continua PAGA depois disso, porque passa a valer a data de \
                    vencimento.""")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "204",
                    description = "Pagamento da parcela desfeito com sucesso!"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Id ou número da parcela inválido!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Pagamento de parcela não encontrado!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno do servidor!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    ResponseEntity<Void> deletarPagamentoParcela(
            @Parameter(description = "Id da compra parcelada")
            @PathVariable UUID id,

            @Parameter(description = "Número da parcela, a partir de 1")
            @PathVariable Integer numero);
}