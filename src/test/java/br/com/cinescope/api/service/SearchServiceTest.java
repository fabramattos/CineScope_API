package br.com.cinescope.api.service;

import br.com.cinescope.api.client.api.TmdbClient;
import br.com.cinescope.api.client.dto.tmdb.TmdbDiscoverQueryParams;
import br.com.cinescope.api.client.dto.tmdb.TmdbDiscoverResponse;
import br.com.cinescope.api.client.dto.tmdb.TmdbTitleItemDto;
import br.com.cinescope.api.dto.request.SearchRegion;
import br.com.cinescope.api.dto.request.SearchStreamingsRequest;
import br.com.cinescope.api.dto.response.ItemResponse;
import br.com.cinescope.api.dto.response.ResultsResponse;
import br.com.cinescope.api.entity.CategoryOperator;
import br.com.cinescope.api.entity.MediaType;
import br.com.cinescope.api.entity.SortOption;
import br.com.cinescope.api.entity.VideoCategory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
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
        TmdbCatalogSearchService catalogSearchService = new TmdbCatalogSearchService(
                tmdbClient,
                new StreamingCatalogCountService(null)
        );
        NetflixStreamingService netflixService = new NetflixStreamingService(catalogSearchService);
        PrimeVideoStreamingService primeVideoService = new PrimeVideoStreamingService(catalogSearchService);
        DisneyPlusStreamingService disneyPlusService = new DisneyPlusStreamingService(catalogSearchService);
        MaxStreamingService maxService = new MaxStreamingService(catalogSearchService);
        StreamingSearchExecutor executor = new StreamingSearchExecutor(
                List.of(netflixService, primeVideoService, disneyPlusService, maxService)
        );
        searchService = new SearchService(executor);
    }

    @Test
    void shouldCompareAndRankStreamingsByHorrorCategoryWithPricingAndTmdbMetadata() {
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
                                                .build(),
                                        TmdbTitleItemDto.builder()
                                                .id(22L)
                                                .title("Prime Cult Classic")
                                                .voteAverage(8.6)
                                                .voteCount(400)
                                                .popularity(40.0)
                                                .releaseDate("1982-06-25")
                                                .posterPath("/prime-classic.jpg")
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

        ResultsResponse response = searchService.searchStreamings(
                SearchStreamingsRequest.of(List.of(VideoCategory.HORROR), SearchRegion.BR, MediaType.ALL).toParams()
        );

        assertEquals("Amazon Prime Video", response.bestStreaming());
        assertEquals("OR", response.operator());
        assertEquals("POPULARIDADE", response.sortBy());
        assertNull(response.yearFrom());
        assertNull(response.yearTo());
        assertEquals(4, response.results().size());

        ItemResponse prime = response.results().get(0);
        assertEquals("Amazon Prime Video", prime.streaming());
        assertEquals(450, prime.totalTitles());
        assertEquals(new BigDecimal("19.90"), prime.referenceMonthlyPrice());
        assertEquals(new BigDecimal("0.0442"), prime.pricePerTitle());
        assertNotNull(prime.bestRatedHighlight());
        assertEquals(22L, prime.bestRatedHighlight().tmdbId());
        assertEquals("https://www.themoviedb.org/movie/22", prime.bestRatedHighlight().tmdbUrl());
        assertEquals(2L, prime.highlights().get(0).tmdbId());
        assertEquals("https://www.themoviedb.org/movie/2", prime.highlights().get(0).tmdbUrl());

        ItemResponse netflix = response.results().get(1);
        assertEquals("Netflix", netflix.streaming());
        assertEquals(320, netflix.totalTitles());
        assertEquals(new BigDecimal("51.90"), netflix.referenceMonthlyPrice());

        ItemResponse max = response.results().get(2);
        assertEquals("HBO Max", max.streaming());
        assertEquals(260, max.totalTitles());
        assertEquals(new BigDecimal("44.90"), max.referenceMonthlyPrice());

        ItemResponse disney = response.results().get(3);
        assertEquals("Disney+", disney.streaming());
        assertEquals(180, disney.totalTitles());
        assertEquals(new BigDecimal("49.90"), disney.referenceMonthlyPrice());

        // Horror has no native TV genre ID on TMDB; should not call /discover/tv with a movie genre ID
        verify(tmdbClient, never()).discoverTv(any());

        ArgumentCaptor<TmdbDiscoverQueryParams> captor = ArgumentCaptor.forClass(TmdbDiscoverQueryParams.class);
        verify(tmdbClient, times(4)).discoverMovies(captor.capture());
        assertTrue(captor.getAllValues().stream().allMatch(p -> "flatrate".equals(p.getWith_watch_monetization_types())));
        assertTrue(captor.getAllValues().stream().allMatch(p -> "27".equals(p.getWith_genres())));
        assertTrue(captor.getAllValues().stream().allMatch(p -> "popularity.desc".equals(p.getSort_by())));
        assertTrue(captor.getAllValues().stream().allMatch(p -> p.getVoteCountGte() == null));
    }

    @Test
    void shouldSumMoviesAndSeriesWhenCategorySupportsBoth() {
        when(tmdbClient.discoverMovies(any())).thenReturn(
                TmdbDiscoverResponse.builder().totalResults(100).results(List.of()).build()
        );
        when(tmdbClient.discoverTv(any())).thenReturn(
                TmdbDiscoverResponse.builder().totalResults(50).results(List.of()).build()
        );

        ResultsResponse response = searchService.searchStreamings(
                SearchStreamingsRequest.of(
                        List.of(VideoCategory.DOCUMENTARY, VideoCategory.ACTION), SearchRegion.BR, MediaType.ALL
                ).toParams()
        );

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

        ResultsResponse response = searchService.searchStreamings(
                SearchStreamingsRequest.of(
                        List.of(VideoCategory.SCIENCE_FICTION, VideoCategory.HORROR),
                        SearchRegion.BR,
                        MediaType.ALL,
                        CategoryOperator.OR
                ).toParams()
        );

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

        ResultsResponse response = searchService.searchStreamings(
                SearchStreamingsRequest.of(
                        List.of(VideoCategory.SCIENCE_FICTION, VideoCategory.HORROR),
                        SearchRegion.BR,
                        MediaType.ALL,
                        CategoryOperator.AND
                ).toParams()
        );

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

        ResultsResponse response = searchService.searchStreamings(
                SearchStreamingsRequest.of(
                        List.of(VideoCategory.ACTION, VideoCategory.DRAMA),
                        SearchRegion.BR,
                        MediaType.ALL,
                        CategoryOperator.AND
                ).toParams()
        );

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
    void shouldApplySortByNotaWithVoteFloorAndYearRangeFiltersAndDecoupledTotalTitles() {
        when(tmdbClient.discoverMovies(any())).thenAnswer(invocation -> {
            TmdbDiscoverQueryParams params = invocation.getArgument(0);
            if (Integer.valueOf(150).equals(params.getVoteCountGte())) {
                return TmdbDiscoverResponse.builder()
                        .totalResults(36)
                        .results(List.of(
                                TmdbTitleItemDto.builder()
                                        .id(501L)
                                        .title("80s Masterpiece")
                                        .voteAverage(8.9)
                                        .voteCount(500)
                                        .popularity(50.0)
                                        .releaseDate("1985-07-03")
                                        .build()
                        ))
                        .build();
            }
            return TmdbDiscoverResponse.builder()
                    .totalResults(61)
                    .results(List.of(
                            TmdbTitleItemDto.builder()
                                    .id(999L)
                                    .title("Obscure 1-Vote Movie")
                                    .voteAverage(10.0)
                                    .voteCount(1)
                                    .popularity(99.0)
                                    .releaseDate("1984-01-01")
                                    .build()
                    ))
                    .build();
        });
        when(tmdbClient.discoverTv(any())).thenAnswer(invocation -> {
            TmdbDiscoverQueryParams params = invocation.getArgument(0);
            if (Integer.valueOf(150).equals(params.getVoteCountGte())) {
                return TmdbDiscoverResponse.builder().totalResults(5).results(List.of()).build();
            }
            return TmdbDiscoverResponse.builder().totalResults(12).results(List.of()).build();
        });

        ResultsResponse response = searchService.searchStreamings(
                SearchStreamingsRequest.of(
                        List.of(VideoCategory.ACTION),
                        SearchRegion.BR,
                        MediaType.ALL,
                        CategoryOperator.OR,
                        SortOption.NOTA,
                        1980,
                        1989
                ).toParams()
        );

        assertEquals("NOTA", response.sortBy());
        assertEquals(1980, response.yearFrom());
        assertEquals(1989, response.yearTo());

        // totalTitles and pricePerTitle must use the unfiltered catalog count (61 + 12 = 73), not the filtered count (36 + 5 = 41)
        ItemResponse first = response.results().get(0);
        assertEquals(73, first.totalTitles());
        assertEquals(new BigDecimal("0.2726"), response.results().stream()
                .filter(item -> "Amazon Prime Video".equals(item.streaming()))
                .findFirst()
                .orElseThrow()
                .pricePerTitle());
        // Highlights and average rating must come only from the vote_count.gte=150 query
        assertEquals(1, first.highlights().size());
        assertEquals("80s Masterpiece", first.highlights().get(0).title());
        assertEquals(8.9, first.averageTopTitlesRating());

        ArgumentCaptor<TmdbDiscoverQueryParams> movieCaptor = ArgumentCaptor.forClass(TmdbDiscoverQueryParams.class);
        verify(tmdbClient, times(8)).discoverMovies(movieCaptor.capture());
        List<TmdbDiscoverQueryParams> notaMovieQueries = movieCaptor.getAllValues().stream()
                .filter(p -> "vote_average.desc".equals(p.getSort_by()))
                .toList();
        List<TmdbDiscoverQueryParams> baseMovieQueries = movieCaptor.getAllValues().stream()
                .filter(p -> "popularity.desc".equals(p.getSort_by()))
                .toList();
        assertEquals(4, notaMovieQueries.size());
        assertEquals(4, baseMovieQueries.size());
        assertTrue(notaMovieQueries.stream().allMatch(p -> Integer.valueOf(150).equals(p.getVoteCountGte())));
        assertTrue(baseMovieQueries.stream().allMatch(p -> p.getVoteCountGte() == null));
        assertTrue(movieCaptor.getAllValues().stream().allMatch(p -> "1980-01-01".equals(p.getPrimaryReleaseDateGte())));
        assertTrue(movieCaptor.getAllValues().stream().allMatch(p -> "1989-12-31".equals(p.getPrimaryReleaseDateLte())));

        ArgumentCaptor<TmdbDiscoverQueryParams> tvCaptor = ArgumentCaptor.forClass(TmdbDiscoverQueryParams.class);
        verify(tmdbClient, times(8)).discoverTv(tvCaptor.capture());
        List<TmdbDiscoverQueryParams> notaTvQueries = tvCaptor.getAllValues().stream()
                .filter(p -> "vote_average.desc".equals(p.getSort_by()))
                .toList();
        List<TmdbDiscoverQueryParams> baseTvQueries = tvCaptor.getAllValues().stream()
                .filter(p -> "popularity.desc".equals(p.getSort_by()))
                .toList();
        assertEquals(4, notaTvQueries.size());
        assertEquals(4, baseTvQueries.size());
        assertTrue(notaTvQueries.stream().allMatch(p -> Integer.valueOf(150).equals(p.getVoteCountGte())));
        assertTrue(baseTvQueries.stream().allMatch(p -> p.getVoteCountGte() == null));
        assertTrue(tvCaptor.getAllValues().stream().allMatch(p -> "1980-01-01".equals(p.getFirstAirDateGte())));
        assertTrue(tvCaptor.getAllValues().stream().allMatch(p -> "1989-12-31".equals(p.getFirstAirDateLte())));
    }

    @Test
    void shouldApplyDefault150VoteFloorForNotaWithoutYearRangeFilters() {
        when(tmdbClient.discoverMovies(any())).thenAnswer(invocation -> {
            TmdbDiscoverQueryParams params = invocation.getArgument(0);
            int total = Integer.valueOf(150).equals(params.getVoteCountGte()) ? 522 : 918;
            return TmdbDiscoverResponse.builder().totalResults(total).results(List.of()).build();
        });
        when(tmdbClient.discoverTv(any())).thenAnswer(invocation -> {
            TmdbDiscoverQueryParams params = invocation.getArgument(0);
            int total = Integer.valueOf(150).equals(params.getVoteCountGte()) ? 40 : 100;
            return TmdbDiscoverResponse.builder().totalResults(total).results(List.of()).build();
        });

        ResultsResponse response = searchService.searchStreamings(
                SearchStreamingsRequest.of(
                        List.of(VideoCategory.ACTION),
                        SearchRegion.BR,
                        MediaType.ALL,
                        CategoryOperator.OR,
                        SortOption.NOTA,
                        null,
                        null
                ).toParams()
        );

        assertEquals("NOTA", response.sortBy());
        assertNull(response.yearFrom());
        assertNull(response.yearTo());
        assertTrue(response.results().stream().allMatch(item -> item.totalTitles() == 1018));

        ArgumentCaptor<TmdbDiscoverQueryParams> movieCaptor = ArgumentCaptor.forClass(TmdbDiscoverQueryParams.class);
        verify(tmdbClient, times(8)).discoverMovies(movieCaptor.capture());
        assertEquals(4, movieCaptor.getAllValues().stream()
                .filter(p -> "vote_average.desc".equals(p.getSort_by()) && Integer.valueOf(150).equals(p.getVoteCountGte()))
                .count());
        assertEquals(4, movieCaptor.getAllValues().stream()
                .filter(p -> "popularity.desc".equals(p.getSort_by()) && p.getVoteCountGte() == null)
                .count());
        assertTrue(movieCaptor.getAllValues().stream().allMatch(p -> p.getPrimaryReleaseDateGte() == null));
        assertTrue(movieCaptor.getAllValues().stream().allMatch(p -> p.getPrimaryReleaseDateLte() == null));

        ArgumentCaptor<TmdbDiscoverQueryParams> tvCaptor = ArgumentCaptor.forClass(TmdbDiscoverQueryParams.class);
        verify(tmdbClient, times(8)).discoverTv(tvCaptor.capture());
        assertEquals(4, tvCaptor.getAllValues().stream()
                .filter(p -> "vote_average.desc".equals(p.getSort_by()) && Integer.valueOf(150).equals(p.getVoteCountGte()))
                .count());
        assertEquals(4, tvCaptor.getAllValues().stream()
                .filter(p -> "popularity.desc".equals(p.getSort_by()) && p.getVoteCountGte() == null)
                .count());
        assertTrue(tvCaptor.getAllValues().stream().allMatch(p -> p.getFirstAirDateGte() == null));
        assertTrue(tvCaptor.getAllValues().stream().allMatch(p -> p.getFirstAirDateLte() == null));
    }

    @Test
    void shouldApplyRecentesWithoutVoteFloorAndExcludeZeroVoteTitlesFromAverageRating() {
        when(tmdbClient.discoverMovies(any())).thenReturn(
                TmdbDiscoverResponse.builder()
                        .totalResults(10)
                        .results(List.of(
                                TmdbTitleItemDto.builder()
                                        .id(100L)
                                        .title("Movie 2024")
                                        .voteAverage(7.0)
                                        .voteCount(50)
                                        .popularity(80.0)
                                        .releaseDate("2024-03-01")
                                        .build(),
                                TmdbTitleItemDto.builder()
                                        .id(101L)
                                        .title("Brand New Unrated Movie")
                                        .voteAverage(0.0)
                                        .voteCount(0)
                                        .popularity(10.0)
                                        .releaseDate("2026-01-10")
                                        .build()
                        ))
                        .build()
        );
        when(tmdbClient.discoverTv(any())).thenReturn(
                TmdbDiscoverResponse.builder()
                        .totalResults(10)
                        .results(List.of(
                                TmdbTitleItemDto.builder()
                                        .id(200L)
                                        .name("Series 2025")
                                        .voteAverage(8.1)
                                        .voteCount(90)
                                        .popularity(40.0)
                                        .firstAirDate("2025-02-15")
                                        .build()
                        ))
                        .build()
        );

        ResultsResponse response = searchService.searchStreamings(
                SearchStreamingsRequest.of(
                        List.of(VideoCategory.ACTION),
                        SearchRegion.BR,
                        MediaType.ALL,
                        CategoryOperator.OR,
                        SortOption.RECENTES,
                        2020,
                        null
                ).toParams()
        );

        assertEquals("RECENTES", response.sortBy());
        assertEquals(2020, response.yearFrom());
        assertNull(response.yearTo());

        ItemResponse firstStreaming = response.results().get(0);
        assertEquals(20, firstStreaming.totalTitles());
        assertEquals("Brand New Unrated Movie", firstStreaming.highlights().get(0).title());
        assertEquals("Series 2025", firstStreaming.highlights().get(1).title());
        assertEquals("https://www.themoviedb.org/tv/200", firstStreaming.highlights().get(1).tmdbUrl());
        assertEquals("Movie 2024", firstStreaming.highlights().get(2).title());
        assertEquals("https://www.themoviedb.org/movie/100", firstStreaming.highlights().get(2).tmdbUrl());
        // (7.0 + 8.1) / 2 = 7.55 -> Brand New Unrated Movie (0.0 / 0 votes) must NOT lower the average
        assertEquals(7.55, firstStreaming.averageTopTitlesRating());

        ArgumentCaptor<TmdbDiscoverQueryParams> movieCaptor = ArgumentCaptor.forClass(TmdbDiscoverQueryParams.class);
        verify(tmdbClient, times(4)).discoverMovies(movieCaptor.capture());
        assertTrue(movieCaptor.getAllValues().stream().allMatch(p -> "primary_release_date.desc".equals(p.getSort_by())));
        assertTrue(movieCaptor.getAllValues().stream().allMatch(p -> p.getVoteCountGte() == null));
        assertTrue(movieCaptor.getAllValues().stream().allMatch(p -> "2020-01-01".equals(p.getPrimaryReleaseDateGte())));
        assertTrue(movieCaptor.getAllValues().stream().allMatch(p -> p.getPrimaryReleaseDateLte() == null));

        ArgumentCaptor<TmdbDiscoverQueryParams> tvCaptor = ArgumentCaptor.forClass(TmdbDiscoverQueryParams.class);
        verify(tmdbClient, times(4)).discoverTv(tvCaptor.capture());
        assertTrue(tvCaptor.getAllValues().stream().allMatch(p -> "first_air_date.desc".equals(p.getSort_by())));
        assertTrue(tvCaptor.getAllValues().stream().allMatch(p -> p.getVoteCountGte() == null));
        assertTrue(tvCaptor.getAllValues().stream().allMatch(p -> "2020-01-01".equals(p.getFirstAirDateGte())));
        assertTrue(tvCaptor.getAllValues().stream().allMatch(p -> p.getFirstAirDateLte() == null));
    }

    @Test
    void shouldNormalizeAndSortCategoriesRegardlessOfInputOrderOrDuplicates() {
        when(tmdbClient.discoverMovies(any())).thenReturn(
                TmdbDiscoverResponse.builder().totalResults(100).results(List.of()).build()
        );

        ResultsResponse reverseOrder = searchService.searchStreamings(
                SearchStreamingsRequest.of(List.of(VideoCategory.THRILLER, VideoCategory.HORROR), SearchRegion.BR, MediaType.ALL).toParams()
        );
        ResultsResponse normalOrderWithDuplicate = searchService.searchStreamings(
                SearchStreamingsRequest.of(
                        List.of(VideoCategory.HORROR, VideoCategory.THRILLER, VideoCategory.HORROR), SearchRegion.BR, MediaType.ALL
                ).toParams()
        );

        assertEquals(List.of("Terror", "Suspense"), reverseOrder.categories());
        assertEquals(reverseOrder.categories(), normalOrderWithDuplicate.categories());
        assertEquals("ALL", reverseOrder.mediaType());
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

        ResultsResponse response = searchService.searchStreamings(
                SearchStreamingsRequest.of(List.of(VideoCategory.HORROR), SearchRegion.BR, MediaType.MOVIE).toParams()
        );

        assertEquals("Amazon Prime Video", response.bestStreaming());
        ItemResponse first = response.results().get(0);
        ItemResponse last = response.results().get(3);
        assertNull(first.error());
        assertEquals("Netflix", last.streaming());
        assertEquals("Simulated timeout", last.error());
    }

    @Test
    void shouldBreakTotalTitlesTieUsingLowestMonthlyPriceAndRoundHighlightRatingsToTwoDecimals() {
        when(tmdbClient.discoverMovies(any())).thenAnswer(invocation -> {
            TmdbDiscoverQueryParams params = invocation.getArgument(0);
            double rawVoteAverage = "8|1796".equals(params.getWith_watch_providers()) ? 8.956 : 7.124;
            return TmdbDiscoverResponse.builder()
                    .totalResults(100)
                    .results(List.of(
                            TmdbTitleItemDto.builder()
                                    .id(10L)
                                    .title("Sample Movie")
                                    .voteAverage(rawVoteAverage)
                                    .voteCount(300)
                                    .popularity(70.0)
                                    .build()
                    ))
                    .build();
        });

        ResultsResponse response = searchService.searchStreamings(
                SearchStreamingsRequest.of(List.of(VideoCategory.HORROR), SearchRegion.BR, MediaType.MOVIE).toParams()
        );

        // All tied at 100 titles -> ranked strictly by lowest monthly price:
        // Prime Video (19.90) < HBO Max (44.90) < Disney+ (49.90) < Netflix (51.90)
        assertEquals("Amazon Prime Video", response.bestStreaming());
        assertEquals(
                List.of("Amazon Prime Video", "HBO Max", "Disney+", "Netflix"),
                response.results().stream().map(ItemResponse::streaming).toList()
        );
        assertEquals(7.12, response.results().get(0).highlights().get(0).averageRating());
        assertEquals(8.96, response.results().get(3).highlights().get(0).averageRating());
    }
}
