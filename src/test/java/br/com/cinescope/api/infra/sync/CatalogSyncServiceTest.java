package br.com.cinescope.api.infra.sync;

import br.com.cinescope.api.client.api.TmdbClient;
import br.com.cinescope.api.client.dto.tmdb.TmdbDiscoverQueryParams;
import br.com.cinescope.api.client.dto.tmdb.TmdbDiscoverResponse;
import br.com.cinescope.api.client.dto.tmdb.TmdbTitleItemDto;
import br.com.cinescope.api.dto.request.SearchRegion;
import br.com.cinescope.api.entity.MediaType;
import br.com.cinescope.api.infra.configuration.RedisCacheConfig;
import br.com.cinescope.api.persistence.entity.CatalogSyncRunEntity;
import br.com.cinescope.api.persistence.entity.CategoryEntity;
import br.com.cinescope.api.persistence.entity.StreamingPlatformEntity;
import br.com.cinescope.api.persistence.repository.CatalogSyncRunRepository;
import br.com.cinescope.api.persistence.repository.CategoryRepository;
import br.com.cinescope.api.persistence.repository.StreamingPlatformRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatalogSyncServiceTest {

    @Mock
    private TmdbClient tmdbClient;

    @Mock
    private StreamingPlatformRepository platformRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private CatalogSyncRunRepository syncRunRepository;

    @Mock
    private CatalogSyncJdbcWriter jdbcWriter;

    @Mock
    private ObjectProvider<CacheManager> cacheManagerProvider;

    @Mock
    private CacheManager cacheManager;

    @Mock
    private Cache searchCache;

    @Mock
    private Cache countCache;

    private CatalogSyncProperties properties;
    private CatalogSyncService syncService;

    private StreamingPlatformEntity netflix;
    private List<CategoryEntity> categories;

    @BeforeEach
    void setUp() {
        properties = new CatalogSyncProperties();
        properties.setRequestDelayMs(0L);
        properties.setRegions(List.of(SearchRegion.BR));

        syncService = new CatalogSyncService(
                tmdbClient,
                platformRepository,
                categoryRepository,
                syncRunRepository,
                jdbcWriter,
                properties,
                cacheManagerProvider
        );

        netflix = StreamingPlatformEntity.builder()
                .id((short) 1)
                .code("NETFLIX")
                .name("Netflix")
                .tmdbProviderIds("8|1796")
                .monetizationModel("flatrate")
                .active(true)
                .build();

        categories = List.of(
                CategoryEntity.builder().id((short) 1).code("ACTION").namePt("Ação").tmdbMovieGenreId(28).tmdbTvGenreId(10759).supportsMovies(true).supportsSeries(true).build(),
                CategoryEntity.builder().id((short) 2).code("ADVENTURE").namePt("Aventura").tmdbMovieGenreId(12).tmdbTvGenreId(10759).supportsMovies(true).supportsSeries(true).build(),
                CategoryEntity.builder().id((short) 18).code("HORROR").namePt("Terror").tmdbMovieGenreId(27).tmdbTvGenreId(null).supportsMovies(true).supportsSeries(false).build()
        );

        lenient().when(syncRunRepository.save(any(CatalogSyncRunEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void shouldPaginateDirectlyWithoutDateFilterWhenCatalogIsWithin500PagesAndEvictCaches() {
        when(platformRepository.findAllByActiveTrueOrderByIdAsc()).thenReturn(List.of(netflix));
        when(categoryRepository.findAll()).thenReturn(categories);
        when(cacheManagerProvider.getIfAvailable()).thenReturn(cacheManager);
        when(cacheManager.getCache(RedisCacheConfig.STREAMING_SEARCH_CACHE)).thenReturn(searchCache);
        when(cacheManager.getCache(RedisCacheConfig.STREAMING_CATALOG_COUNT_CACHE)).thenReturn(countCache);

        when(tmdbClient.discoverMovies(any())).thenAnswer(invocation -> {
            TmdbDiscoverQueryParams params = invocation.getArgument(0);
            assertNull(params.getPrimaryReleaseDateGte());
            assertNull(params.getPrimaryReleaseDateLte());
            assertEquals("primary_release_date.asc", params.getSort_by());
            assertNull(params.getWith_genres());

            long id = Integer.valueOf(1).equals(params.getPage()) ? 101L : 102L;
            return TmdbDiscoverResponse.builder()
                    .page(params.getPage())
                    .totalResults(25)
                    .totalPages(2)
                    .results(List.of(TmdbTitleItemDto.builder().id(id).title("Movie " + id).build()))
                    .build();
        });

        when(tmdbClient.discoverTv(any())).thenReturn(
                TmdbDiscoverResponse.builder()
                        .page(1)
                        .totalResults(1)
                        .totalPages(1)
                        .results(List.of(TmdbTitleItemDto.builder().id(201L).name("Series 201").genreIds(List.of(10759)).build()))
                        .build()
        );

        when(jdbcWriter.persistMoviePage(eq((short) 1), eq(SearchRegion.BR), any(), any(), any())).thenReturn(1);
        when(jdbcWriter.persistSeriesPage(eq((short) 1), eq(SearchRegion.BR), any(), any(), any())).thenReturn(1);
        when(jdbcWriter.deleteStaleStreamingMovies(eq((short) 1), eq(SearchRegion.BR), any())).thenReturn(3);
        when(jdbcWriter.deleteStaleStreamingSeries(eq((short) 1), eq(SearchRegion.BR), any())).thenReturn(1);

        CatalogSyncService.SyncSummary summary = syncService.syncAll();

        assertEquals(2, summary.succeededRuns());
        assertEquals(0, summary.failedRuns());
        assertEquals(3, summary.titlesUpserted());
        assertEquals(4, summary.titlesRemoved());

        verify(tmdbClient, times(2)).discoverMovies(any());
        verify(tmdbClient, times(1)).discoverTv(any());
        verify(jdbcWriter).deleteStaleStreamingMovies(eq((short) 1), eq(SearchRegion.BR), any());
        verify(jdbcWriter).deleteStaleStreamingSeries(eq((short) 1), eq(SearchRegion.BR), any());
        verify(searchCache).clear();
        verify(countCache).clear();

        // Verify TV shared genre ID 10759 maps to both ACTION (1) and ADVENTURE (2)
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<Integer, List<Short>>> tvMapCaptor = ArgumentCaptor.forClass(Map.class);
        verify(jdbcWriter).persistSeriesPage(eq((short) 1), eq(SearchRegion.BR), any(), any(), tvMapCaptor.capture());
        assertEquals(List.of((short) 1, (short) 2), tvMapCaptor.getValue().get(10759));
    }

    @Test
    void shouldAdaptivelySplitDateRangesWhenCatalogExceeds500Pages() {
        when(tmdbClient.discoverMovies(any())).thenAnswer(invocation -> {
            TmdbDiscoverQueryParams params = invocation.getArgument(0);
            String gte = params.getPrimaryReleaseDateGte();
            String lte = params.getPrimaryReleaseDateLte();

            // 1. Initial unfiltered call exceeds 500 pages
            if (gte == null && lte == null) {
                return TmdbDiscoverResponse.builder().page(1).totalResults(12000).totalPages(600).results(List.of()).build();
            }
            // 2. Min date probe (gte=1880-01-01, lte=null)
            if ("1880-01-01".equals(gte) && lte == null) {
                return TmdbDiscoverResponse.builder()
                        .page(1).totalResults(12000).totalPages(600)
                        .results(List.of(TmdbTitleItemDto.builder().id(1L).releaseDate("2020-01-01").build()))
                        .build();
            }

            LocalDate from = LocalDate.parse(gte);
            LocalDate to = LocalDate.parse(lte);
            long spanDays = java.time.temporal.ChronoUnit.DAYS.between(from, to);

            // Full span [2020-01-01 .. maxDate] still exceeds 500 pages -> trigger split!
            if (spanDays > 1500) {
                return TmdbDiscoverResponse.builder().page(1).totalResults(12000).totalPages(600).results(List.of()).build();
            }
            // First half has 0 titles (empty branch)
            if (from.equals(LocalDate.of(2020, 1, 1))) {
                return TmdbDiscoverResponse.builder().page(1).totalResults(0).totalPages(0).results(List.of()).build();
            }
            // Second half fits in 1 page
            return TmdbDiscoverResponse.builder()
                    .page(1).totalResults(1).totalPages(1)
                    .results(List.of(TmdbTitleItemDto.builder().id(555L).title("Recent Movie").build()))
                    .build();
        });

        when(jdbcWriter.persistMoviePage(eq((short) 1), eq(SearchRegion.BR), any(), any(), any())).thenReturn(1);
        when(jdbcWriter.deleteStaleStreamingMovies(eq((short) 1), eq(SearchRegion.BR), any())).thenReturn(0);

        CatalogSyncRunEntity run = syncService.syncCatalog(netflix, SearchRegion.BR, MediaType.MOVIE, Map.of(27, List.of((short) 18)));

        assertEquals(CatalogSyncRunEntity.Status.SUCCESS, run.getStatus());
        assertEquals(1, run.getTitlesUpserted());
        // 1 unfiltered + 1 min-date probe + 1 full span + 2 split halves = 5 calls
        verify(tmdbClient, times(5)).discoverMovies(any());
        verify(jdbcWriter).deleteStaleStreamingMovies(eq((short) 1), eq(SearchRegion.BR), any());
    }

    @Test
    void shouldMarkRunAsFailedAndSkipStaleDeletionWhenTmdbThrowsException() {
        when(tmdbClient.discoverMovies(any())).thenThrow(new RuntimeException("TMDB outage"));

        CatalogSyncRunEntity run = syncService.syncCatalog(netflix, SearchRegion.BR, MediaType.MOVIE, Map.of());

        assertEquals(CatalogSyncRunEntity.Status.FAILED, run.getStatus());
        assertEquals("TMDB outage", run.getErrorMessage());
        assertNotNull(run.getFinishedAt());
        verify(jdbcWriter, never()).deleteStaleStreamingMovies(anyShort(), any(), any());
    }

    @Test
    void shouldNormalizeAndFilterPlatformCodesWhenSyncPlatformsIsCalled() {
        when(platformRepository.findAllByActiveTrueAndCodeInOrderByIdAsc(List.of("TELECINE", "GLOBOPLAY")))
                .thenReturn(List.of());
        when(categoryRepository.findAll()).thenReturn(categories);

        CatalogSyncService.SyncSummary summary = syncService.syncPlatforms(List.of(" telecine ", "GLOBOPLAY", "TELECINE"));

        assertEquals(0, summary.succeededRuns());
        assertEquals(0, summary.failedRuns());
        verify(platformRepository).findAllByActiveTrueAndCodeInOrderByIdAsc(List.of("TELECINE", "GLOBOPLAY"));
        verify(platformRepository, never()).findAllByActiveTrueOrderByIdAsc();
    }
}
