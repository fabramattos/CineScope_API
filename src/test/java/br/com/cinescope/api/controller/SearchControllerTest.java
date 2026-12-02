package br.com.cinescope.api.controller;

import br.com.cinescope.api.dto.request.SearchRegion;
import br.com.cinescope.api.dto.request.SearchRequestParams;
import br.com.cinescope.api.dto.response.AvailableCategoryResponse;
import br.com.cinescope.api.dto.response.ItemResponse;
import br.com.cinescope.api.dto.response.ResultsResponse;
import br.com.cinescope.api.entity.CategoryOperator;
import br.com.cinescope.api.entity.MediaType;
import br.com.cinescope.api.entity.SortOption;
import br.com.cinescope.api.entity.VideoCategory;
import br.com.cinescope.api.infra.exception.GlobalExceptionHandler;
import br.com.cinescope.api.service.SearchService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Year;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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
                .sortBy("POPULARIDADE")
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

        when(searchService.searchStreamings(any(SearchRequestParams.class))).thenReturn(mockResponse);

        mockMvc.perform(get("/v1/streamings").param("categorias", "HORROR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operator").value("OR"))
                .andExpect(jsonPath("$.sortBy").value("POPULARIDADE"))
                .andExpect(jsonPath("$.bestStreaming").value("Netflix"))
                .andExpect(jsonPath("$.results[0].totalTitles").value(350));

        verify(searchService).searchStreamings(argThat(params ->
                params.getCategories().equals(List.of(VideoCategory.HORROR))
                        && params.getRegion() == SearchRegion.BR
                        && params.getMediaType() == MediaType.ALL
                        && params.getOperator() == CategoryOperator.OR
                        && params.getSortBy() == SortOption.POPULARIDADE
                        && params.getYearFrom() == null
                        && params.getYearTo() == null
        ));
    }

    @Test
    void shouldForwardOperadorOrdenacaoAndYearRangeParametersWhenProvided() throws Exception {
        ResultsResponse mockResponse = ResultsResponse.builder()
                .categories(List.of("Ação"))
                .operator("AND")
                .region("BR")
                .mediaType("MOVIE")
                .sortBy("VOTOS")
                .yearFrom(1980)
                .yearTo(1989)
                .bestStreaming("Amazon Prime Video")
                .results(List.of())
                .build();

        when(searchService.searchStreamings(any(SearchRequestParams.class))).thenReturn(mockResponse);

        mockMvc.perform(get("/v1/streamings")
                        .param("categorias", "ACTION")
                        .param("tipo", "MOVIE")
                        .param("operador", "AND")
                        .param("ordenacao", "VOTOS")
                        .param("anoInicio", "1980")
                        .param("anoFim", "1989"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operator").value("AND"))
                .andExpect(jsonPath("$.sortBy").value("VOTOS"))
                .andExpect(jsonPath("$.yearFrom").value(1980))
                .andExpect(jsonPath("$.yearTo").value(1989))
                .andExpect(jsonPath("$.bestStreaming").value("Amazon Prime Video"));

        verify(searchService).searchStreamings(argThat(params ->
                params.getCategories().equals(List.of(VideoCategory.ACTION))
                        && params.getRegion() == SearchRegion.BR
                        && params.getMediaType() == MediaType.MOVIE
                        && params.getOperator() == CategoryOperator.AND
                        && params.getSortBy() == SortOption.VOTOS
                        && Integer.valueOf(1980).equals(params.getYearFrom())
                        && Integer.valueOf(1989).equals(params.getYearTo())
        ));
    }

    @Test
    void shouldReturn400WhenRequiredParameterIsMissing() throws Exception {
        mockMvc.perform(get("/v1/streamings"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorMessage", containsString("categorias")));

        verifyNoInteractions(searchService);
    }

    @Test
    void shouldReturn400WhenCategoryIsBlank() throws Exception {
        mockMvc.perform(get("/v1/streamings").param("categorias", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/v1/streamings").param("categorias", ""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/v1/streamings").param("categorias", "HORROR, "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(searchService);
    }

    @Test
    void shouldReturn400WithAcceptedValuesWhenCategoryIsInvalid() throws Exception {
        mockMvc.perform(get("/v1/streamings").param("categorias", "HORROR,INVALID"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorMessage", containsString("categorias")))
                .andExpect(jsonPath("$.errorMessage", containsString("ACTION")))
                .andExpect(jsonPath("$.errorMessage", containsString("HORROR")));

        verifyNoInteractions(searchService);
    }

    @Test
    void shouldReturn400WithAcceptedValuesWhenOperatorIsInvalid() throws Exception {
        mockMvc.perform(get("/v1/streamings")
                        .param("categorias", "HORROR")
                        .param("operador", "XOR"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorMessage", containsString("XOR")))
                .andExpect(jsonPath("$.errorMessage", containsString("operador")))
                .andExpect(jsonPath("$.errorMessage", containsString("[OR, AND]")));

        verifyNoInteractions(searchService);
    }

    @Test
    void shouldReturn400WithAcceptedValuesWhenSortByIsInvalid() throws Exception {
        mockMvc.perform(get("/v1/streamings")
                        .param("categorias", "HORROR")
                        .param("ordenacao", "ALEATORIO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorMessage", containsString("ALEATORIO")))
                .andExpect(jsonPath("$.errorMessage", containsString("ordenacao")))
                .andExpect(jsonPath("$.errorMessage", containsString("POPULARIDADE")));

        verifyNoInteractions(searchService);
    }

    @Test
    void shouldReturn400WhenYearIsBelowMinimum() throws Exception {
        mockMvc.perform(get("/v1/streamings")
                        .param("categorias", "HORROR")
                        .param("anoInicio", "1800"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(searchService);
    }

    @Test
    void shouldReturn400WhenYearExceedsCurrentHorizon() throws Exception {
        int futureYear = Year.now().getValue() + 2;
        mockMvc.perform(get("/v1/streamings")
                        .param("categorias", "HORROR")
                        .param("anoFim", String.valueOf(futureYear)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(searchService);
    }

    @Test
    void shouldReturn400WhenYearExceedsStaticMax() throws Exception {
        mockMvc.perform(get("/v1/streamings")
                        .param("categorias", "HORROR")
                        .param("anoInicio", "2200"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(searchService);
    }

    @Test
    void shouldReturn400WhenYearRangeIsInvalid() throws Exception {
        mockMvc.perform(get("/v1/streamings")
                        .param("categorias", "HORROR")
                        .param("anoInicio", "1990")
                        .param("anoFim", "1980"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(searchService);
    }

    @Test
    void shouldReturn400WhenYearIsNotAnInteger() throws Exception {
        mockMvc.perform(get("/v1/streamings")
                        .param("categorias", "HORROR")
                        .param("anoInicio", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorMessage", containsString("anoInicio")));

        verifyNoInteractions(searchService);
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
