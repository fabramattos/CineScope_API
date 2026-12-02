package br.com.cinescope.api.service;

import br.com.cinescope.api.client.api.TmdbClient;
import br.com.cinescope.api.client.dto.tmdb.TmdbDiscoverQueryParams;
import br.com.cinescope.api.client.dto.tmdb.TmdbDiscoverResponse;
import br.com.cinescope.api.client.dto.tmdb.TmdbTitleItemDto;
import br.com.cinescope.api.dto.request.SearchRegion;
import br.com.cinescope.api.dto.request.SearchRequestParams;
import br.com.cinescope.api.dto.response.ItemResponse;
import br.com.cinescope.api.dto.response.TitleHighlightResponse;
import br.com.cinescope.api.entity.CategoryOperator;
import br.com.cinescope.api.entity.MediaType;
import br.com.cinescope.api.entity.SortOption;
import br.com.cinescope.api.entity.StreamingPlatform;
import br.com.cinescope.api.entity.VideoCategory;
import br.com.cinescope.api.infra.log.Logs;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executors;
import java.util.function.Function;
import java.util.stream.Collectors;

public abstract class AbstractTmdbStreamingService implements VideoStreamingCommand {

    private static final String TMDB_IMAGE_BASE_URL = "https://image.tmdb.org/t/p/w500";
    private static final String TMDB_WEB_BASE_URL = "https://www.themoviedb.org";
    private static final int MAX_HIGHLIGHTS = 5;

    private final TmdbClient tmdbClient;
    private final StreamingCatalogCountService catalogCountService;

    protected AbstractTmdbStreamingService(TmdbClient tmdbClient) {
        this(tmdbClient, new StreamingCatalogCountService(null));
    }

    protected AbstractTmdbStreamingService(TmdbClient tmdbClient, StreamingCatalogCountService catalogCountService) {
        this.tmdbClient = tmdbClient;
        this.catalogCountService = catalogCountService;
    }

    @Override
    public ItemResponse searchByCategories(SearchRequestParams requestParams) {
        StreamingPlatform platform = getPlatform();
        Logs.info("ENTRY: %s/searchByCategories".formatted(getClass().getSimpleName()), requestParams.getId());

        List<String> categoryNames = requestParams.getCategories().stream()
                .map(VideoCategory::getDisplayName)
                .toList();

        try {
            String language = resolveLanguage(requestParams.getRegion());
            boolean decoupleBaseCount = requestParams.getSortBy().getMinVoteCount() != null;

            int totalTitles;
            List<TitleHighlightResponse> accumulatedHighlights;

            if (!decoupleBaseCount) {
                CatalogQueryResult queryResult = fetchCatalog(
                        platform,
                        requestParams,
                        language,
                        requestParams.getSortBy(),
                        requestParams.getSortBy().getMinVoteCount()
                );
                totalTitles = queryResult.totalTitles();
                accumulatedHighlights = queryResult.highlights();
                catalogCountService.cacheTotalCount(platform, requestParams, totalTitles);
            } else {
                Optional<Integer> cachedTotal = catalogCountService.findCachedTotalCount(platform, requestParams);
                if (cachedTotal.isPresent()) {
                    CatalogQueryResult highlightsResult = fetchCatalog(
                            platform,
                            requestParams,
                            language,
                            requestParams.getSortBy(),
                            requestParams.getSortBy().getMinVoteCount()
                    );
                    totalTitles = cachedTotal.get();
                    accumulatedHighlights = highlightsResult.highlights();
                } else {
                    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
                        CompletableFuture<CatalogQueryResult> highlightsFuture = CompletableFuture.supplyAsync(
                                () -> fetchCatalog(
                                        platform,
                                        requestParams,
                                        language,
                                        requestParams.getSortBy(),
                                        requestParams.getSortBy().getMinVoteCount()
                                ),
                                executor
                        );
                        CompletableFuture<Integer> baseCountFuture = CompletableFuture.supplyAsync(
                                () -> fetchCatalog(
                                        platform,
                                        requestParams,
                                        language,
                                        SortOption.POPULARIDADE,
                                        null
                                ).totalTitles(),
                                executor
                        );

                        accumulatedHighlights = highlightsFuture.join().highlights();
                        totalTitles = baseCountFuture.join();
                        catalogCountService.cacheTotalCount(platform, requestParams, totalTitles);
                    }
                }
            }

            List<TitleHighlightResponse> topHighlights = accumulatedHighlights.stream()
                    .sorted(buildHighlightComparator(requestParams.getSortBy()))
                    .limit(MAX_HIGHLIGHTS)
                    .toList();

            Double averageRating = calculateAverageRating(accumulatedHighlights);
            BigDecimal referencePrice = platform.getReferenceMonthlyPrice();
            BigDecimal pricePerTitle = calculatePricePerTitle(referencePrice, totalTitles);

            TitleHighlightResponse bestRatedHighlight = findBestRatedHighlight(
                    accumulatedHighlights,
                    SortOption.NOTA.getMinVoteCount()
            );

            return ItemResponse.builder()
                    .streaming(platform.getName())
                    .monetizationModel(platform.getMonetizationModel())
                    .queriedCategories(categoryNames)
                    .totalTitles(totalTitles)
                    .averageTopTitlesRating(averageRating)
                    .referenceMonthlyPrice(referencePrice)
                    .pricePerTitle(pricePerTitle)
                    .bestRatedHighlight(bestRatedHighlight)
                    .highlights(topHighlights)
                    .build();

        } catch (Exception ex) {
            Throwable root = unwrapCompletionException(ex);
            Logs.error(platform.getName(), requestParams.getId(), "Failed to query catalog on TMDB", root);
            return ItemResponse.builder()
                    .streaming(platform.getName())
                    .monetizationModel(platform.getMonetizationModel())
                    .queriedCategories(categoryNames)
                    .referenceMonthlyPrice(platform.getReferenceMonthlyPrice())
                    .error(root.getMessage())
                    .build();
        }
    }

    private CatalogQueryResult fetchCatalog(
            StreamingPlatform platform,
            SearchRequestParams requestParams,
            String language,
            SortOption sortOption,
            Integer minVoteCount
    ) {
        int totalTitles = 0;
        List<TitleHighlightResponse> accumulatedHighlights = new ArrayList<>();

        if (shouldQueryMovies(requestParams.getMediaType())) {
            String movieGenres = buildMovieGenres(requestParams.getCategories(), requestParams.getOperator());
            if (!movieGenres.isBlank()) {
                TmdbDiscoverResponse moviesResponse = tmdbClient.discoverMovies(
                        buildMovieQuery(platform, requestParams, movieGenres, language, sortOption, minVoteCount)
                );
                if (moviesResponse != null) {
                    totalTitles += safeInt(moviesResponse.getTotalResults());
                    accumulatedHighlights.addAll(mapHighlights(moviesResponse.getResults(), MediaType.MOVIE.name()));
                }
            }
        }

        if (shouldQuerySeries(requestParams.getMediaType())) {
            String tvGenres = buildTvGenres(requestParams.getCategories(), requestParams.getOperator());
            if (!tvGenres.isBlank()) {
                TmdbDiscoverResponse tvResponse = tmdbClient.discoverTv(
                        buildTvQuery(platform, requestParams, tvGenres, language, sortOption, minVoteCount)
                );
                if (tvResponse != null) {
                    totalTitles += safeInt(tvResponse.getTotalResults());
                    accumulatedHighlights.addAll(mapHighlights(tvResponse.getResults(), MediaType.SERIES.name()));
                }
            }
        }

        return new CatalogQueryResult(totalTitles, accumulatedHighlights);
    }

    private Throwable unwrapCompletionException(Throwable throwable) {
        if (throwable instanceof CompletionException && throwable.getCause() != null) {
            return throwable.getCause();
        }
        return throwable;
    }

    private record CatalogQueryResult(int totalTitles, List<TitleHighlightResponse> highlights) {
    }

    private TmdbDiscoverQueryParams buildMovieQuery(
            StreamingPlatform platform,
            SearchRequestParams requestParams,
            String genreIds,
            String language,
            SortOption sortOption,
            Integer minVoteCount
    ) {
        return TmdbDiscoverQueryParams.builder()
                .watch_region(requestParams.getRegion().getValue())
                .with_watch_providers(platform.getTmdbProviderIds())
                .with_watch_monetization_types(platform.getMonetizationModel())
                .with_genres(genreIds)
                .sort_by(sortOption.getMovieSortBy())
                .voteCountGte(minVoteCount)
                .primaryReleaseDateGte(formatStartDate(requestParams.getYearFrom()))
                .primaryReleaseDateLte(formatEndDate(requestParams.getYearTo()))
                .language(language)
                .page(1)
                .include_adult(false)
                .build();
    }

    private TmdbDiscoverQueryParams buildTvQuery(
            StreamingPlatform platform,
            SearchRequestParams requestParams,
            String genreIds,
            String language,
            SortOption sortOption,
            Integer minVoteCount
    ) {
        return TmdbDiscoverQueryParams.builder()
                .watch_region(requestParams.getRegion().getValue())
                .with_watch_providers(platform.getTmdbProviderIds())
                .with_watch_monetization_types(platform.getMonetizationModel())
                .with_genres(genreIds)
                .sort_by(sortOption.getTvSortBy())
                .voteCountGte(minVoteCount)
                .firstAirDateGte(formatStartDate(requestParams.getYearFrom()))
                .firstAirDateLte(formatEndDate(requestParams.getYearTo()))
                .language(language)
                .page(1)
                .include_adult(false)
                .build();
    }

    private String formatStartDate(Integer yearFrom) {
        return yearFrom != null ? "%d-01-01".formatted(yearFrom) : null;
    }

    private String formatEndDate(Integer yearTo) {
        return yearTo != null ? "%d-12-31".formatted(yearTo) : null;
    }

    private Comparator<TitleHighlightResponse> buildHighlightComparator(SortOption sortBy) {
        return switch (sortBy) {
            case NOTA -> Comparator
                    .comparing(TitleHighlightResponse::averageRating, Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(TitleHighlightResponse::totalVotes, Comparator.nullsLast(Comparator.reverseOrder()));
            case VOTOS -> Comparator
                    .comparing(TitleHighlightResponse::totalVotes, Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(TitleHighlightResponse::averageRating, Comparator.nullsLast(Comparator.reverseOrder()));
            case RECENTES -> Comparator
                    .comparing(
                            (TitleHighlightResponse title) -> (title.releaseDate() == null || title.releaseDate().isBlank())
                                    ? null
                                    : title.releaseDate(),
                            Comparator.nullsLast(Comparator.reverseOrder())
                    )
                    .thenComparing(TitleHighlightResponse::popularity, Comparator.nullsLast(Comparator.reverseOrder()));
            case POPULARIDADE -> Comparator
                    .comparing(TitleHighlightResponse::popularity, Comparator.nullsLast(Comparator.reverseOrder()));
        };
    }

    private boolean shouldQueryMovies(MediaType mediaType) {
        return mediaType == MediaType.MOVIE || mediaType == MediaType.ALL;
    }

    private boolean shouldQuerySeries(MediaType mediaType) {
        return mediaType == MediaType.SERIES || mediaType == MediaType.ALL;
    }

    private String buildMovieGenres(List<VideoCategory> categories, CategoryOperator operator) {
        return buildGenres(categories, operator, VideoCategory::getTmdbMovieGenreId);
    }

    private String buildTvGenres(List<VideoCategory> categories, CategoryOperator operator) {
        return buildGenres(categories, operator, VideoCategory::getTmdbTvGenreId);
    }

    private String buildGenres(
            List<VideoCategory> categories,
            CategoryOperator operator,
            Function<VideoCategory, Integer> genreIdExtractor
    ) {
        if (operator == CategoryOperator.AND
                && categories.stream().map(genreIdExtractor).anyMatch(Objects::isNull)) {
            return "";
        }

        return categories.stream()
                .map(genreIdExtractor)
                .filter(Objects::nonNull)
                .distinct()
                .map(String::valueOf)
                .collect(Collectors.joining(operator.getTmdbSeparator()));
    }

    private String resolveLanguage(SearchRegion region) {
        return region == SearchRegion.BR ? "pt-BR" : "en-US";
    }

    private List<TitleHighlightResponse> mapHighlights(List<TmdbTitleItemDto> items, String type) {
        if (items == null || items.isEmpty()) {
            return List.of();
        }

        boolean isMovie = MediaType.MOVIE.name().equals(type);

        return items.stream()
                .map(item -> {
                    Long tmdbId = item.getId();
                    String tmdbUrl = tmdbId != null
                            ? "%s/%s/%d".formatted(TMDB_WEB_BASE_URL, isMovie ? "movie" : "tv", tmdbId)
                            : null;
                    String title = isMovie ? item.getTitle() : item.getName();
                    String releaseDate = isMovie ? item.getReleaseDate() : item.getFirstAirDate();
                    String posterUrl = (item.getPosterPath() != null && !item.getPosterPath().isBlank())
                            ? TMDB_IMAGE_BASE_URL + item.getPosterPath()
                            : null;

                    return TitleHighlightResponse.builder()
                            .tmdbId(tmdbId)
                            .tmdbUrl(tmdbUrl)
                            .title(title)
                            .type(type)
                            .averageRating(item.getVoteAverage())
                            .totalVotes(item.getVoteCount())
                            .popularity(item.getPopularity())
                            .releaseDate(releaseDate)
                            .posterUrl(posterUrl)
                            .build();
                })
                .toList();
    }

    private TitleHighlightResponse findBestRatedHighlight(
            List<TitleHighlightResponse> titles,
            int preferredMinVotes
    ) {
        if (titles == null || titles.isEmpty()) {
            return null;
        }

        Comparator<TitleHighlightResponse> ratingComparator = Comparator
                .comparing(TitleHighlightResponse::averageRating, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(TitleHighlightResponse::totalVotes, Comparator.nullsLast(Comparator.reverseOrder()));

        return titles.stream()
                .filter(title -> title.totalVotes() != null && title.totalVotes() >= preferredMinVotes)
                .filter(title -> title.averageRating() != null && title.averageRating() > 0.0)
                .sorted(ratingComparator)
                .findFirst()
                .orElseGet(() -> titles.stream()
                        .filter(title -> title.totalVotes() != null && title.totalVotes() > 0)
                        .filter(title -> title.averageRating() != null && title.averageRating() > 0.0)
                        .sorted(ratingComparator)
                        .findFirst()
                        .orElse(null));
    }

    private BigDecimal calculatePricePerTitle(BigDecimal referencePrice, int totalTitles) {
        if (referencePrice == null || totalTitles <= 0) {
            return null;
        }
        return referencePrice.divide(BigDecimal.valueOf(totalTitles), 4, RoundingMode.HALF_UP);
    }

    private Double calculateAverageRating(List<TitleHighlightResponse> titles) {
        double average = titles.stream()
                .filter(title -> title.totalVotes() != null && title.totalVotes() > 0)
                .map(TitleHighlightResponse::averageRating)
                .filter(rating -> rating != null && rating > 0.0)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0.0);

        return BigDecimal.valueOf(average)
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    private int safeInt(Integer value) {
        return value != null ? value : 0;
    }
}
