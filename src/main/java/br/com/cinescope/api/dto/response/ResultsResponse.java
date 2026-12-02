package br.com.cinescope.api.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnore;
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
        List<String> categories,

        @Schema(description = "Operador lógico aplicado entre as categorias (OR ou AND)", example = "OR")
        String operator,

        @Schema(description = "Região consultada", example = "BR")
        String region,

        @Schema(description = "Tipo de mídia consultado", example = "ALL")
        String mediaType,

        @Schema(description = "Critério de ordenação aplicado aos destaques", example = "POPULARIDADE")
        String sortBy,

        @Schema(description = "Ano inicial de lançamento aplicado no filtro", example = "1980", nullable = true)
        Integer yearFrom,

        @Schema(description = "Ano final de lançamento aplicado no filtro", example = "1989", nullable = true)
        Integer yearTo,

        @Schema(description = "Streaming melhor ranqueado para o filtro informado", example = "Netflix")
        String bestStreaming,

        @ArraySchema(schema = @Schema(implementation = ItemResponse.class))
        List<ItemResponse> results
) {
    @JsonIgnore
    public boolean hasErrors() {
        return results == null || results.stream().anyMatch(item -> item.error() != null);
    }
}
