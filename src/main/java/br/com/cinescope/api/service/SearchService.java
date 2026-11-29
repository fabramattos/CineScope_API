package br.com.cinescope.api.service;

import br.com.cinescope.api.dto.request.SearchRegion;
import br.com.cinescope.api.dto.request.SearchRequestParams;
import br.com.cinescope.api.dto.response.AvailableCategoryResponse;
import br.com.cinescope.api.dto.response.ItemResponse;
import br.com.cinescope.api.dto.response.ResultsResponse;
import br.com.cinescope.api.entity.MediaType;
import br.com.cinescope.api.entity.VideoCategory;
import br.com.cinescope.api.infra.exception.InvalidCategoryParameterException;
import br.com.cinescope.api.infra.exception.InvalidMediaTypeParameterException;
import br.com.cinescope.api.infra.exception.InvalidRegionParameterException;
import br.com.cinescope.api.infra.log.Logs;
import br.com.cinescope.api.util.StringUtils;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;

@Service
public class SearchService {

    private final List<VideoStreamingCommand> streamingCommands;

    public SearchService(List<VideoStreamingCommand> streamingCommands) {
        this.streamingCommands = streamingCommands;
    }

    public ResultsResponse searchStreamingsByCategories(
            String categoriesParam,
            String regionParam,
            String mediaTypeParam
    ) {
        List<VideoCategory> categories = parseCategories(categoriesParam);
        SearchRegion region = validateRegion(regionParam);
        MediaType mediaType = validateMediaType(mediaTypeParam);

        SearchRequestParams requestParams = new SearchRequestParams(categories, region, mediaType);
        Logs.searchStarted(requestParams);

        List<ItemResponse> unorderedResults = executeParallelSearches(requestParams);

        List<ItemResponse> sortedResults = unorderedResults.stream()
                .sorted(Comparator
                        .comparing((ItemResponse item) -> item.error() != null)
                        .thenComparing(ItemResponse::totalTitles, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(ItemResponse::averageTopTitlesRating, Comparator.nullsLast(Comparator.reverseOrder()))
                )
                .toList();

        String bestStreaming = sortedResults.stream()
                .filter(item -> item.error() == null && item.totalTitles() != null && item.totalTitles() > 0)
                .map(ItemResponse::streaming)
                .findFirst()
                .orElse(null);

        Logs.searchCompleted(requestParams);

        return ResultsResponse.builder()
                .categories(categories.stream().map(VideoCategory::getDisplayName).toList())
                .region(region.getValue())
                .mediaType(mediaType.name())
                .bestStreaming(bestStreaming)
                .results(sortedResults)
                .build();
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

    private List<ItemResponse> executeParallelSearches(SearchRequestParams requestParams) {
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<CompletableFuture<ItemResponse>> futures = streamingCommands.stream()
                    .map(streaming -> CompletableFuture.supplyAsync(
                            () -> streaming.searchByCategories(requestParams),
                            executor
                    ))
                    .toList();

            return futures.stream()
                    .map(CompletableFuture::join)
                    .toList();
        }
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
}
