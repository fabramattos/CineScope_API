package br.com.cinescope.api.controller;

import br.com.cinescope.api.dto.response.AvailableCategoryResponse;
import br.com.cinescope.api.dto.response.ItemResponse;
import br.com.cinescope.api.dto.response.ResultsResponse;
import br.com.cinescope.api.infra.exception.GlobalExceptionHandler;
import br.com.cinescope.api.infra.exception.InvalidCategoryParameterException;
import br.com.cinescope.api.infra.exception.InvalidOperatorParameterException;
import br.com.cinescope.api.service.SearchService;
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

@WebMvcTest(controllers = SearchController.class, properties = "spring.cache.type=none")
@Import(GlobalExceptionHandler.class)
class SearchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SearchService searchService;

    @Test
    void shouldReturn200WhenSearchingStreamingsByCategory() throws Exception {
        ResultsResponse mockResponse = ResultsResponse.builder()
                .categories(List.of("Terror"))
                .operator("OR")
                .region("BR")
                .mediaType("ALL")
                .bestStreaming("Netflix")
                .results(List.of(
                        ItemResponse.builder()
                                .streaming("Netflix")
                                .monetizationModel("flatrate")
                                .queriedCategories(List.of("Terror"))
                                .totalTitles(350)
                                .averageTopTitlesRating(7.2)
                                .build()
                ))
                .build();

        when(searchService.searchStreamingsByCategories("TERROR", "BR", "TODOS", "OU"))
                .thenReturn(mockResponse);

        mockMvc.perform(get("/v1/streamings").param("categorias", "TERROR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operator").value("OR"))
                .andExpect(jsonPath("$.bestStreaming").value("Netflix"))
                .andExpect(jsonPath("$.results[0].totalTitles").value(350));
    }

    @Test
    void shouldForwardOperadorParameterWhenProvided() throws Exception {
        ResultsResponse mockResponse = ResultsResponse.builder()
                .categories(List.of("Terror", "Ficção Científica"))
                .operator("AND")
                .region("BR")
                .mediaType("ALL")
                .bestStreaming("Amazon Prime Video")
                .results(List.of())
                .build();

        when(searchService.searchStreamingsByCategories("TERROR,FICCAO_CIENTIFICA", "BR", "TODOS", "E"))
                .thenReturn(mockResponse);

        mockMvc.perform(get("/v1/streamings")
                        .param("categorias", "TERROR,FICCAO_CIENTIFICA")
                        .param("operador", "E"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operator").value("AND"))
                .andExpect(jsonPath("$.bestStreaming").value("Amazon Prime Video"));
    }

    @Test
    void shouldReturn400WithErrorCodeWhenRequiredParameterIsMissing() throws Exception {
        mockMvc.perform(get("/v1/streamings"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("CS_004"));
    }

    @Test
    void shouldReturn400WithErrorCodeWhenCategoryIsInvalid() throws Exception {
        when(searchService.searchStreamingsByCategories("INVALID", "BR", "TODOS", "OU"))
                .thenThrow(new InvalidCategoryParameterException("INVALID"));

        mockMvc.perform(get("/v1/streamings").param("categorias", "INVALID"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("CS_001"));
    }

    @Test
    void shouldReturn400WithErrorCodeWhenOperatorIsInvalid() throws Exception {
        when(searchService.searchStreamingsByCategories("TERROR", "BR", "TODOS", "XOR"))
                .thenThrow(new InvalidOperatorParameterException());

        mockMvc.perform(get("/v1/streamings")
                        .param("categorias", "TERROR")
                        .param("operador", "XOR"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("CS_008"));
    }

    @Test
    void shouldReturnListOfAvailableCategories() throws Exception {
        when(searchService.listAvailableCategories()).thenReturn(List.of(
                AvailableCategoryResponse.builder()
                        .code("HORROR")
                        .name("Terror")
                        .supportsMovies(true)
                        .supportsSeries(false)
                        .build()
        ));

        mockMvc.perform(get("/v1/categorias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("HORROR"));
    }
}
