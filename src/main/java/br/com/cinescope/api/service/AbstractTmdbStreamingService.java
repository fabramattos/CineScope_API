package br.com.cinescope.api.service;

import br.com.cinescope.api.client.api.TmdbClient;
import br.com.cinescope.api.client.dto.tmdb.TmdbDiscoverQueryParams;
import br.com.cinescope.api.client.dto.tmdb.TmdbDiscoverResponse;
import br.com.cinescope.api.client.dto.tmdb.TmdbTitleItemDto;
import br.com.cinescope.api.dto.request.RequestParams;
import br.com.cinescope.api.dto.request.RequestRegiao;
import br.com.cinescope.api.dto.response.ItemResponse;
import br.com.cinescope.api.dto.response.TituloDestaqueResponse;
import br.com.cinescope.api.entity.CategoriaVideo;
import br.com.cinescope.api.entity.StreamingPlataforma;
import br.com.cinescope.api.entity.TipoMidia;
import br.com.cinescope.api.infra.log.Logs;
import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public abstract class AbstractTmdbStreamingService implements CommandStreamingVideo {

    private static final String TMDB_IMAGE_BASE_URL = "https://image.tmdb.org/t/p/w500";
    private static final int MAX_DESTAQUES = 5;

    private final TmdbClient tmdbClient;

    @Override
    public ItemResponse buscarPorCategorias(RequestParams requestParams) {
        StreamingPlataforma plataforma = getPlataforma();
        Logs.info("ENTRY: %s/buscarPorCategorias".formatted(getClass().getSimpleName()), requestParams.getId());

        List<String> nomesCategorias = requestParams.getCategorias().stream()
                .map(CategoriaVideo::getNomeExibicao)
                .toList();

        try {
            String language = resolverIdioma(requestParams.getRegiao());
            int totalTitulos = 0;
            List<TituloDestaqueResponse> destaquesAcumulados = new ArrayList<>();

            if (deveConsultarFilmes(requestParams.getTipoMidia())) {
                String movieGenres = montarGenerosFilme(requestParams.getCategorias());
                if (!movieGenres.isBlank()) {
                    TmdbDiscoverResponse moviesResp = tmdbClient.discoverMovies(
                            construirQuery(plataforma, requestParams.getRegiao(), movieGenres, language)
                    );
                    if (moviesResp != null) {
                        totalTitulos += safeInt(moviesResp.getTotalResults());
                        destaquesAcumulados.addAll(mapearDestaques(moviesResp.getResults(), "FILME"));
                    }
                }
            }

            if (deveConsultarSeries(requestParams.getTipoMidia())) {
                String tvGenres = montarGenerosSerie(requestParams.getCategorias());
                if (!tvGenres.isBlank()) {
                    TmdbDiscoverResponse tvResp = tmdbClient.discoverTv(
                            construirQuery(plataforma, requestParams.getRegiao(), tvGenres, language)
                    );
                    if (tvResp != null) {
                        totalTitulos += safeInt(tvResp.getTotalResults());
                        destaquesAcumulados.addAll(mapearDestaques(tvResp.getResults(), "SERIE"));
                    }
                }
            }

            List<TituloDestaqueResponse> topDestaques = destaquesAcumulados.stream()
                    .sorted(Comparator.comparing(
                            TituloDestaqueResponse::popularidade,
                            Comparator.nullsLast(Comparator.reverseOrder())
                    ))
                    .limit(MAX_DESTAQUES)
                    .toList();

            Double notaMedia = calcularNotaMedia(destaquesAcumulados);

            return ItemResponse.builder()
                    .streaming(plataforma.getNome())
                    .modeloMonetizacao(plataforma.getModeloMonetizacao())
                    .consultaCategorias(nomesCategorias)
                    .totalTitulos(totalTitulos)
                    .notaMediaTopTitulos(notaMedia)
                    .precoMensalReferencia(plataforma.getPrecoMensalReferencia())
                    .titulosDestaque(topDestaques)
                    .build();

        } catch (Exception ex) {
            Logs.error(plataforma.getNome(), requestParams.getId(), "Falha ao consultar catálogo no TMDB", ex);
            return ItemResponse.builder()
                    .streaming(plataforma.getNome())
                    .modeloMonetizacao(plataforma.getModeloMonetizacao())
                    .consultaCategorias(nomesCategorias)
                    .erro(ex.getMessage())
                    .build();
        }
    }

    private TmdbDiscoverQueryParams construirQuery(
            StreamingPlataforma plataforma,
            RequestRegiao regiao,
            String genreIds,
            String language
    ) {
        return TmdbDiscoverQueryParams.builder()
                .watch_region(regiao.getValor())
                .with_watch_providers(plataforma.getTmdbProviderIds())
                .with_watch_monetization_types(plataforma.getModeloMonetizacao())
                .with_genres(genreIds)
                .sort_by("popularity.desc")
                .language(language)
                .page(1)
                .include_adult(false)
                .build();
    }

    private boolean deveConsultarFilmes(TipoMidia tipoMidia) {
        return tipoMidia == TipoMidia.FILME || tipoMidia == TipoMidia.TODOS;
    }

    private boolean deveConsultarSeries(TipoMidia tipoMidia) {
        return tipoMidia == TipoMidia.SERIE || tipoMidia == TipoMidia.TODOS;
    }

    private String montarGenerosFilme(List<CategoriaVideo> categorias) {
        return categorias.stream()
                .map(CategoriaVideo::getTmdbMovieGenreId)
                .filter(Objects::nonNull)
                .distinct()
                .map(String::valueOf)
                .collect(Collectors.joining("|"));
    }

    private String montarGenerosSerie(List<CategoriaVideo> categorias) {
        return categorias.stream()
                .map(CategoriaVideo::getTmdbTvGenreId)
                .filter(Objects::nonNull)
                .distinct()
                .map(String::valueOf)
                .collect(Collectors.joining("|"));
    }

    private String resolverIdioma(RequestRegiao regiao) {
        return regiao == RequestRegiao.BR ? "pt-BR" : "en-US";
    }

    private List<TituloDestaqueResponse> mapearDestaques(List<TmdbTitleItemDto> items, String tipo) {
        if (items == null || items.isEmpty()) {
            return List.of();
        }

        return items.stream()
                .map(item -> {
                    String titulo = "FILME".equals(tipo) ? item.getTitle() : item.getName();
                    String data = "FILME".equals(tipo) ? item.getReleaseDate() : item.getFirstAirDate();
                    String posterUrl = (item.getPosterPath() != null && !item.getPosterPath().isBlank())
                            ? TMDB_IMAGE_BASE_URL + item.getPosterPath()
                            : null;

                    return TituloDestaqueResponse.builder()
                            .titulo(titulo)
                            .tipo(tipo)
                            .notaMedia(item.getVoteAverage())
                            .totalVotos(item.getVoteCount())
                            .popularidade(item.getPopularity())
                            .dataLancamento(data)
                            .posterUrl(posterUrl)
                            .build();
                })
                .toList();
    }

    private Double calcularNotaMedia(List<TituloDestaqueResponse> titulos) {
        double media = titulos.stream()
                .filter(t -> t.totalVotos() != null && t.totalVotos() > 0)
                .map(TituloDestaqueResponse::notaMedia)
                .filter(n -> n != null && n > 0.0)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0.0);

        return BigDecimal.valueOf(media)
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    private int safeInt(Integer value) {
        return value != null ? value : 0;
    }
}
