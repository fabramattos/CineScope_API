package br.com.cinescope.api.client.dto.tmdb;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.openfeign.support.SpringFieldQueryMapEncoder;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TmdbDiscoverQueryParamsTest {

    @Test
    void shouldEncodeDottedTmdbQueryParamNamesAndOmitNullFields() {
        TmdbDiscoverQueryParams params = TmdbDiscoverQueryParams.builder()
                .watch_region("BR")
                .with_watch_providers("8|1796")
                .with_watch_monetization_types("flatrate")
                .with_genres("28")
                .sort_by("vote_average.desc")
                .voteCountGte(150)
                .primaryReleaseDateGte("1980-01-01")
                .primaryReleaseDateLte("1989-12-31")
                .language("pt-BR")
                .page(1)
                .include_adult(false)
                .build();

        Map<String, Object> encoded = new SpringFieldQueryMapEncoder().encode(params);

        assertEquals("BR", encoded.get("watch_region"));
        assertEquals("vote_average.desc", encoded.get("sort_by"));
        assertEquals(150, encoded.get("vote_count.gte"));
        assertEquals("1980-01-01", encoded.get("primary_release_date.gte"));
        assertEquals("1989-12-31", encoded.get("primary_release_date.lte"));
        assertFalse(encoded.containsKey("first_air_date.gte"));
        assertFalse(encoded.containsKey("first_air_date.lte"));
        assertFalse(encoded.containsKey("voteCountGte"));
    }
}
