package br.com.cinescope.api.entity;

import br.com.cinescope.api.utilitario.StringUtils;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.Optional;

@Getter
@RequiredArgsConstructor
public enum CategoriaVideo {

    ACAO("Ação", "acao", 28, 10759),
    AVENTURA("Aventura", "aventura", 12, 10759),
    ANIMACAO("Animação", "animacao", 16, 16),
    COMEDIA("Comédia", "comedia", 35, 35),
    CRIME("Crime", "crime", 80, 80),
    DOCUMENTARIO("Documentário", "documentario", 99, 99),
    DRAMA("Drama", "drama", 18, 18),
    FAMILIA("Família", "familia", 10751, 10751),
    FANTASIA("Fantasia", "fantasia", 14, 10765),
    FAROESTE("Faroeste", "faroeste", 37, 37),
    FICCAO_CIENTIFICA("Ficção Científica", "ficcao_cientifica", 878, 10765),
    GUERRA("Guerra", "guerra", 10752, 10768),
    HISTORIA("História", "historia", 36, null),
    MISTERIO("Mistério", "misterio", 9648, 9648),
    MUSICA("Música", "musica", 10402, null),
    ROMANCE("Romance", "romance", 10749, null),
    SUSPENSE("Suspense", "suspense", 53, null),
    TERROR("Terror", "terror", 27, null);

    private final String nomeExibicao;
    private final String slug;
    private final Integer tmdbMovieGenreId;
    private final Integer tmdbTvGenreId;

    public static Optional<CategoriaVideo> fromParam(String valor) {
        String normalizado = StringUtils.normalizarTexto(valor);
        return Arrays.stream(values())
                .filter(cat -> cat.name().equals(normalizado)
                        || StringUtils.normalizarTexto(cat.nomeExibicao).equals(normalizado)
                        || StringUtils.normalizarTexto(cat.slug).equals(normalizado))
                .findFirst();
    }
}
