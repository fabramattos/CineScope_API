package br.com.cinescope.api.dto.request;

import br.com.cinescope.api.entity.CategoryOperator;
import br.com.cinescope.api.entity.MediaType;
import br.com.cinescope.api.entity.SortOption;
import br.com.cinescope.api.entity.VideoCategory;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.BindParam;

import java.time.Year;
import java.util.Comparator;
import java.util.List;

/**
 * HTTP query parameters DTO for GET /v1/streamings.
 * Relies on Spring MVC enum binding and Jakarta Bean Validation, keeping SearchService focused on orchestration.
 */
public record SearchStreamingsRequest(

        @BindParam("categorias")
        @Parameter(
                name = "categorias",
                description = "Categorias separadas por vírgula (ex.: HORROR,THRILLER)",
                array = @ArraySchema(schema = @Schema(implementation = VideoCategory.class)),
                example = "HORROR,THRILLER",
                required = true
        )
        @NotNull(message = "Required parameter 'categorias' was not provided!")
        @NotEmpty(message = "Parameter 'categorias' cannot be empty!")
        List<@NotNull(message = "Parameter 'categorias' cannot contain empty or blank values!") VideoCategory> categories,

        @BindParam("regiao")
        @Parameter(
                name = "regiao",
                description = "Código do país/mercado para consulta de disponibilidade",
                schema = @Schema(implementation = SearchRegion.class, defaultValue = "BR"),
                required = false
        )
        SearchRegion region,

        @BindParam("tipo")
        @Parameter(
                name = "tipo",
                description = "Tipo de mídia considerado na busca",
                schema = @Schema(implementation = MediaType.class, defaultValue = "ALL"),
                required = false
        )
        MediaType mediaType,

        @BindParam("operador")
        @Parameter(
                name = "operador",
                description = "Operador lógico aplicado quando múltiplas categorias são informadas: OR (qualquer categoria) ou AND (todas simultaneamente)",
                schema = @Schema(implementation = CategoryOperator.class, defaultValue = "OR"),
                required = false
        )
        CategoryOperator operator,

        @BindParam("ordenacao")
        @Parameter(
                name = "ordenacao",
                description = "Critério de ordenação dos destaques no TMDB",
                schema = @Schema(implementation = SortOption.class, defaultValue = "POPULARIDADE"),
                required = false
        )
        SortOption sortBy,

        @BindParam("anoInicio")
        @Parameter(
                name = "anoInicio",
                description = "Ano inicial de lançamento (inclusivo, ex.: 1980)",
                schema = @Schema(type = "integer", minimum = "1900", example = "1980"),
                required = false
        )
        @Min(value = 1900, message = "Parameter 'anoInicio' must be at least 1900!")
        @Max(value = 2100, message = "Parameter 'anoInicio' must be at most 2100!")
        Integer yearFrom,

        @BindParam("anoFim")
        @Parameter(
                name = "anoFim",
                description = "Ano final de lançamento (inclusivo, ex.: 1989)",
                schema = @Schema(type = "integer", minimum = "1900", example = "1989"),
                required = false
        )
        @Min(value = 1900, message = "Parameter 'anoFim' must be at least 1900!")
        @Max(value = 2100, message = "Parameter 'anoFim' must be at most 2100!")
        Integer yearTo
) {

    public static final int MIN_RELEASE_YEAR = 1900;

    public SearchStreamingsRequest {
        region = region == null ? SearchRegion.BR : region;
        mediaType = mediaType == null ? MediaType.ALL : mediaType;
        operator = operator == null ? CategoryOperator.OR : operator;
        sortBy = sortBy == null ? SortOption.POPULARIDADE : sortBy;
    }

    public static SearchStreamingsRequest of(
            List<VideoCategory> categories,
            SearchRegion region,
            MediaType mediaType
    ) {
        return new SearchStreamingsRequest(categories, region, mediaType, null, null, null, null);
    }

    public static SearchStreamingsRequest of(
            List<VideoCategory> categories,
            SearchRegion region,
            MediaType mediaType,
            CategoryOperator operator
    ) {
        return new SearchStreamingsRequest(categories, region, mediaType, operator, null, null, null);
    }

    public static SearchStreamingsRequest of(
            List<VideoCategory> categories,
            SearchRegion region,
            MediaType mediaType,
            CategoryOperator operator,
            SortOption sortBy,
            Integer yearFrom,
            Integer yearTo
    ) {
        return new SearchStreamingsRequest(categories, region, mediaType, operator, sortBy, yearFrom, yearTo);
    }

    @AssertTrue(message = "Parameter 'anoInicio' cannot be greater than 'anoFim'!")
    public boolean isYearRangeValid() {
        return yearFrom == null || yearTo == null || yearFrom <= yearTo;
    }

    @AssertTrue(message = "Release year cannot exceed next year!")
    public boolean isYearWithinCurrentHorizon() {
        int maxYear = Year.now().getValue() + 1;
        boolean validFrom = yearFrom == null || yearFrom <= maxYear;
        boolean validTo = yearTo == null || yearTo <= maxYear;
        return validFrom && validTo;
    }

    public SearchRequestParams toParams() {
        List<VideoCategory> normalizedCategories = categories.stream()
                .distinct()
                .sorted(Comparator.comparing(Enum::name))
                .toList();
        return new SearchRequestParams(normalizedCategories, region, mediaType, operator, sortBy, yearFrom, yearTo);
    }
}
