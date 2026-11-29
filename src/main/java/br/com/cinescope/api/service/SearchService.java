package br.com.cinescope.api.service;

import br.com.cinescope.api.dto.request.SearchRegion;
import br.com.cinescope.api.dto.request.SearchRequestParams;
import br.com.cinescope.api.dto.response.AvailableCategoryResponse;
import br.com.cinescope.api.dto.response.ResultsResponse;
import br.com.cinescope.api.entity.CategoryOperator;
import br.com.cinescope.api.entity.MediaType;
import br.com.cinescope.api.entity.VideoCategory;
import br.com.cinescope.api.infra.exception.InvalidCategoryParameterException;
import br.com.cinescope.api.infra.exception.InvalidMediaTypeParameterException;
import br.com.cinescope.api.infra.exception.InvalidOperatorParameterException;
import br.com.cinescope.api.infra.exception.InvalidRegionParameterException;
import br.com.cinescope.api.infra.log.Logs;
import br.com.cinescope.api.util.StringUtils;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

@Service
public class SearchService {

    private final StreamingSearchExecutor streamingSearchExecutor;

    public SearchService(StreamingSearchExecutor streamingSearchExecutor) {
        this.streamingSearchExecutor = streamingSearchExecutor;
    }

    public ResultsResponse searchStreamingsByCategories(
            String categoriesParam,
            String regionParam,
            String mediaTypeParam
    ) {
        return searchStreamingsByCategories(categoriesParam, regionParam, mediaTypeParam, CategoryOperator.OR.name());
    }

    public ResultsResponse searchStreamingsByCategories(
            String categoriesParam,
            String regionParam,
            String mediaTypeParam,
            String operatorParam
    ) {
        List<VideoCategory> categories = parseCategories(categoriesParam);
        SearchRegion region = validateRegion(regionParam);
        MediaType mediaType = validateMediaType(mediaTypeParam);
        CategoryOperator operator = validateOperator(operatorParam);

        SearchRequestParams requestParams = new SearchRequestParams(categories, region, mediaType, operator);
        String cacheKey = requestParams.buildCacheKey();

        Logs.searchStarted(requestParams);
        ResultsResponse response = streamingSearchExecutor.executeSearch(cacheKey, requestParams);
        Logs.searchCompleted(requestParams);

        return response;
    }

    public List<AvailableCategoryResponse> listAvailableCategories() {
        return Arrays.stream(VideoCategory.values())
                .map(category -> AvailableCategoryResponse.builder()
                        .code(category.name())
                        .name(category.getDisplayName())
                        .supportsMovies(category.getTmdbMovieGenreId() != null)
                        .supportsSeries(category.getTmdbTvGenreId() != null)
                        .build())
                .toList();
    }

    private List<VideoCategory> parseCategories(String categoriesParam) {
        if (categoriesParam == null || categoriesParam.isBlank()) {
            throw new InvalidCategoryParameterException();
        }

        List<VideoCategory> categories = Arrays.stream(categoriesParam.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .map(value -> VideoCategory.fromParam(value)
                        .orElseThrow(() -> new InvalidCategoryParameterException(value)))
                .distinct()
                .sorted(Comparator.comparing(Enum::name))
                .toList();

        if (categories.isEmpty()) {
            throw new InvalidCategoryParameterException();
        }
        return categories;
    }

    private SearchRegion validateRegion(String regionParam) {
        if (regionParam == null || regionParam.isBlank()) {
            throw new InvalidRegionParameterException();
        }
        try {
            return SearchRegion.valueOf(StringUtils.normalizeText(regionParam));
        } catch (IllegalArgumentException ex) {
            throw new InvalidRegionParameterException();
        }
    }

    private MediaType validateMediaType(String mediaTypeParam) {
        if (mediaTypeParam == null || mediaTypeParam.isBlank()) {
            throw new InvalidMediaTypeParameterException();
        }
        return MediaType.fromParam(mediaTypeParam)
                .orElseThrow(InvalidMediaTypeParameterException::new);
    }

    private CategoryOperator validateOperator(String operatorParam) {
        if (operatorParam == null || operatorParam.isBlank()) {
            throw new InvalidOperatorParameterException();
        }
        return CategoryOperator.fromParam(operatorParam)
                .orElseThrow(InvalidOperatorParameterException::new);
    }
}
