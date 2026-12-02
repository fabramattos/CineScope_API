package br.com.cinescope.api.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum VideoCategory {

    ACTION("Ação", 28, 10759),
    ADVENTURE("Aventura", 12, 10759),
    ANIMATION("Animação", 16, 16),
    COMEDY("Comédia", 35, 35),
    CRIME("Crime", 80, 80),
    DOCUMENTARY("Documentário", 99, 99),
    DRAMA("Drama", 18, 18),
    FAMILY("Família", 10751, 10751),
    FANTASY("Fantasia", 14, 10765),
    WESTERN("Faroeste", 37, 37),
    SCIENCE_FICTION("Ficção Científica", 878, 10765),
    WAR("Guerra", 10752, 10768),
    HISTORY("História", 36, null),
    MYSTERY("Mistério", 9648, 9648),
    MUSIC("Música", 10402, null),
    ROMANCE("Romance", 10749, null),
    THRILLER("Suspense", 53, null),
    HORROR("Terror", 27, null);

    private final String displayName;
    private final Integer tmdbMovieGenreId;
    private final Integer tmdbTvGenreId;
}
