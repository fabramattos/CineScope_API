package br.com.cinescope.api.client.dto.tmdb;

import feign.Param;
import lombok.Builder;
import lombok.Getter;

/**
 * Isolated request DTO for TMDB /3/discover/* endpoints via OpenFeign (@SpringQueryMap).
 * Field names (or @Param overrides) match the exact query parameters expected by TMDB API.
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

    @Param("vote_count.gte")
    private Integer voteCountGte;

    @Param("primary_release_date.gte")
    private String primaryReleaseDateGte;

    @Param("primary_release_date.lte")
    private String primaryReleaseDateLte;

    @Param("first_air_date.gte")
    private String firstAirDateGte;

    @Param("first_air_date.lte")
    private String firstAirDateLte;

    @Param("vote_count.gte")
    public Integer getVoteCountGte() {
        return voteCountGte;
    }

    @Param("primary_release_date.gte")
    public String getPrimaryReleaseDateGte() {
        return primaryReleaseDateGte;
    }

    @Param("primary_release_date.lte")
    public String getPrimaryReleaseDateLte() {
        return primaryReleaseDateLte;
    }

    @Param("first_air_date.gte")
    public String getFirstAirDateGte() {
        return firstAirDateGte;
    }

    @Param("first_air_date.lte")
    public String getFirstAirDateLte() {
        return firstAirDateLte;
    }
}
