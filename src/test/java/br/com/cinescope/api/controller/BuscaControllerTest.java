package br.com.cinescope.api.controller;

import br.com.cinescope.api.dto.response.CategoriaDisponivelResponse;
import br.com.cinescope.api.dto.response.ItemResponse;
import br.com.cinescope.api.dto.response.ResultsResponse;
import br.com.cinescope.api.infra.exception.GlobalExceptionHandler;
import br.com.cinescope.api.infra.exception.RequestParamCategoriaException;
import br.com.cinescope.api.service.BuscaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BuscaController.class)
@Import(GlobalExceptionHandler.class)
class BuscaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BuscaService buscaService;

    @Test
    void deveRetornar200AoBuscarStreamingsPorCategoria() throws Exception {
        ResultsResponse mockResponse = ResultsResponse.builder()
                .categorias(List.of("Terror"))
                .regiao("BR")
                .tipoMidia("TODOS")
                .melhorStreaming("Netflix")
                .resultados(List.of(
                        ItemResponse.builder()
                                .streaming("Netflix")
                                .modeloMonetizacao("flatrate")
                                .consultaCategorias(List.of("Terror"))
                                .totalTitulos(350)
                                .notaMediaTopTitulos(7.2)
                                .build()
                ))
                .build();

        when(buscaService.buscarStreamingsPorCategorias("TERROR", "BR", "TODOS"))
                .thenReturn(mockResponse);

        mockMvc.perform(get("/v1/streamings").param("categorias", "TERROR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.melhorStreaming").value("Netflix"))
                .andExpect(jsonPath("$.resultados[0].totalTitulos").value(350));
    }

    @Test
    void deveRetornar400ComErrorCodeQuandoParametroObrigatorioEstiverAusente() throws Exception {
        mockMvc.perform(get("/v1/streamings"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigoErro").value("CS_004"));
    }

    @Test
    void deveRetornar400ComErrorCodeQuandoCategoriaForInvalida() throws Exception {
        when(buscaService.buscarStreamingsPorCategorias("INVALIDA", "BR", "TODOS"))
                .thenThrow(new RequestParamCategoriaException("INVALIDA"));

        mockMvc.perform(get("/v1/streamings").param("categorias", "INVALIDA"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigoErro").value("CS_001"));
    }

    @Test
    void deveRetornarListaDeCategoriasDisponiveis() throws Exception {
        when(buscaService.listarCategoriasDisponiveis()).thenReturn(List.of(
                CategoriaDisponivelResponse.builder()
                        .codigo("TERROR")
                        .nome("Terror")
                        .suportaFilmes(true)
                        .suportaSeries(false)
                        .build()
        ));

        mockMvc.perform(get("/v1/categorias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").value("TERROR"));
    }
}
