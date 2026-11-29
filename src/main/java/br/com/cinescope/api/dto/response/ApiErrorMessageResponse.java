package br.com.cinescope.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.time.OffsetDateTime;

@Builder
@Schema(description = "Resposta padrão de erro retornada pela API CineScope")
public record ApiErrorMessageResponse(
        @Schema(description = "Código padronizado do erro de negócio ou infraestrutura", example = "CS_001")
        String errorCode,

        @Schema(description = "Mensagem descritiva explicando a falha na requisição", example = "Invalid or empty 'categories' parameter!")
        String errorMessage,

        @Schema(description = "Data e hora da ocorrência do erro")
        OffsetDateTime timestamp
) {
}
