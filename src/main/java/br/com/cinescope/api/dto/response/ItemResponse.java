package br.com.cinescope.api.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.math.BigDecimal;
import java.util.List;

@Builder
@JsonInclude(JsonInclude.Include.NON_EMPTY)
@Schema(description = "Resultado consolidado para uma plataforma de streaming específica")
public record ItemResponse(
        @Schema(description = "Nome da plataforma de streaming", example = "Netflix")
        String streaming,

        @Schema(description = "Modelo de acesso considerado na consulta (ex.: flatrate, free/ads)", example = "flatrate")
        String monetizationModel,

        @Schema(description = "Categorias consultadas", example = "[\"Terror\", \"Suspense\"]")
        List<String> queriedCategories,

        @Schema(description = "Quantidade total de títulos encontrados para o filtro informado", example = "384")
        Integer totalTitles,

        @Schema(description = "Média das notas dos principais títulos populares na categoria", example = "7.14")
        Double averageTopTitlesRating,

        @Schema(description = "Preço mensal de referência do plano padrão no Brasil (BRL)", example = "51.90", nullable = true)
        BigDecimal referenceMonthlyPrice,

        @Schema(description = "Relação custo-benefício (preço mensal de referência dividido pela quantidade de títulos)", example = "0.4146", nullable = true)
        BigDecimal pricePerTitle,

        @Schema(description = "Título melhor avaliado encontrado no recorte da consulta", nullable = true)
        TitleHighlightResponse bestRatedHighlight,

        @ArraySchema(schema = @Schema(implementation = TitleHighlightResponse.class))
        List<TitleHighlightResponse> highlights,

        @Schema(description = "Mensagem de erro caso a consulta falhe especificamente para este streaming", nullable = true)
        String error
) {
}
