package br.com.cinescope.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.time.OffsetDateTime;

@Builder
@Schema(description = "Resposta padrão de erro retornada pela API CineScope")
public record ApiErrorMessageResponse(
        @Schema(description = "Código HTTP do erro retornado", example = "400")
        int status,

        @Schema(description = "Mensagem descritiva explicando a falha na requisição", example = "Invalid value 'XOR' for parameter 'operador'. Accepted values: [OR, AND]")
        String errorMessage,

        @Schema(description = "Data e hora da ocorrência do erro")
        OffsetDateTime timestamp
) {
}
