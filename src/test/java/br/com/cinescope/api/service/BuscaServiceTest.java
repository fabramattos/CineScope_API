package br.com.cinescope.api.service;

import br.com.cinescope.api.client.api.TmdbClient;
import br.com.cinescope.api.client.dto.tmdb.TmdbDiscoverQueryParams;
import br.com.cinescope.api.client.dto.tmdb.TmdbDiscoverResponse;
import br.com.cinescope.api.client.dto.tmdb.TmdbTitleItemDto;
import br.com.cinescope.api.dto.response.ItemResponse;
import br.com.cinescope.api.dto.response.ResultsResponse;
import br.com.cinescope.api.infra.exception.ErrorCode;
import br.com.cinescope.api.infra.exception.RequestParamCategoriaException;
import br.com.cinescope.api.infra.exception.RequestParamRegiaoException;
import br.com.cinescope.api.infra.exception.RequestParamTipoMidiaException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BuscaServiceTest {

    @Mock
    private TmdbClient tmdbClient;

    private BuscaService buscaService;

    @BeforeEach
    void setUp() {
        NetflixStreamingService netflixService = new NetflixStreamingService(tmdbClient);
        PrimeVideoStreamingService primeVideoService = new PrimeVideoStreamingService(tmdbClient);
        buscaService = new BuscaService(List.of(netflixService, primeVideoService));
    }

    @Test
    void deveCompararERanquearNetflixEPrimeVideoPorCategoriaTerror() {
        when(tmdbClient.discoverMovies(any(TmdbDiscoverQueryParams.class)))
                .thenAnswer(invocation -> {
                    TmdbDiscoverQueryParams params = invocation.getArgument(0);
                    if ("8|1796".equals(params.getWith_watch_providers())) {
                        return TmdbDiscoverResponse.builder()
                                .page(1)
                                .totalResults(320)
                                .totalPages(16)
                                .results(List.of(
                                        TmdbTitleItemDto.builder()
                                                .id(1L)
                                                .title("Filme Terror Netflix")
                                                .voteAverage(7.8)
                                                .voteCount(500)
                                                .popularity(90.0)
                                                .releaseDate("2024-05-10")
                                                .posterPath("/netflix.jpg")
                                                .build()
                                ))
                                .build();
                    }
                    return TmdbDiscoverResponse.builder()
                            .page(1)
                            .totalResults(450)
                            .totalPages(23)
                            .results(List.of(
                                    TmdbTitleItemDto.builder()
                                            .id(2L)
                                            .title("Filme Terror Prime")
                                            .voteAverage(7.4)
                                            .voteCount(800)
                                            .popularity(95.0)
                                            .releaseDate("2023-10-31")
                                            .posterPath("/prime.jpg")
                                            .build()
                            ))
                            .build();
                });

        ResultsResponse response = buscaService.buscarStreamingsPorCategorias("Terror", "BR", "TODOS");

        assertEquals("Amazon Prime Video", response.melhorStreaming());
        assertEquals(2, response.resultados().size());
        assertEquals("Amazon Prime Video", response.resultados().get(0).streaming());
        assertEquals(450, response.resultados().get(0).totalTitulos());
        assertEquals("Netflix", response.resultados().get(1).streaming());
        assertEquals(320, response.resultados().get(1).totalTitulos());

        // Terror não possui gênero nativo de série no TMDB; não deve consultar /discover/tv com ID de filme
        verify(tmdbClient, never()).discoverTv(any());

        ArgumentCaptor<TmdbDiscoverQueryParams> captor = ArgumentCaptor.forClass(TmdbDiscoverQueryParams.class);
        verify(tmdbClient, times(2)).discoverMovies(captor.capture());
        assertTrue(captor.getAllValues().stream().allMatch(p -> "flatrate".equals(p.getWith_watch_monetization_types())));
        assertTrue(captor.getAllValues().stream().allMatch(p -> "27".equals(p.getWith_genres())));
    }

    @Test
    void deveSomarFilmesESeriesQuandoCategoriaSuportarAmbos() {
        when(tmdbClient.discoverMovies(any())).thenReturn(
                TmdbDiscoverResponse.builder().totalResults(100).results(List.of()).build()
        );
        when(tmdbClient.discoverTv(any())).thenReturn(
                TmdbDiscoverResponse.builder().totalResults(50).results(List.of()).build()
        );

        ResultsResponse response = buscaService.buscarStreamingsPorCategorias("Documentário,Ação", "BR", "TODOS");

        assertEquals(2, response.resultados().size());
        assertTrue(response.resultados().stream().allMatch(item -> item.totalTitulos() == 150));
    }

    @Test
    void deveIsolarErroQuandoUmStreamingFalharSemQuebrarAResposta() {
        when(tmdbClient.discoverMovies(any())).thenAnswer(invocation -> {
            TmdbDiscoverQueryParams params = invocation.getArgument(0);
            if ("8|1796".equals(params.getWith_watch_providers())) {
                throw new RuntimeException("Timeout simulado");
            }
            return TmdbDiscoverResponse.builder().totalResults(200).results(List.of()).build();
        });

        ResultsResponse response = buscaService.buscarStreamingsPorCategorias("TERROR", "BR", "FILME");

        assertEquals("Amazon Prime Video", response.melhorStreaming());
        ItemResponse primeiro = response.resultados().get(0);
        ItemResponse segundo = response.resultados().get(1);
        assertNull(primeiro.erro());
        assertEquals("Netflix", segundo.streaming());
        assertEquals("Timeout simulado", segundo.erro());
    }

    @Test
    void deveLancarExcecaoQuandoParametrosForemInvalidos() {
        RequestParamCategoriaException catEx = assertThrows(
                RequestParamCategoriaException.class,
                () -> buscaService.buscarStreamingsPorCategorias("INVALIDA", "BR", "TODOS")
        );
        assertEquals(ErrorCode.PARAMETRO_CATEGORIA_INVALIDO, catEx.getErrorCode());

        RequestParamRegiaoException regEx = assertThrows(
                RequestParamRegiaoException.class,
                () -> buscaService.buscarStreamingsPorCategorias("TERROR", "XX", "TODOS")
        );
        assertEquals(ErrorCode.PARAMETRO_REGIAO_INVALIDO, regEx.getErrorCode());

        RequestParamTipoMidiaException tipoEx = assertThrows(
                RequestParamTipoMidiaException.class,
                () -> buscaService.buscarStreamingsPorCategorias("TERROR", "BR", "PODCAST")
        );
        assertEquals(ErrorCode.PARAMETRO_TIPO_MIDIA_INVALIDO, tipoEx.getErrorCode());
    }
}
