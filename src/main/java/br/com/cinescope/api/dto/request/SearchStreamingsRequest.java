package br.com.cinescope.api.dto.request;

import br.com.cinescope.api.entity.CategoryOperator;
import br.com.cinescope.api.entity.MediaType;
import br.com.cinescope.api.entity.SortOption;
import br.com.cinescope.api.entity.VideoCategory;
import br.com.cinescope.api.infra.exception.InvalidCategoryParameterException;
import br.com.cinescope.api.infra.exception.InvalidMediaTypeParameterException;
import br.com.cinescope.api.infra.exception.InvalidOperatorParameterException;
import br.com.cinescope.api.infra.exception.InvalidRegionParameterException;
import br.com.cinescope.api.infra.exception.InvalidSortParameterException;
import br.com.cinescope.api.util.StringUtils;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.BindParam;

import java.time.Year;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * HTTP query parameters DTO for GET /v1/streamings.
 * Concentrates Jakarta Bean Validation and enum/domain parsing, keeping SearchService focused on orchestration.
 */
public record SearchStreamingsRequest(

        @BindParam("categorias")
        @Parameter(
                name = "categorias",
                description = "Categorias separadas por vírgula (aceita português com/sem acento ou código em inglês). Exemplos: `TERROR,SUSPENSE` ou `HORROR,THRILLER`",
                example = "TERROR,SUSPENSE",
                required = true
        )
        @NotNull(message = "Required parameter 'categorias' was not provided!")
        @NotBlank(message = "Parameter 'categorias' is invalid or empty!")
        String categories,

        @BindParam("regiao")
        @Parameter(
                name = "regiao",
                description = "Código do país/mercado para consulta de disponibilidade",
                schema = @Schema(type = "string", allowableValues = {"BR", "US"}, defaultValue = "BR", example = "BR"),
                required = false
        )
        String region,

        @BindParam("tipo")
        @Parameter(
                name = "tipo",
                description = "Tipo de mídia considerado na busca (aceita TODOS/ALL, FILME/MOVIE, SERIE/SERIES)",
                schema = @Schema(type = "string", allowableValues = {"TODOS", "FILME", "SERIE", "ALL", "MOVIE", "SERIES"}, defaultValue = "TODOS", example = "TODOS"),
                required = false
        )
        String mediaType,

        @BindParam("operador")
        @Parameter(
                name = "operador",
                description = "Operador lógico aplicado quando múltiplas categorias são informadas: OU/OR (qualquer categoria) ou E/AND (todas simultaneamente)",
                schema = @Schema(type = "string", allowableValues = {"OU", "OR", "E", "AND"}, defaultValue = "OU", example = "OU"),
                required = false
        )
        String operator,

        @BindParam("ordenacao")
        @Parameter(
                name = "ordenacao",
                description = "Critério de ordenação dos destaques no TMDB: POPULARIDADE (em alta), NOTA (melhores avaliados com piso de votos), VOTOS (mais votados) ou RECENTES (lançamentos mais recentes)",
                schema = @Schema(type = "string", allowableValues = {"POPULARIDADE", "NOTA", "VOTOS", "RECENTES", "POPULARITY", "RATING", "VOTES", "RECENT"}, defaultValue = "POPULARIDADE", example = "POPULARIDADE"),
                required = false
        )
        String sortBy,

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
        region = region == null ? "BR" : region;
        mediaType = mediaType == null ? "TODOS" : mediaType;
        operator = operator == null ? "OU" : operator;
        sortBy = sortBy == null ? "POPULARIDADE" : sortBy;
    }

    public static SearchStreamingsRequest of(String categories, String region, String mediaType) {
        return new SearchStreamingsRequest(categories, region, mediaType, null, null, null, null);
    }

    public static SearchStreamingsRequest of(String categories, String region, String mediaType, String operator) {
        return new SearchStreamingsRequest(categories, region, mediaType, operator, null, null, null);
    }

    public static SearchStreamingsRequest of(
            String categories,
            String region,
            String mediaType,
            String operator,
            String sortBy,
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
        return new SearchRequestParams(
                parseCategories(),
                parseRegion(),
                parseMediaType(),
                parseOperator(),
                parseSortBy(),
                yearFrom,
                yearTo
        );
    }

    private List<VideoCategory> parseCategories() {
        if (categories == null || categories.isBlank()) {
            throw new InvalidCategoryParameterException();
        }

        List<VideoCategory> parsed = Arrays.stream(categories.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .map(value -> VideoCategory.fromParam(value)
                        .orElseThrow(() -> new InvalidCategoryParameterException(value)))
                .distinct()
                .sorted(Comparator.comparing(Enum::name))
                .toList();

        if (parsed.isEmpty()) {
            throw new InvalidCategoryParameterException();
        }
        return parsed;
    }

    private SearchRegion parseRegion() {
        if (region.isBlank()) {
            throw new InvalidRegionParameterException();
        }
        try {
            return SearchRegion.valueOf(StringUtils.normalizeText(region));
        } catch (IllegalArgumentException ex) {
            throw new InvalidRegionParameterException();
        }
    }

    private MediaType parseMediaType() {
        if (mediaType.isBlank()) {
            throw new InvalidMediaTypeParameterException();
        }
        return MediaType.fromParam(mediaType)
                .orElseThrow(InvalidMediaTypeParameterException::new);
    }

    private CategoryOperator parseOperator() {
        if (operator.isBlank()) {
            throw new InvalidOperatorParameterException();
        }
        return CategoryOperator.fromParam(operator)
                .orElseThrow(InvalidOperatorParameterException::new);
    }

    private SortOption parseSortBy() {
        if (sortBy.isBlank()) {
            throw new InvalidSortParameterException();
        }
        return SortOption.fromParam(sortBy)
                .orElseThrow(InvalidSortParameterException::new);
    }
}
