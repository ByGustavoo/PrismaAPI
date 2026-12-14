package br.com.prismaapi.exceptions.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.net.URI;
import java.time.LocalDateTime;

@Schema(description = "Estrutura genérica para respostas de erro da API")
public record ErrorResponseDTO(

        @Schema(description = "Código HTTP")
        int status,

        @Schema(description = "Título resumido")
        String title,

        @Schema(description = "Endpoint da requisição")
        String instance,

        @Schema(description = "URI identificadora do tipo de erro")
        URI type,

        @Schema(description = "Mensagem detalhada")
        String detail,

        @Schema(description = "Data e hora do erro")
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd/MM/yyyy - HH:mm:ss")
        LocalDateTime timestamp

) {

    public ErrorResponseDTO(int pStatus, String pTitle, String pInstance, String pType, String pDetail) {
        this(pStatus, pTitle, pInstance, URI.create(pType), pDetail, LocalDateTime.now());
    }
}