package br.com.cinescope.api.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.util.List;

@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Resposta consolidada comparando streamings de vídeo para as categorias solicitadas")
public record ResultsResponse(
        @Schema(description = "Lista das categorias consultadas", example = "[\"Terror\", \"Documentário\"]")
        List<String> categorias,

        @Schema(description = "Região consultada", example = "BR")
        String regiao,

        @Schema(description = "Tipo de mídia consultado", example = "TODOS")
        String tipoMidia,

        @Schema(description = "Streaming melhor ranqueado para o filtro informado", example = "Netflix")
        String melhorStreaming,

        @ArraySchema(schema = @Schema(implementation = ItemResponse.class))
        List<ItemResponse> resultados
) {
}
