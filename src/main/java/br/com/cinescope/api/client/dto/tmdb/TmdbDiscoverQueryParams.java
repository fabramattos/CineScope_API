package br.com.cinescope.api.client.dto.tmdb;

import lombok.Builder;
import lombok.Getter;

/**
 * Request DTO isolado para chamadas de descoberta (/3/discover/*) na API externa do TMDB via OpenFeign (@SpringQueryMap).
 * Nomes dos atributos seguem exatamente os query params esperados pela API do TMDB.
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
