package br.com.cinescope.api.controller;

import br.com.cinescope.api.dto.response.ApiErrorMessageResponse;
import br.com.cinescope.api.dto.response.AvailableCategoryResponse;
import br.com.cinescope.api.dto.response.ResultsResponse;
import br.com.cinescope.api.service.SearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("v1")
@RequiredArgsConstructor
@Tag(name = "Busca de Streamings", description = "Endpoints para comparação de catálogos de vídeo por categorias entre streamings")
public class SearchController {

    private final SearchService searchService;

    @Operation(
            summary = "Comparar streamings por categorias",
            description = "Consulta e ranqueia os streamings configurados (Netflix, Amazon Prime Video, Disney+ e HBO Max) com base nas categorias informadas (ex.: TERROR, DOCUMENTARIO, ACAO, AVENTURA ou códigos em inglês como HORROR, THRILLER)."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Busca comparativa executada com sucesso",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ResultsResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Parâmetros inválidos ou obrigatórios ausentes",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiErrorMessageResponse.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno no servidor",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiErrorMessageResponse.class))
            )
    })
    @GetMapping("/streamings")
    public ResponseEntity<ResultsResponse> searchStreamings(
            @Parameter(
                    name = "categorias",
                    description = "Categorias separadas por vírgula (aceita português com/sem acento ou código em inglês). Exemplos: `TERROR,SUSPENSE` ou `HORROR,THRILLER`",
                    example = "TERROR,SUSPENSE",
                    required = true
            )
            @RequestParam("categorias") String categories,

            @Parameter(
                    name = "regiao",
                    description = "Código do país/mercado para consulta de disponibilidade",
                    schema = @Schema(type = "string", allowableValues = {"BR", "US"}, defaultValue = "BR", example = "BR"),
                    required = false
            )
            @RequestParam(name = "regiao", defaultValue = "BR") String region,

            @Parameter(
                    name = "tipo",
                    description = "Tipo de mídia considerado na busca (aceita TODOS/ALL, FILME/MOVIE, SERIE/SERIES)",
                    schema = @Schema(type = "string", allowableValues = {"TODOS", "FILME", "SERIE", "ALL", "MOVIE", "SERIES"}, defaultValue = "TODOS", example = "TODOS"),
                    required = false
            )
            @RequestParam(name = "tipo", defaultValue = "TODOS") String mediaType,

            @Parameter(
                    name = "operador",
                    description = "Operador lógico aplicado quando múltiplas categorias são informadas: OU/OR (qualquer categoria) ou E/AND (todas simultaneamente)",
                    schema = @Schema(type = "string", allowableValues = {"OU", "OR", "E", "AND"}, defaultValue = "OU", example = "OU"),
                    required = false
            )
            @RequestParam(name = "operador", defaultValue = "OU") String operator
    ) {
        return ResponseEntity.ok(searchService.searchStreamingsByCategories(categories, region, mediaType, operator));
    }

    @Operation(
            summary = "Listar categorias suportadas",
            description = "Retorna todas as categorias válidas para filtro no parâmetro `categorias` e se suportam filmes e/ou séries."
    )
    @GetMapping("/categorias")
    public ResponseEntity<List<AvailableCategoryResponse>> listCategories() {
        return ResponseEntity.ok(searchService.listAvailableCategories());
    }
}
