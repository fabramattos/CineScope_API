package br.com.cinescope.api.client.dto.tmdb;

import lombok.Builder;
import lombok.Getter;

/**
 * Isolated request DTO for TMDB /3/discover/* endpoints via OpenFeign (@SpringQueryMap).
 * Field names match the exact query parameters expected by TMDB API.
 */
@Getter
@Builder
public class TmdbDiscoverQueryParams {

    private String watch_region;
    private String with_watch_providers;
    private String with_watch_monetization_types;
    private String with_genres;
    private String sort_by;
    private String language;
    private Integer page;
    private Boolean include_adult;
}
