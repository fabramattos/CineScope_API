package br.com.cinescope.api.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Título de destaque encontrado no catálogo do streaming para as categorias informadas")
public record TituloDestaqueResponse(
        @Schema(description = "Nome do filme ou série", example = "Hereditário")
        String titulo,

        @Schema(description = "Tipo da mídia (FILME ou SERIE)", example = "FILME")
        String tipo,

        @Schema(description = "Nota média dos usuários no TMDB (0 a 10)", example = "7.3")
        Double notaMedia,

        @Schema(description = "Quantidade de avaliações computadas", example = "7840")
        Integer totalVotos,

        @Schema(description = "Índice de popularidade", example = "68.42")
        Double popularidade,

        @Schema(description = "Data de lançamento (YYYY-MM-DD)", example = "2018-06-07")
        String dataLancamento,

        @Schema(description = "URL completa do pôster em resolução w500", example = "https://image.tmdb.org/t/p/w500/example.jpg")
        String posterUrl
) {
}
