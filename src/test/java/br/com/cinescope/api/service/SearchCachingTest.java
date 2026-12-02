package br.com.cinescope.api.service;

import br.com.cinescope.api.client.api.TmdbClient;
import br.com.cinescope.api.client.dto.tmdb.TmdbDiscoverQueryParams;
import br.com.cinescope.api.client.dto.tmdb.TmdbDiscoverResponse;
import br.com.cinescope.api.client.dto.tmdb.TmdbTitleItemDto;
import br.com.cinescope.api.dto.request.SearchRegion;
import br.com.cinescope.api.dto.request.SearchStreamingsRequest;
import br.com.cinescope.api.dto.response.ResultsResponse;
import br.com.cinescope.api.entity.CategoryOperator;
import br.com.cinescope.api.entity.MediaType;
import br.com.cinescope.api.entity.SortOption;
import br.com.cinescope.api.entity.VideoCategory;
import br.com.cinescope.api.infra.configuration.RedisCacheConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "spring.cache.type=simple",
        "management.health.redis.enabled=false"
})
class SearchCachingTest {

    @Autowired
    private SearchService searchService;

    @Autowired
    private CacheManager cacheManager;

    @MockitoBean
    private TmdbClient tmdbClient;

    @BeforeEach
    void clearCaches() {
        for (String cacheName : List.of(
                RedisCacheConfig.STREAMING_SEARCH_CACHE,
                RedisCacheConfig.STREAMING_CATALOG_COUNT_CACHE
        )) {
            Cache cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                cache.clear();
            }
        }
    }

    @Test
    void shouldHitCacheAndSkipFeignWhenCategoriesAreSameInDifferentOrder() {
        when(tmdbClient.discoverMovies(any(TmdbDiscoverQueryParams.class))).thenReturn(
                TmdbDiscoverResponse.builder()
                        .totalResults(120)
                        .results(List.of(
                                TmdbTitleItemDto.builder()
                                        .id(10L)
                                        .title("Cached Movie")
                                        .voteAverage(7.5)
                                        .voteCount(100)
                                        .popularity(50.0)
                                        .build()
                        ))
                        .build()
        );

        ResultsResponse firstCall = searchService.searchStreamings(
                SearchStreamingsRequest.of(
                        List.of(VideoCategory.HORROR, VideoCategory.THRILLER), SearchRegion.BR, MediaType.ALL
                ).toParams()
        );
        ResultsResponse secondCall = searchService.searchStreamings(
                SearchStreamingsRequest.of(
                        List.of(VideoCategory.THRILLER, VideoCategory.HORROR), SearchRegion.BR, MediaType.ALL, CategoryOperator.OR
                ).toParams()
        );

        assertEquals(firstCall, secondCall);
        assertNotNull(cacheManager.getCache(RedisCacheConfig.STREAMING_SEARCH_CACHE)
                .get("BR:ALL:OR:POPULARIDADE:ALL:ALL:HORROR_THRILLER"));
        // Only called during the first request (once per streaming: Netflix + Prime Video + Disney+ + HBO Max = 4)
        verify(tmdbClient, times(4)).discoverMovies(any(TmdbDiscoverQueryParams.class));
    }

    @Test
    void shouldSeparateCacheEntriesForOrAndAndOperators() {
        when(tmdbClient.discoverMovies(any(TmdbDiscoverQueryParams.class))).thenReturn(
                TmdbDiscoverResponse.builder().totalResults(120).results(List.of()).build()
        );

        ResultsResponse orResponse = searchService.searchStreamings(
                SearchStreamingsRequest.of(
                        List.of(VideoCategory.HORROR, VideoCategory.THRILLER), SearchRegion.BR, MediaType.MOVIE, CategoryOperator.OR
                ).toParams()
        );
        ResultsResponse andResponse = searchService.searchStreamings(
                SearchStreamingsRequest.of(
                        List.of(VideoCategory.HORROR, VideoCategory.THRILLER), SearchRegion.BR, MediaType.MOVIE, CategoryOperator.AND
                ).toParams()
        );

        assertEquals("OR", orResponse.operator());
        assertEquals("AND", andResponse.operator());
        assertNotNull(cacheManager.getCache(RedisCacheConfig.STREAMING_SEARCH_CACHE)
                .get("BR:MOVIE:OR:POPULARIDADE:ALL:ALL:HORROR_THRILLER"));
        assertNotNull(cacheManager.getCache(RedisCacheConfig.STREAMING_SEARCH_CACHE)
                .get("BR:MOVIE:AND:POPULARIDADE:ALL:ALL:HORROR_THRILLER"));
        verify(tmdbClient, times(8)).discoverMovies(any(TmdbDiscoverQueryParams.class));
    }

    @Test
    void shouldSeparateCacheEntriesForSortAndYearRangeFiltersAndReuseBaseCatalogCount() {
        when(tmdbClient.discoverMovies(any(TmdbDiscoverQueryParams.class))).thenAnswer(invocation -> {
            TmdbDiscoverQueryParams params = invocation.getArgument(0);
            int total = Integer.valueOf(150).equals(params.getVoteCountGte()) ? 36 : 61;
            return TmdbDiscoverResponse.builder().totalResults(total).results(List.of()).build();
        });

        ResultsResponse eightiesVotes = searchService.searchStreamings(
                SearchStreamingsRequest.of(
                        List.of(VideoCategory.ACTION), SearchRegion.BR, MediaType.MOVIE, CategoryOperator.OR, SortOption.VOTOS, 1980, 1989
                ).toParams()
        );
        ResultsResponse ninetiesRating = searchService.searchStreamings(
                SearchStreamingsRequest.of(
                        List.of(VideoCategory.ACTION), SearchRegion.BR, MediaType.MOVIE, CategoryOperator.OR, SortOption.NOTA, 1990, 1999
                ).toParams()
        );

        assertEquals("VOTOS", eightiesVotes.sortBy());
        assertEquals("NOTA", ninetiesRating.sortBy());
        assertTrue(eightiesVotes.results().stream().allMatch(item -> item.totalTitles() == 61));
        assertTrue(ninetiesRating.results().stream().allMatch(item -> item.totalTitles() == 61));
        assertNotNull(cacheManager.getCache(RedisCacheConfig.STREAMING_SEARCH_CACHE)
                .get("BR:MOVIE:OR:VOTOS:1980:1989:ACTION"));
        assertNotNull(cacheManager.getCache(RedisCacheConfig.STREAMING_SEARCH_CACHE)
                .get("BR:MOVIE:OR:NOTA:1990:1999:ACTION"));
        // 4 calls for VOTOS (1980-1989) + 8 calls for NOTA (1990-1999, cold base count + highlights) = 12
        verify(tmdbClient, times(12)).discoverMovies(any(TmdbDiscoverQueryParams.class));
    }

    @Test
    void shouldReuseBaseCatalogCountCacheBetweenPopularidadeAndNotaForSameFilters() {
        when(tmdbClient.discoverMovies(any(TmdbDiscoverQueryParams.class))).thenAnswer(invocation -> {
            TmdbDiscoverQueryParams params = invocation.getArgument(0);
            boolean isNota = Integer.valueOf(150).equals(params.getVoteCountGte());
            int total = switch (params.getWith_watch_providers()) {
                case "119" -> isNota ? 522 : 918;
                case "8|1796" -> isNota ? 410 : 807;
                case "337" -> isNota ? 210 : 400;
                default -> isNota ? 300 : 550;
            };
            TmdbTitleItemDto title = TmdbTitleItemDto.builder()
                    .id(isNota ? 2L : 1L)
                    .title(isNota ? "Top Rated Movie" : "Most Popular Movie")
                    .voteAverage(isNota ? 8.8 : 7.1)
                    .voteCount(isNota ? 400 : 1200)
                    .popularity(isNota ? 30.0 : 99.0)
                    .build();
            return TmdbDiscoverResponse.builder().totalResults(total).results(List.of(title)).build();
        });

        ResultsResponse popularidade = searchService.searchStreamings(
                SearchStreamingsRequest.of(
                        List.of(VideoCategory.ACTION), SearchRegion.BR, MediaType.MOVIE, CategoryOperator.OR, SortOption.POPULARIDADE, 1980, 1989
                ).toParams()
        );
        ResultsResponse nota = searchService.searchStreamings(
                SearchStreamingsRequest.of(
                        List.of(VideoCategory.ACTION), SearchRegion.BR, MediaType.MOVIE, CategoryOperator.OR, SortOption.NOTA, 1980, 1989
                ).toParams()
        );

        assertEquals(popularidade.results().size(), nota.results().size());
        for (int i = 0; i < popularidade.results().size(); i++) {
            assertEquals(popularidade.results().get(i).streaming(), nota.results().get(i).streaming());
            assertEquals(popularidade.results().get(i).totalTitles(), nota.results().get(i).totalTitles());
            assertEquals(popularidade.results().get(i).pricePerTitle(), nota.results().get(i).pricePerTitle());
            assertEquals("Top Rated Movie", nota.results().get(i).highlights().get(0).title());
        }
        assertEquals(918, nota.results().get(0).totalTitles());
        assertEquals("Top Rated Movie", nota.results().get(0).highlights().get(0).title());
        assertNotNull(cacheManager.getCache(RedisCacheConfig.STREAMING_CATALOG_COUNT_CACHE)
                .get("PRIME_VIDEO:BR:MOVIE:OR:1980:1989:ACTION"));
        // 4 calls for POPULARIDADE + ONLY 4 highlight calls for NOTA (reusing base count cache) = 8 total
        verify(tmdbClient, times(8)).discoverMovies(any(TmdbDiscoverQueryParams.class));
    }

    @Test
    void shouldNotCacheResultWhenAnyStreamingReturnsError() {
        when(tmdbClient.discoverMovies(any(TmdbDiscoverQueryParams.class)))
                .thenThrow(new RuntimeException("Temporary TMDB error"));

        ResultsResponse response = searchService.searchStreamings(
                SearchStreamingsRequest.of(List.of(VideoCategory.HORROR), SearchRegion.BR, MediaType.MOVIE).toParams()
        );

        assertTrue(response.hasErrors());
        assertNull(cacheManager.getCache(RedisCacheConfig.STREAMING_SEARCH_CACHE)
                .get("BR:MOVIE:OR:POPULARIDADE:ALL:ALL:HORROR"));
        assertNull(cacheManager.getCache(RedisCacheConfig.STREAMING_CATALOG_COUNT_CACHE)
                .get("NETFLIX:BR:MOVIE:OR:ALL:ALL:HORROR"));
    }
}
