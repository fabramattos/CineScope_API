package br.com.cinescope.api.service;

import br.com.cinescope.api.dto.request.RequestParams;
import br.com.cinescope.api.dto.request.RequestRegiao;
import br.com.cinescope.api.dto.response.CategoriaDisponivelResponse;
import br.com.cinescope.api.dto.response.ItemResponse;
import br.com.cinescope.api.dto.response.ResultsResponse;
import br.com.cinescope.api.entity.CategoriaVideo;
import br.com.cinescope.api.entity.TipoMidia;
import br.com.cinescope.api.infra.exception.RequestParamCategoriaException;
import br.com.cinescope.api.infra.exception.RequestParamRegiaoException;
import br.com.cinescope.api.infra.exception.RequestParamTipoMidiaException;
import br.com.cinescope.api.infra.log.Logs;
import br.com.cinescope.api.utilitario.StringUtils;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;

@Service
public class BuscaService {

    private final List<CommandStreamingVideo> commandStreamingVideos;

    public BuscaService(List<CommandStreamingVideo> commandStreamingVideos) {
        this.commandStreamingVideos = commandStreamingVideos;
    }

    public ResultsResponse buscarStreamingsPorCategorias(
            String categoriasParam,
            String regiaoParam,
            String tipoParam
    ) {
        List<CategoriaVideo> categorias = parsearCategorias(categoriasParam);
        RequestRegiao regiao = validarRegiao(regiaoParam);
        TipoMidia tipoMidia = validarTipoMidia(tipoParam);

        RequestParams requestParams = new RequestParams(categorias, regiao, tipoMidia);
        Logs.searchStarted(requestParams);

        List<ItemResponse> resultadosNaoOrdenados = executarBuscasEmParalelo(requestParams);

        List<ItemResponse> resultadosOrdenados = resultadosNaoOrdenados.stream()
                .sorted(Comparator
                        .comparing((ItemResponse item) -> item.erro() != null)
                        .thenComparing(ItemResponse::totalTitulos, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(ItemResponse::notaMediaTopTitulos, Comparator.nullsLast(Comparator.reverseOrder()))
                )
                .toList();

        String melhorStreaming = resultadosOrdenados.stream()
                .filter(item -> item.erro() == null && item.totalTitulos() != null && item.totalTitulos() > 0)
                .map(ItemResponse::streaming)
                .findFirst()
                .orElse(null);

        Logs.searchCompleted(requestParams);

        return ResultsResponse.builder()
                .categorias(categorias.stream().map(CategoriaVideo::getNomeExibicao).toList())
                .regiao(regiao.getValor())
                .tipoMidia(tipoMidia.name())
                .melhorStreaming(melhorStreaming)
                .resultados(resultadosOrdenados)
                .build();
    }

    public List<CategoriaDisponivelResponse> listarCategoriasDisponiveis() {
        return Arrays.stream(CategoriaVideo.values())
                .map(cat -> CategoriaDisponivelResponse.builder()
                        .codigo(cat.name())
                        .nome(cat.getNomeExibicao())
                        .suportaFilmes(cat.getTmdbMovieGenreId() != null)
                        .suportaSeries(cat.getTmdbTvGenreId() != null)
                        .build())
                .toList();
    }

    private List<ItemResponse> executarBuscasEmParalelo(RequestParams requestParams) {
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<CompletableFuture<ItemResponse>> futures = commandStreamingVideos.stream()
                    .map(streaming -> CompletableFuture.supplyAsync(
                            () -> streaming.buscarPorCategorias(requestParams),
                            executor
                    ))
                    .toList();

            return futures.stream()
                    .map(CompletableFuture::join)
                    .toList();
        }
    }

    private List<CategoriaVideo> parsearCategorias(String categoriasParam) {
        if (categoriasParam == null || categoriasParam.isBlank()) {
            throw new RequestParamCategoriaException();
        }

        List<CategoriaVideo> categorias = Arrays.stream(categoriasParam.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .map(valor -> CategoriaVideo.fromParam(valor)
                        .orElseThrow(() -> new RequestParamCategoriaException(valor)))
                .distinct()
                .toList();

        if (categorias.isEmpty()) {
            throw new RequestParamCategoriaException();
        }
        return categorias;
    }

    private RequestRegiao validarRegiao(String regiaoParam) {
        if (regiaoParam == null || regiaoParam.isBlank()) {
            throw new RequestParamRegiaoException();
        }
        try {
            return RequestRegiao.valueOf(StringUtils.normalizarTexto(regiaoParam));
        } catch (IllegalArgumentException ex) {
            throw new RequestParamRegiaoException();
        }
    }

    private TipoMidia validarTipoMidia(String tipoParam) {
        if (tipoParam == null || tipoParam.isBlank()) {
            throw new RequestParamTipoMidiaException();
        }
        try {
            return TipoMidia.valueOf(StringUtils.normalizarTexto(tipoParam));
        } catch (IllegalArgumentException ex) {
            throw new RequestParamTipoMidiaException();
        }
    }
}
