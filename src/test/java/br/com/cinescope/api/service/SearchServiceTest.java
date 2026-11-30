package br.com.cinescope.api.service;

import br.com.cinescope.api.client.api.TmdbClient;
import br.com.cinescope.api.client.dto.tmdb.TmdbDiscoverQueryParams;
import br.com.cinescope.api.client.dto.tmdb.TmdbDiscoverResponse;
import br.com.cinescope.api.client.dto.tmdb.TmdbTitleItemDto;
import br.com.cinescope.api.dto.response.ItemResponse;
import br.com.cinescope.api.dto.response.ResultsResponse;
import br.com.cinescope.api.infra.exception.ErrorCode;
import br.com.cinescope.api.infra.exception.InvalidCategoryParameterException;
import br.com.cinescope.api.infra.exception.InvalidMediaTypeParameterException;
import br.com.cinescope.api.infra.exception.InvalidOperatorParameterException;
import br.com.cinescope.api.infra.exception.InvalidRegionParameterException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SearchServiceTest {

    @Mock
    private TmdbClient tmdbClient;

    private SearchService searchService;

    @BeforeEach
    void setUp() {
        NetflixStreamingService netflixService = new NetflixStreamingService(tmdbClient);
        PrimeVideoStreamingService primeVideoService = new PrimeVideoStreamingService(tmdbClient);
        DisneyPlusStreamingService disneyPlusService = new DisneyPlusStreamingService(tmdbClient);
        MaxStreamingService maxService = new MaxStreamingService(tmdbClient);
        StreamingSearchExecutor executor = new StreamingSearchExecutor(
                List.of(netflixService, primeVideoService, disneyPlusService, maxService)
        );
        searchService = new SearchService(executor);
    }

    @Test
    void shouldCompareAndRankStreamingsByHorrorCategory() {
        when(tmdbClient.discoverMovies(any(TmdbDiscoverQueryParams.class)))
                .thenAnswer(invocation -> {
                    TmdbDiscoverQueryParams params = invocation.getArgument(0);
                    return switch (params.getWith_watch_providers()) {
                        case "8|1796" -> TmdbDiscoverResponse.builder()
                                .page(1)
                                .totalResults(320)
                                .totalPages(16)
                                .results(List.of(
                                        TmdbTitleItemDto.builder()
                                                .id(1L)
                                                .title("Netflix Horror Movie")
                                                .voteAverage(7.8)
                                                .voteCount(500)
                                                .popularity(90.0)
                                                .releaseDate("2024-05-10")
                                                .posterPath("/netflix.jpg")
                                                .build()
                                ))
                                .build();
                        case "119" -> TmdbDiscoverResponse.builder()
                                .page(1)
                                .totalResults(450)
                                .totalPages(23)
                                .results(List.of(
                                        TmdbTitleItemDto.builder()
                                                .id(2L)
                                                .title("Prime Horror Movie")
                                                .voteAverage(7.4)
                                                .voteCount(800)
                                                .popularity(95.0)
                                                .releaseDate("2023-10-31")
                                                .posterPath("/prime.jpg")
                                                .build()
                                ))
                                .build();
                        case "337" -> TmdbDiscoverResponse.builder()
                                .page(1)
                                .totalResults(180)
                                .totalPages(9)
                                .results(List.of(
                                        TmdbTitleItemDto.builder()
                                                .id(3L)
                                                .title("Disney+ Horror Movie")
                                                .voteAverage(7.1)
                                                .voteCount(300)
                                                .popularity(80.0)
                                                .releaseDate("2022-10-14")
                                                .posterPath("/disney.jpg")
                                                .build()
                                ))
                                .build();
                        default -> TmdbDiscoverResponse.builder()
                                .page(1)
                                .totalResults(260)
                                .totalPages(13)
                                .results(List.of(
                                        TmdbTitleItemDto.builder()
                                                .id(4L)
                                                .title("HBO Max Horror Movie")
                                                .voteAverage(7.6)
                                                .voteCount(400)
                                                .popularity(88.0)
                                                .releaseDate("2024-03-01")
                                                .posterPath("/max.jpg")
                                                .build()
                                ))
                                .build();
                    };
                });

        ResultsResponse response = searchService.searchStreamingsByCategories("Terror", "BR", "TODOS");

        assertEquals("Amazon Prime Video", response.bestStreaming());
        assertEquals("OR", response.operator());
        assertEquals(4, response.results().size());
        assertEquals("Amazon Prime Video", response.results().get(0).streaming());
        assertEquals(450, response.results().get(0).totalTitles());
        assertEquals("Netflix", response.results().get(1).streaming());
        assertEquals(320, response.results().get(1).totalTitles());
        assertEquals("HBO Max", response.results().get(2).streaming());
        assertEquals(260, response.results().get(2).totalTitles());
        assertEquals("Disney+", response.results().get(3).streaming());
        assertEquals(180, response.results().get(3).totalTitles());

        // Horror has no native TV genre ID on TMDB; should not call /discover/tv with a movie genre ID
        verify(tmdbClient, never()).discoverTv(any());

        ArgumentCaptor<TmdbDiscoverQueryParams> captor = ArgumentCaptor.forClass(TmdbDiscoverQueryParams.class);
        verify(tmdbClient, times(4)).discoverMovies(captor.capture());
        assertTrue(captor.getAllValues().stream().allMatch(p -> "flatrate".equals(p.getWith_watch_monetization_types())));
        assertTrue(captor.getAllValues().stream().allMatch(p -> "27".equals(p.getWith_genres())));
    }

    @Test
    void shouldSumMoviesAndSeriesWhenCategorySupportsBoth() {
        when(tmdbClient.discoverMovies(any())).thenReturn(
                TmdbDiscoverResponse.builder().totalResults(100).results(List.of()).build()
        );
        when(tmdbClient.discoverTv(any())).thenReturn(
                TmdbDiscoverResponse.builder().totalResults(50).results(List.of()).build()
        );

        ResultsResponse response = searchService.searchStreamingsByCategories("Documentário,Ação", "BR", "TODOS");

        assertEquals(4, response.results().size());
        assertTrue(response.results().stream().allMatch(item -> item.totalTitles() == 150));
    }

    @Test
    void shouldUsePipeForOrOperatorAndIncludeSupportedTvGenres() {
        when(tmdbClient.discoverMovies(any())).thenReturn(
                TmdbDiscoverResponse.builder().totalResults(100).results(List.of()).build()
        );
        when(tmdbClient.discoverTv(any())).thenReturn(
                TmdbDiscoverResponse.builder().totalResults(40).results(List.of()).build()
        );

        ResultsResponse response = searchService.searchStreamingsByCategories("Ficção Científica,Terror", "BR", "TODOS", "OU");

        assertEquals("OR", response.operator());
        assertTrue(response.results().stream().allMatch(item -> item.totalTitles() == 140));

        ArgumentCaptor<TmdbDiscoverQueryParams> movieCaptor = ArgumentCaptor.forClass(TmdbDiscoverQueryParams.class);
        verify(tmdbClient, times(4)).discoverMovies(movieCaptor.capture());
        assertTrue(movieCaptor.getAllValues().stream().allMatch(p -> "27|878".equals(p.getWith_genres())));

        ArgumentCaptor<TmdbDiscoverQueryParams> tvCaptor = ArgumentCaptor.forClass(TmdbDiscoverQueryParams.class);
        verify(tmdbClient, times(4)).discoverTv(tvCaptor.capture());
        assertTrue(tvCaptor.getAllValues().stream().allMatch(p -> "10765".equals(p.getWith_genres())));
    }

    @Test
    void shouldUseCommaForAndOperatorAndSkipTvWhenAnyCategoryLacksTvGenre() {
        when(tmdbClient.discoverMovies(any())).thenReturn(
                TmdbDiscoverResponse.builder().totalResults(25).results(List.of()).build()
        );

        ResultsResponse response = searchService.searchStreamingsByCategories("Ficção Científica,Terror", "BR", "TODOS", "E");

        assertEquals("AND", response.operator());
        assertTrue(response.results().stream().allMatch(item -> item.totalTitles() == 25));

        ArgumentCaptor<TmdbDiscoverQueryParams> movieCaptor = ArgumentCaptor.forClass(TmdbDiscoverQueryParams.class);
        verify(tmdbClient, times(4)).discoverMovies(movieCaptor.capture());
        assertTrue(movieCaptor.getAllValues().stream().allMatch(p -> "27,878".equals(p.getWith_genres())));

        // HORROR has no native TV genre on TMDB, so AND mode must not query /discover/tv only with Sci-Fi
        verify(tmdbClient, never()).discoverTv(any());
    }

    @Test
    void shouldUseCommaForAndOperatorOnBothMoviesAndSeriesWhenAllCategoriesSupportTv() {
        when(tmdbClient.discoverMovies(any())).thenReturn(
                TmdbDiscoverResponse.builder().totalResults(30).results(List.of()).build()
        );
        when(tmdbClient.discoverTv(any())).thenReturn(
                TmdbDiscoverResponse.builder().totalResults(12).results(List.of()).build()
        );

        ResultsResponse response = searchService.searchStreamingsByCategories("Ação,Drama", "BR", "TODOS", "AND");

        assertEquals("AND", response.operator());
        assertTrue(response.results().stream().allMatch(item -> item.totalTitles() == 42));

        ArgumentCaptor<TmdbDiscoverQueryParams> movieCaptor = ArgumentCaptor.forClass(TmdbDiscoverQueryParams.class);
        verify(tmdbClient, times(4)).discoverMovies(movieCaptor.capture());
        assertTrue(movieCaptor.getAllValues().stream().allMatch(p -> "28,18".equals(p.getWith_genres())));

        ArgumentCaptor<TmdbDiscoverQueryParams> tvCaptor = ArgumentCaptor.forClass(TmdbDiscoverQueryParams.class);
        verify(tmdbClient, times(4)).discoverTv(tvCaptor.capture());
        assertTrue(tvCaptor.getAllValues().stream().allMatch(p -> "10759,18".equals(p.getWith_genres())));
    }

    @Test
    void shouldNormalizeAndSortCategoriesRegardlessOfInputOrderOrLanguage() {
        when(tmdbClient.discoverMovies(any())).thenReturn(
                TmdbDiscoverResponse.builder().totalResults(100).results(List.of()).build()
        );

        ResultsResponse ptReverseOrder = searchService.searchStreamingsByCategories("SUSPENSE,TERROR", "BR", "TODOS");
        ResultsResponse enNormalOrder = searchService.searchStreamingsByCategories("HORROR,THRILLER,HORROR", "BR", "ALL");

        assertEquals(List.of("Terror", "Suspense"), ptReverseOrder.categories());
        assertEquals(ptReverseOrder.categories(), enNormalOrder.categories());
        assertEquals("ALL", ptReverseOrder.mediaType());
    }

    @Test
    void shouldIsolateErrorWhenOneStreamingFailsWithoutBreakingResponse() {
        when(tmdbClient.discoverMovies(any())).thenAnswer(invocation -> {
            TmdbDiscoverQueryParams params = invocation.getArgument(0);
            if ("8|1796".equals(params.getWith_watch_providers())) {
                throw new RuntimeException("Simulated timeout");
            }
            if ("119".equals(params.getWith_watch_providers())) {
                return TmdbDiscoverResponse.builder().totalResults(200).results(List.of()).build();
            }
            return TmdbDiscoverResponse.builder().totalResults(150).results(List.of()).build();
        });

        ResultsResponse response = searchService.searchStreamingsByCategories("HORROR", "BR", "MOVIE");

        assertEquals("Amazon Prime Video", response.bestStreaming());
        ItemResponse first = response.results().get(0);
        ItemResponse last = response.results().get(3);
        assertNull(first.error());
        assertEquals("Netflix", last.streaming());
        assertEquals("Simulated timeout", last.error());
    }

    @Test
    void shouldThrowExceptionWhenParametersAreInvalid() {
        InvalidCategoryParameterException catEx = assertThrows(
                InvalidCategoryParameterException.class,
                () -> searchService.searchStreamingsByCategories("INVALID", "BR", "ALL")
        );
        assertEquals(ErrorCode.INVALID_CATEGORY_PARAMETER, catEx.getErrorCode());

        InvalidRegionParameterException regEx = assertThrows(
                InvalidRegionParameterException.class,
                () -> searchService.searchStreamingsByCategories("HORROR", "XX", "ALL")
        );
        assertEquals(ErrorCode.INVALID_REGION_PARAMETER, regEx.getErrorCode());

        InvalidMediaTypeParameterException typeEx = assertThrows(
                InvalidMediaTypeParameterException.class,
                () -> searchService.searchStreamingsByCategories("HORROR", "BR", "PODCAST")
        );
        assertEquals(ErrorCode.INVALID_MEDIA_TYPE_PARAMETER, typeEx.getErrorCode());

        InvalidOperatorParameterException opEx = assertThrows(
                InvalidOperatorParameterException.class,
                () -> searchService.searchStreamingsByCategories("HORROR", "BR", "ALL", "XOR")
        );
        assertEquals(ErrorCode.INVALID_OPERATOR_PARAMETER, opEx.getErrorCode());
    }
}
