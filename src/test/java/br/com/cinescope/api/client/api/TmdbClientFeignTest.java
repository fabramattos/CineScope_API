package br.com.cinescope.api.client.api;

import br.com.cinescope.api.client.dto.tmdb.TmdbDiscoverQueryParams;
import feign.Client;
import feign.Request;
import feign.Response;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = {
        "spring.cache.type=none",
        "management.health.redis.enabled=false",
        "clients.tmdb.base-url=https://api.themoviedb.org",
        "secrets.tmdb_api.token=test-token"
})
class TmdbClientFeignTest {

    @Autowired
    private TmdbClient tmdbClient;

    @MockitoBean
    private Client feignClient;

    @Test
    void shouldSerializeDottedDateAndVoteCountQueryParamsInRealFeignMovieRequest() throws Exception {
        when(feignClient.execute(any(Request.class), any(Request.Options.class)))
                .thenAnswer(invocation -> emptyOkResponse(invocation.getArgument(0)));

        tmdbClient.discoverMovies(TmdbDiscoverQueryParams.builder()
                .watch_region("BR")
                .with_watch_providers("119")
                .with_watch_monetization_types("flatrate")
                .with_genres("28")
                .sort_by("vote_average.desc")
                .voteCountGte(50)
                .primaryReleaseDateGte("1980-01-01")
                .primaryReleaseDateLte("1989-12-31")
                .language("pt-BR")
                .page(1)
                .include_adult(false)
                .build());

        ArgumentCaptor<Request> requestCaptor = ArgumentCaptor.forClass(Request.class);
        verify(feignClient).execute(requestCaptor.capture(), any(Request.Options.class));

        String url = requestCaptor.getValue().url();
        assertTrue(url.contains("/3/discover/movie?"));
        assertTrue(url.contains("sort_by=vote_average.desc"));
        assertTrue(url.contains("vote_count.gte=50"));
        assertTrue(url.contains("primary_release_date.gte=1980-01-01"));
        assertTrue(url.contains("primary_release_date.lte=1989-12-31"));
        assertFalse(url.contains("voteCountGte="));
        assertFalse(url.contains("primaryReleaseDateGte="));
        assertFalse(url.contains("primaryReleaseDateLte="));
    }

    @Test
    void shouldSerializeDottedDateAndVoteCountQueryParamsInRealFeignTvRequest() throws Exception {
        when(feignClient.execute(any(Request.class), any(Request.Options.class)))
                .thenAnswer(invocation -> emptyOkResponse(invocation.getArgument(0)));

        tmdbClient.discoverTv(TmdbDiscoverQueryParams.builder()
                .watch_region("BR")
                .with_watch_providers("8|1796")
                .with_watch_monetization_types("flatrate")
                .with_genres("10759")
                .sort_by("vote_average.desc")
                .voteCountGte(150)
                .firstAirDateGte("2015-01-01")
                .firstAirDateLte("2020-12-31")
                .language("pt-BR")
                .page(1)
                .include_adult(false)
                .build());

        ArgumentCaptor<Request> requestCaptor = ArgumentCaptor.forClass(Request.class);
        verify(feignClient).execute(requestCaptor.capture(), any(Request.Options.class));

        String url = requestCaptor.getValue().url();
        assertTrue(url.contains("/3/discover/tv?"));
        assertTrue(url.contains("sort_by=vote_average.desc"));
        assertTrue(url.contains("vote_count.gte=150"));
        assertTrue(url.contains("first_air_date.gte=2015-01-01"));
        assertTrue(url.contains("first_air_date.lte=2020-12-31"));
        assertFalse(url.contains("voteCountGte="));
        assertFalse(url.contains("firstAirDateGte="));
        assertFalse(url.contains("firstAirDateLte="));
    }

    private Response emptyOkResponse(Request request) {
        Map<String, Collection<String>> headers = Map.of("Content-Type", List.of("application/json"));
        return Response.builder()
                .status(200)
                .reason("OK")
                .request(request)
                .headers(headers)
                .body("{\"page\":1,\"total_results\":0,\"total_pages\":0,\"results\":[]}", StandardCharsets.UTF_8)
                .build();
    }
}
