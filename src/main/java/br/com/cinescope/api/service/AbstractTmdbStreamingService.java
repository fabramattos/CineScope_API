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
import br.com.cinescope.api.entity.StreamingPlatform;
import br.com.cinescope.api.entity.VideoCategory;
import br.com.cinescope.api.infra.log.Logs;
import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public abstract class AbstractTmdbStreamingService implements VideoStreamingCommand {

    private static final String TMDB_IMAGE_BASE_URL = "https://image.tmdb.org/t/p/w500";
    private static final int MAX_HIGHLIGHTS = 5;

    private final TmdbClient tmdbClient;

    @Override
    public ItemResponse searchByCategories(SearchRequestParams requestParams) {
        StreamingPlatform platform = getPlatform();
        Logs.info("ENTRY: %s/searchByCategories".formatted(getClass().getSimpleName()), requestParams.getId());

        List<String> categoryNames = requestParams.getCategories().stream()
                .map(VideoCategory::getDisplayName)
                .toList();

        try {
            String language = resolveLanguage(requestParams.getRegion());
            int totalTitles = 0;
            List<TitleHighlightResponse> accumulatedHighlights = new ArrayList<>();

            if (shouldQueryMovies(requestParams.getMediaType())) {
                String movieGenres = buildMovieGenres(requestParams.getCategories(), requestParams.getOperator());
                if (!movieGenres.isBlank()) {
                    TmdbDiscoverResponse moviesResponse = tmdbClient.discoverMovies(
                            buildQuery(platform, requestParams.getRegion(), movieGenres, language)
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
                            buildQuery(platform, requestParams.getRegion(), tvGenres, language)
                    );
                    if (tvResponse != null) {
                        totalTitles += safeInt(tvResponse.getTotalResults());
                        accumulatedHighlights.addAll(mapHighlights(tvResponse.getResults(), MediaType.SERIES.name()));
                    }
                }
            }

            List<TitleHighlightResponse> topHighlights = accumulatedHighlights.stream()
                    .sorted(Comparator.comparing(
                            TitleHighlightResponse::popularity,
                            Comparator.nullsLast(Comparator.reverseOrder())
                    ))
                    .limit(MAX_HIGHLIGHTS)
                    .toList();

            Double averageRating = calculateAverageRating(accumulatedHighlights);

            return ItemResponse.builder()
                    .streaming(platform.getName())
                    .monetizationModel(platform.getMonetizationModel())
                    .queriedCategories(categoryNames)
                    .totalTitles(totalTitles)
                    .averageTopTitlesRating(averageRating)
                    .referenceMonthlyPrice(platform.getReferenceMonthlyPrice())
                    .highlights(topHighlights)
                    .build();

        } catch (Exception ex) {
            Logs.error(platform.getName(), requestParams.getId(), "Failed to query catalog on TMDB", ex);
            return ItemResponse.builder()
                    .streaming(platform.getName())
                    .monetizationModel(platform.getMonetizationModel())
                    .queriedCategories(categoryNames)
                    .error(ex.getMessage())
                    .build();
        }
    }

    private TmdbDiscoverQueryParams buildQuery(
            StreamingPlatform platform,
            SearchRegion region,
            String genreIds,
            String language
    ) {
        return TmdbDiscoverQueryParams.builder()
                .watch_region(region.getValue())
                .with_watch_providers(platform.getTmdbProviderIds())
                .with_watch_monetization_types(platform.getMonetizationModel())
                .with_genres(genreIds)
                .sort_by("popularity.desc")
                .language(language)
                .page(1)
                .include_adult(false)
                .build();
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

        return items.stream()
                .map(item -> {
                    String title = MediaType.MOVIE.name().equals(type) ? item.getTitle() : item.getName();
                    String releaseDate = MediaType.MOVIE.name().equals(type) ? item.getReleaseDate() : item.getFirstAirDate();
                    String posterUrl = (item.getPosterPath() != null && !item.getPosterPath().isBlank())
                            ? TMDB_IMAGE_BASE_URL + item.getPosterPath()
                            : null;

                    return TitleHighlightResponse.builder()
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
