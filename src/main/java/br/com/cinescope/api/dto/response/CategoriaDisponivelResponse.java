package br.com.cinescope.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

@Builder
@Schema(description = "Categoria de vídeo suportada pelo CineScope")
public record CategoriaDisponivelResponse(
        @Schema(description = "Código da categoria aceito no parâmetro de busca", example = "TERROR")
        String codigo,

        @Schema(description = "Nome legível da categoria", example = "Terror")
        String nome,

        @Schema(description = "Suporte para filtro em filmes", example = "true")
        boolean suportaFilmes,

        @Schema(description = "Suporte para filtro em séries", example = "false")
        boolean suportaSeries
) {
}
