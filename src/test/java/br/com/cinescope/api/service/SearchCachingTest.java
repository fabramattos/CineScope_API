package br.com.cinescope.api.service;

import br.com.cinescope.api.client.api.TmdbClient;
import br.com.cinescope.api.client.dto.tmdb.TmdbDiscoverQueryParams;
import br.com.cinescope.api.client.dto.tmdb.TmdbDiscoverResponse;
import br.com.cinescope.api.client.dto.tmdb.TmdbTitleItemDto;
import br.com.cinescope.api.dto.request.SearchStreamingsRequest;
import br.com.cinescope.api.dto.response.ResultsResponse;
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
        Cache cache = cacheManager.getCache(RedisCacheConfig.STREAMING_SEARCH_CACHE);
        if (cache != null) {
            cache.clear();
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
                SearchStreamingsRequest.of("TERROR,SUSPENSE", "BR", "TODOS").toParams()
        );
        ResultsResponse secondCall = searchService.searchStreamings(
                SearchStreamingsRequest.of("SUSPENSE,TERROR", "BR", "ALL", "OR").toParams()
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
                SearchStreamingsRequest.of("TERROR,SUSPENSE", "BR", "FILME", "OU").toParams()
        );
        ResultsResponse andResponse = searchService.searchStreamings(
                SearchStreamingsRequest.of("TERROR,SUSPENSE", "BR", "FILME", "E").toParams()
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
    void shouldSeparateCacheEntriesForSortAndYearRangeFilters() {
        when(tmdbClient.discoverMovies(any(TmdbDiscoverQueryParams.class))).thenReturn(
                TmdbDiscoverResponse.builder().totalResults(50).results(List.of()).build()
        );

        ResultsResponse eightiesVotes = searchService.searchStreamings(
                SearchStreamingsRequest.of("ACAO", "BR", "FILME", "OU", "VOTOS", 1980, 1989).toParams()
        );
        ResultsResponse ninetiesRating = searchService.searchStreamings(
                SearchStreamingsRequest.of("ACAO", "BR", "FILME", "OU", "NOTA", 1990, 1999).toParams()
        );

        assertEquals("VOTOS", eightiesVotes.sortBy());
        assertEquals("NOTA", ninetiesRating.sortBy());
        assertNotNull(cacheManager.getCache(RedisCacheConfig.STREAMING_SEARCH_CACHE)
                .get("BR:MOVIE:OR:VOTOS:1980:1989:ACTION"));
        assertNotNull(cacheManager.getCache(RedisCacheConfig.STREAMING_SEARCH_CACHE)
                .get("BR:MOVIE:OR:NOTA:1990:1999:ACTION"));
        verify(tmdbClient, times(8)).discoverMovies(any(TmdbDiscoverQueryParams.class));
    }

    @Test
    void shouldNotCacheResultWhenAnyStreamingReturnsError() {
        when(tmdbClient.discoverMovies(any(TmdbDiscoverQueryParams.class)))
                .thenThrow(new RuntimeException("Temporary TMDB error"));

        ResultsResponse response = searchService.searchStreamings(
                SearchStreamingsRequest.of("TERROR", "BR", "FILME").toParams()
        );

        assertTrue(response.hasErrors());
        assertNull(cacheManager.getCache(RedisCacheConfig.STREAMING_SEARCH_CACHE)
                .get("BR:MOVIE:OR:POPULARIDADE:ALL:ALL:HORROR"));
    }
}
