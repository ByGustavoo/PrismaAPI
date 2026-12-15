package br.com.prismaapi.controller.agenda;

import br.com.prismaapi.exceptions.dto.ErrorResponseDTO;
import br.com.prismaapi.model.dto.agenda.AgendaResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.YearMonth;

@Tag(name = "Agenda", description = "Endpoints relacionados ao saldo e aos movimentos de cada dia do mês")
public interface AgendaDocs {

    @GetMapping
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Agenda retornada com sucesso!"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Mês inválido!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class))),
            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno do servidor!",
                    content = @Content(schema = @Schema(implementation = ErrorResponseDTO.class)))
    })
    @Operation(
            summary = "Saldo e movimentos de cada dia do mês",
            description = """
                    Retorna todos os dias do mês, cada um com o saldo no começo, os movimentos e o saldo no \
                    fim, além do dia de menor saldo. O saldo é o das contas que entram no total.

                    Até hoje valem os lançamentos pagos e os pagamentos de fatura. De hoje em diante entram \
                    os lançamentos em aberto, as recorrentes ainda sem lançamento e as faturas no vencimento, \
                    com as recorrentes do cartão já somadas nelas: compra no crédito e parcela não aparecem à \
                    parte. O que está atrasado pesa hoje, com a data em que venceu em dataOriginal.

                    O gasto sem data certa fica fora dos saldos e vem em gastoVariavelMedio. No mês corrente, \
                    o menor saldo olha só de hoje em diante.""")
    ResponseEntity<AgendaResponseDTO> buscarAgenda(
            @Parameter(description = "Mês consultado; sem ele, o mês corrente", example = "2026-12")
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth mes);
}