package br.com.cinescope.api.entity;

import br.com.cinescope.api.util.StringUtils;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.Optional;

@Getter
@RequiredArgsConstructor
public enum VideoCategory {

    ACTION("Ação", "acao", 28, 10759),
    ADVENTURE("Aventura", "aventura", 12, 10759),
    ANIMATION("Animação", "animacao", 16, 16),
    COMEDY("Comédia", "comedia", 35, 35),
    CRIME("Crime", "crime", 80, 80),
    DOCUMENTARY("Documentário", "documentario", 99, 99),
    DRAMA("Drama", "drama", 18, 18),
    FAMILY("Família", "familia", 10751, 10751),
    FANTASY("Fantasia", "fantasia", 14, 10765),
    WESTERN("Faroeste", "faroeste", 37, 37),
    SCIENCE_FICTION("Ficção Científica", "ficcao_cientifica", 878, 10765),
    WAR("Guerra", "guerra", 10752, 10768),
    HISTORY("História", "historia", 36, null),
    MYSTERY("Mistério", "misterio", 9648, 9648),
    MUSIC("Música", "musica", 10402, null),
    ROMANCE("Romance", "romance", 10749, null),
    THRILLER("Suspense", "suspense", 53, null),
    HORROR("Terror", "terror", 27, null);

    private final String displayName;
    private final String portugueseSlug;
    private final Integer tmdbMovieGenreId;
    private final Integer tmdbTvGenreId;

    public static Optional<VideoCategory> fromParam(String value) {
        String normalized = StringUtils.normalizeText(value);
        return Arrays.stream(values())
                .filter(category -> category.name().equals(normalized)
                        || StringUtils.normalizeText(category.displayName).equals(normalized)
                        || StringUtils.normalizeText(category.portugueseSlug).equals(normalized))
                .findFirst();
    }
}
