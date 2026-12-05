package br.com.cinescope.api.infra.sync;

import br.com.cinescope.api.client.dto.tmdb.TmdbTitleItemDto;
import br.com.cinescope.api.dto.request.SearchRegion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ParameterizedPreparedStatementSetter;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatalogSyncJdbcWriterTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    private CatalogSyncJdbcWriter jdbcWriter;

    @BeforeEach
    void setUp() {
        jdbcWriter = new CatalogSyncJdbcWriter(jdbcTemplate);
    }

    @Test
    void shouldDeduplicateMoviesSetLocalizedTitleNormalizeFieldsAndPersistCategoriesAndCatalog() throws Exception {
        OffsetDateTime syncTime = OffsetDateTime.of(2026, 12, 5, 10, 0, 0, 0, ZoneOffset.UTC);

        TmdbTitleItemDto firstCopy = TmdbTitleItemDto.builder()
                .id(9001L)
                .title("O Poderoso Chefão")
                .originalTitle("The Godfather")
                .releaseDate("1972-03-24")
                .posterPath("/godfather.jpg")
                .voteAverage(8.756)
                .voteCount(19000)
                .popularity(120.5)
                .genreIds(List.of(18, 80))
                .build();

        TmdbTitleItemDto duplicateCopy = TmdbTitleItemDto.builder()
                .id(9001L)
                .title("O Poderoso Chefão")
                .originalTitle("The Godfather")
                .releaseDate("1972-03-24")
                .posterPath("/godfather.jpg")
                .voteAverage(8.756)
                .voteCount(19000)
                .popularity(120.5)
                .genreIds(List.of(18, 80))
                .build();

        TmdbTitleItemDto nullIdItem = TmdbTitleItemDto.builder().id(null).title("Invalid").build();

        Map<Integer, List<Short>> movieGenres = Map.of(
                18, List.of((short) 7),
                80, List.of((short) 5)
        );

        int persisted = jdbcWriter.persistMoviePage(
                (short) 1,
                SearchRegion.BR,
                List.of(firstCopy, duplicateCopy, nullIdItem),
                syncTime,
                movieGenres
        );

        assertEquals(1, persisted);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<TmdbTitleItemDto>> movieItemsCaptor = ArgumentCaptor.forClass(Collection.class);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<ParameterizedPreparedStatementSetter<TmdbTitleItemDto>> movieSetterCaptor =
                ArgumentCaptor.forClass(ParameterizedPreparedStatementSetter.class);

        verify(jdbcTemplate).batchUpdate(
                argThat(sql -> sql.contains("INSERT INTO movies") && sql.contains("ON CONFLICT (tmdb_id) DO UPDATE")),
                movieItemsCaptor.capture(),
                eq(100),
                movieSetterCaptor.capture()
        );
        assertEquals(1, movieItemsCaptor.getValue().size());

        PreparedStatement ps = mock(PreparedStatement.class);
        movieSetterCaptor.getValue().setValues(ps, firstCopy);
        verify(ps).setLong(1, 9001L);
        verify(ps).setString(2, "O Poderoso Chefão");
        verify(ps).setString(3, null);
        verify(ps).setString(4, "The Godfather");
        verify(ps).setDate(5, Date.valueOf("1972-03-24"));
        verify(ps).setObject(6, (short) 1972);
        verify(ps).setString(7, "/godfather.jpg");
        verify(ps).setBigDecimal(8, new BigDecimal("8.76"));
        verify(ps).setInt(9, 19000);
        verify(ps).setDouble(10, 120.5);
        verify(ps).setTimestamp(11, Timestamp.from(syncTime.toInstant()));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<?>> categoryPairsCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(jdbcTemplate).batchUpdate(
                argThat(sql -> sql.contains("INSERT INTO movie_categories") && sql.contains("ON CONFLICT (movie_id, category_id) DO NOTHING")),
                categoryPairsCaptor.capture(),
                eq(100),
                any()
        );
        assertEquals(2, categoryPairsCaptor.getValue().size());

        verify(jdbcTemplate).batchUpdate(
                argThat(sql -> sql.contains("INSERT INTO streaming_movies") && sql.contains("ON CONFLICT (platform_id, region, movie_id) DO UPDATE")),
                anyCollection(),
                eq(100),
                any()
        );
    }

    @Test
    void shouldPersistSeriesInUsRegionAndExpandSharedTvGenres() throws Exception {
        OffsetDateTime syncTime = OffsetDateTime.of(2026, 12, 5, 10, 0, 0, 0, ZoneOffset.UTC);

        TmdbTitleItemDto series = TmdbTitleItemDto.builder()
                .id(8001L)
                .name("Stranger Things")
                .originalName("Stranger Things")
                .firstAirDate("invalid-date")
                .voteAverage(12.0) // should clamp to 10.00
                .voteCount(-5)     // should clamp to 0
                .popularity(null)  // should default to 0.0
                .genreIds(List.of(10765))
                .build();

        Map<Integer, List<Short>> tvGenres = Map.of(
                10765, List.of((short) 9, (short) 11)
        );

        int persisted = jdbcWriter.persistSeriesPage(
                (short) 1,
                SearchRegion.US,
                List.of(series),
                syncTime,
                tvGenres
        );

        assertEquals(1, persisted);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<ParameterizedPreparedStatementSetter<TmdbTitleItemDto>> seriesSetterCaptor =
                ArgumentCaptor.forClass(ParameterizedPreparedStatementSetter.class);

        verify(jdbcTemplate).batchUpdate(
                argThat(sql -> sql.contains("INSERT INTO series") && sql.contains("ON CONFLICT (tmdb_id) DO UPDATE")),
                anyCollection(),
                eq(100),
                seriesSetterCaptor.capture()
        );

        PreparedStatement ps = mock(PreparedStatement.class);
        seriesSetterCaptor.getValue().setValues(ps, series);
        verify(ps).setLong(1, 8001L);
        verify(ps).setString(2, null);
        verify(ps).setString(3, "Stranger Things");
        verify(ps).setString(4, "Stranger Things");
        verify(ps).setDate(5, null);
        verify(ps).setObject(6, null);
        verify(ps).setBigDecimal(8, new BigDecimal("10.00"));
        verify(ps).setInt(9, 0);
        verify(ps).setDouble(10, 0.0);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<?>> categoryPairsCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(jdbcTemplate).batchUpdate(
                argThat(sql -> sql.contains("INSERT INTO series_categories")),
                categoryPairsCaptor.capture(),
                eq(100),
                any()
        );
        assertEquals(2, categoryPairsCaptor.getValue().size());

        verify(jdbcTemplate).batchUpdate(
                argThat(sql -> sql.contains("INSERT INTO streaming_series")),
                anyCollection(),
                eq(100),
                any()
        );
    }

    @Test
    void shouldDeleteStaleStreamingEntriesUsingSyncTimestamp() {
        OffsetDateTime startedAt = OffsetDateTime.of(2026, 12, 5, 10, 0, 0, 0, ZoneOffset.UTC);
        when(jdbcTemplate.update(anyString(), eq((short) 2), eq("BR"), eq(Timestamp.from(startedAt.toInstant()))))
                .thenReturn(14);
        when(jdbcTemplate.update(anyString(), eq((short) 2), eq("US"), eq(Timestamp.from(startedAt.toInstant()))))
                .thenReturn(5);

        int removedMovies = jdbcWriter.deleteStaleStreamingMovies((short) 2, SearchRegion.BR, startedAt);
        int removedSeries = jdbcWriter.deleteStaleStreamingSeries((short) 2, SearchRegion.US, startedAt);

        assertEquals(14, removedMovies);
        assertEquals(5, removedSeries);
    }
}
