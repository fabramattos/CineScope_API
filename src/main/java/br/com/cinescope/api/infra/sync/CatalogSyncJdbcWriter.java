package br.com.cinescope.api.infra.sync;

import br.com.cinescope.api.client.dto.tmdb.TmdbTitleItemDto;
import br.com.cinescope.api.dto.request.SearchRegion;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class CatalogSyncJdbcWriter {

    private static final int MAX_TITLE_LENGTH = 300;
    private static final int MAX_POSTER_PATH_LENGTH = 255;
    private static final int BATCH_SIZE = 100;

    private static final String UPSERT_MOVIES_SQL = """
            INSERT INTO movies (
                tmdb_id, title_pt, title_en, original_title,
                release_date, release_year, poster_path,
                tmdb_rating, tmdb_votes, popularity, updated_at
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (tmdb_id) DO UPDATE SET
                title_pt       = COALESCE(EXCLUDED.title_pt, movies.title_pt),
                title_en       = COALESCE(EXCLUDED.title_en, movies.title_en),
                original_title = COALESCE(EXCLUDED.original_title, movies.original_title),
                release_date   = COALESCE(EXCLUDED.release_date, movies.release_date),
                release_year   = COALESCE(EXCLUDED.release_year, movies.release_year),
                poster_path    = COALESCE(EXCLUDED.poster_path, movies.poster_path),
                tmdb_rating    = EXCLUDED.tmdb_rating,
                tmdb_votes     = EXCLUDED.tmdb_votes,
                popularity     = EXCLUDED.popularity,
                updated_at     = EXCLUDED.updated_at
            """;

    private static final String UPSERT_SERIES_SQL = """
            INSERT INTO series (
                tmdb_id, title_pt, title_en, original_title,
                first_air_date, first_air_year, poster_path,
                tmdb_rating, tmdb_votes, popularity, updated_at
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (tmdb_id) DO UPDATE SET
                title_pt       = COALESCE(EXCLUDED.title_pt, series.title_pt),
                title_en       = COALESCE(EXCLUDED.title_en, series.title_en),
                original_title = COALESCE(EXCLUDED.original_title, series.original_title),
                first_air_date = COALESCE(EXCLUDED.first_air_date, series.first_air_date),
                first_air_year = COALESCE(EXCLUDED.first_air_year, series.first_air_year),
                poster_path    = COALESCE(EXCLUDED.poster_path, series.poster_path),
                tmdb_rating    = EXCLUDED.tmdb_rating,
                tmdb_votes     = EXCLUDED.tmdb_votes,
                popularity     = EXCLUDED.popularity,
                updated_at     = EXCLUDED.updated_at
            """;

    private static final String INSERT_MOVIE_CATEGORY_SQL = """
            INSERT INTO movie_categories (movie_id, category_id)
            VALUES (?, ?)
            ON CONFLICT (movie_id, category_id) DO NOTHING
            """;

    private static final String INSERT_SERIES_CATEGORY_SQL = """
            INSERT INTO series_categories (series_id, category_id)
            VALUES (?, ?)
            ON CONFLICT (series_id, category_id) DO NOTHING
            """;

    private static final String UPSERT_STREAMING_MOVIE_SQL = """
            INSERT INTO streaming_movies (platform_id, region, movie_id, last_synced_at)
            VALUES (?, ?, ?, ?)
            ON CONFLICT (platform_id, region, movie_id) DO UPDATE SET
                last_synced_at = EXCLUDED.last_synced_at
            """;

    private static final String UPSERT_STREAMING_SERIES_SQL = """
            INSERT INTO streaming_series (platform_id, region, series_id, last_synced_at)
            VALUES (?, ?, ?, ?)
            ON CONFLICT (platform_id, region, series_id) DO UPDATE SET
                last_synced_at = EXCLUDED.last_synced_at
            """;

    private static final String DELETE_STALE_STREAMING_MOVIES_SQL = """
            DELETE FROM streaming_movies
            WHERE platform_id = ? AND region = ? AND last_synced_at < ?
            """;

    private static final String DELETE_STALE_STREAMING_SERIES_SQL = """
            DELETE FROM streaming_series
            WHERE platform_id = ? AND region = ? AND last_synced_at < ?
            """;

    private final JdbcTemplate jdbcTemplate;

    @Transactional
    public int persistMoviePage(
            short platformId,
            SearchRegion region,
            List<TmdbTitleItemDto> rawItems,
            OffsetDateTime syncTimestamp,
            Map<Integer, List<Short>> movieGenreToCategoryIds
    ) {
        List<TmdbTitleItemDto> items = deduplicateItems(rawItems);
        if (items.isEmpty()) {
            return 0;
        }

        Timestamp timestamp = Timestamp.from(syncTimestamp.toInstant());
        boolean isBrazil = region == SearchRegion.BR;

        jdbcTemplate.batchUpdate(UPSERT_MOVIES_SQL, items, BATCH_SIZE, (ps, dto) -> {
            String localizedTitle = truncate(dto.getTitle(), MAX_TITLE_LENGTH);
            LocalDate releaseDate = parseLocalDate(dto.getReleaseDate());
            Short releaseYear = releaseDate != null ? (short) releaseDate.getYear() : null;

            ps.setLong(1, dto.getId());
            ps.setString(2, isBrazil ? localizedTitle : null);
            ps.setString(3, isBrazil ? null : localizedTitle);
            ps.setString(4, truncate(dto.getOriginalTitle(), MAX_TITLE_LENGTH));
            ps.setDate(5, releaseDate != null ? Date.valueOf(releaseDate) : null);
            ps.setObject(6, releaseYear);
            ps.setString(7, truncate(dto.getPosterPath(), MAX_POSTER_PATH_LENGTH));
            ps.setBigDecimal(8, normalizeRating(dto.getVoteAverage()));
            ps.setInt(9, safeVotes(dto.getVoteCount()));
            ps.setDouble(10, safePopularity(dto.getPopularity()));
            ps.setTimestamp(11, timestamp);
        });

        List<TitleCategoryPair> categoryPairs = buildCategoryPairs(items, movieGenreToCategoryIds);
        if (!categoryPairs.isEmpty()) {
            jdbcTemplate.batchUpdate(INSERT_MOVIE_CATEGORY_SQL, categoryPairs, BATCH_SIZE, (ps, pair) -> {
                ps.setLong(1, pair.titleId());
                ps.setShort(2, pair.categoryId());
            });
        }

        jdbcTemplate.batchUpdate(UPSERT_STREAMING_MOVIE_SQL, items, BATCH_SIZE, (ps, dto) -> {
            ps.setShort(1, platformId);
            ps.setString(2, region.getValue());
            ps.setLong(3, dto.getId());
            ps.setTimestamp(4, timestamp);
        });

        return items.size();
    }

    @Transactional
    public int persistSeriesPage(
            short platformId,
            SearchRegion region,
            List<TmdbTitleItemDto> rawItems,
            OffsetDateTime syncTimestamp,
            Map<Integer, List<Short>> tvGenreToCategoryIds
    ) {
        List<TmdbTitleItemDto> items = deduplicateItems(rawItems);
        if (items.isEmpty()) {
            return 0;
        }

        Timestamp timestamp = Timestamp.from(syncTimestamp.toInstant());
        boolean isBrazil = region == SearchRegion.BR;

        jdbcTemplate.batchUpdate(UPSERT_SERIES_SQL, items, BATCH_SIZE, (ps, dto) -> {
            String localizedTitle = truncate(dto.getName(), MAX_TITLE_LENGTH);
            LocalDate firstAirDate = parseLocalDate(dto.getFirstAirDate());
            Short firstAirYear = firstAirDate != null ? (short) firstAirDate.getYear() : null;

            ps.setLong(1, dto.getId());
            ps.setString(2, isBrazil ? localizedTitle : null);
            ps.setString(3, isBrazil ? null : localizedTitle);
            ps.setString(4, truncate(dto.getOriginalName(), MAX_TITLE_LENGTH));
            ps.setDate(5, firstAirDate != null ? Date.valueOf(firstAirDate) : null);
            ps.setObject(6, firstAirYear);
            ps.setString(7, truncate(dto.getPosterPath(), MAX_POSTER_PATH_LENGTH));
            ps.setBigDecimal(8, normalizeRating(dto.getVoteAverage()));
            ps.setInt(9, safeVotes(dto.getVoteCount()));
            ps.setDouble(10, safePopularity(dto.getPopularity()));
            ps.setTimestamp(11, timestamp);
        });

        List<TitleCategoryPair> categoryPairs = buildCategoryPairs(items, tvGenreToCategoryIds);
        if (!categoryPairs.isEmpty()) {
            jdbcTemplate.batchUpdate(INSERT_SERIES_CATEGORY_SQL, categoryPairs, BATCH_SIZE, (ps, pair) -> {
                ps.setLong(1, pair.titleId());
                ps.setShort(2, pair.categoryId());
            });
        }

        jdbcTemplate.batchUpdate(UPSERT_STREAMING_SERIES_SQL, items, BATCH_SIZE, (ps, dto) -> {
            ps.setShort(1, platformId);
            ps.setString(2, region.getValue());
            ps.setLong(3, dto.getId());
            ps.setTimestamp(4, timestamp);
        });

        return items.size();
    }

    @Transactional
    public int deleteStaleStreamingMovies(short platformId, SearchRegion region, OffsetDateTime syncStartedAt) {
        return jdbcTemplate.update(
                DELETE_STALE_STREAMING_MOVIES_SQL,
                platformId,
                region.getValue(),
                Timestamp.from(syncStartedAt.toInstant())
        );
    }

    @Transactional
    public int deleteStaleStreamingSeries(short platformId, SearchRegion region, OffsetDateTime syncStartedAt) {
        return jdbcTemplate.update(
                DELETE_STALE_STREAMING_SERIES_SQL,
                platformId,
                region.getValue(),
                Timestamp.from(syncStartedAt.toInstant())
        );
    }

    private List<TmdbTitleItemDto> deduplicateItems(List<TmdbTitleItemDto> rawItems) {
        if (rawItems == null || rawItems.isEmpty()) {
            return List.of();
        }
        Map<Long, TmdbTitleItemDto> deduplicated = new LinkedHashMap<>();
        for (TmdbTitleItemDto item : rawItems) {
            if (item != null && item.getId() != null) {
                deduplicated.put(item.getId(), item);
            }
        }
        return new ArrayList<>(deduplicated.values());
    }

    private List<TitleCategoryPair> buildCategoryPairs(
            List<TmdbTitleItemDto> items,
            Map<Integer, List<Short>> genreToCategoryIds
    ) {
        if (genreToCategoryIds == null || genreToCategoryIds.isEmpty()) {
            return List.of();
        }
        Set<TitleCategoryPair> pairs = new LinkedHashSet<>();
        for (TmdbTitleItemDto item : items) {
            if (item.getGenreIds() == null) {
                continue;
            }
            for (Integer genreId : item.getGenreIds()) {
                List<Short> categoryIds = genreToCategoryIds.get(genreId);
                if (categoryIds != null) {
                    for (Short categoryId : categoryIds) {
                        pairs.add(new TitleCategoryPair(item.getId(), categoryId));
                    }
                }
            }
        }
        return new ArrayList<>(pairs);
    }

    private LocalDate parseLocalDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    private BigDecimal normalizeRating(Double voteAverage) {
        if (voteAverage == null || Double.isNaN(voteAverage) || Double.isInfinite(voteAverage)) {
            return null;
        }
        double clamped = Math.max(0.0, Math.min(10.0, voteAverage));
        return BigDecimal.valueOf(clamped).setScale(2, RoundingMode.HALF_UP);
    }

    private int safeVotes(Integer voteCount) {
        return voteCount != null && voteCount > 0 ? voteCount : 0;
    }

    private double safePopularity(Double popularity) {
        if (popularity == null || Double.isNaN(popularity) || Double.isInfinite(popularity) || popularity < 0.0) {
            return 0.0;
        }
        return popularity;
    }

    private String truncate(String value, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.length() <= maxLength ? trimmed : trimmed.substring(0, maxLength);
    }

    private record TitleCategoryPair(long titleId, short categoryId) {
    }
}
