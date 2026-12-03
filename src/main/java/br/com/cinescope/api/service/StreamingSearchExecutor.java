package br.com.cinescope.api.service;

import br.com.cinescope.api.dto.request.SearchRequestParams;
import br.com.cinescope.api.dto.response.ItemResponse;
import br.com.cinescope.api.dto.response.ResultsResponse;
import br.com.cinescope.api.entity.VideoCategory;
import br.com.cinescope.api.infra.configuration.RedisCacheConfig;
import br.com.cinescope.api.infra.log.Logs;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;

@Service
@RequiredArgsConstructor
public class StreamingSearchExecutor {

    private final List<VideoStreamingCommand> streamingCommands;

    @Cacheable(
            cacheNames = RedisCacheConfig.STREAMING_SEARCH_CACHE,
            key = "#cacheKey",
            unless = "#result == null || #result.hasErrors()"
    )
    public ResultsResponse executeSearch(String cacheKey, SearchRequestParams requestParams) {
        Logs.info("Cache MISS for key '%s'. Querying streaming providers...".formatted(cacheKey), requestParams.getId());

        List<ItemResponse> unorderedResults = executeParallelSearches(requestParams);

        List<ItemResponse> sortedResults = unorderedResults.stream()
                .sorted(Comparator
                        .comparing((ItemResponse item) -> item.error() != null)
                        .thenComparing(ItemResponse::totalTitles, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(ItemResponse::referenceMonthlyPrice, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(ItemResponse::averageTopTitlesRating, Comparator.nullsLast(Comparator.reverseOrder()))
                )
                .toList();

        String bestStreaming = sortedResults.stream()
                .filter(item -> item.error() == null && item.totalTitles() != null && item.totalTitles() > 0)
                .map(ItemResponse::streaming)
                .findFirst()
                .orElse(null);

        return ResultsResponse.builder()
                .categories(requestParams.getCategories().stream().map(VideoCategory::getDisplayName).toList())
                .operator(requestParams.getOperator().name())
                .region(requestParams.getRegion().getValue())
                .mediaType(requestParams.getMediaType().name())
                .sortBy(requestParams.getSortBy().name())
                .yearFrom(requestParams.getYearFrom())
                .yearTo(requestParams.getYearTo())
                .bestStreaming(bestStreaming)
                .results(sortedResults)
                .build();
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
}
