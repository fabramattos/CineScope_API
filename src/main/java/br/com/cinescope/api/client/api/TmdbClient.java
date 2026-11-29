package br.com.cinescope.api.client.api;

import br.com.cinescope.api.client.config.TmdbFeignConfig;
import br.com.cinescope.api.client.dto.tmdb.TmdbDiscoverQueryParams;
import br.com.cinescope.api.client.dto.tmdb.TmdbDiscoverResponse;
import br.com.cinescope.api.client.dto.tmdb.TmdbGenresResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.cloud.openfeign.SpringQueryMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(
        name = "tmdbClient",
        url = "${clients.tmdb.base-url}",
        configuration = TmdbFeignConfig.class
)
public interface TmdbClient {

    @GetMapping("/3/discover/movie")
    TmdbDiscoverResponse discoverMovies(@SpringQueryMap TmdbDiscoverQueryParams params);

    @GetMapping("/3/discover/tv")
    TmdbDiscoverResponse discoverTv(@SpringQueryMap TmdbDiscoverQueryParams params);

    @GetMapping("/3/genre/movie/list")
    TmdbGenresResponse getMovieGenres(@RequestParam("language") String language);

    @GetMapping("/3/genre/tv/list")
    TmdbGenresResponse getTvGenres(@RequestParam("language") String language);
}
