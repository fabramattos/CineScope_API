package br.com.cinescope.api.controller;

import br.com.cinescope.api.dto.response.ApiErrorMessageResponse;
import br.com.cinescope.api.dto.response.CategoriaDisponivelResponse;
import br.com.cinescope.api.dto.response.ResultsResponse;
import br.com.cinescope.api.service.BuscaService;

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
@Tag(name = "Busca de Streamings",
    description = "Endpoints para comparação de catálogos de vídeo por categorias entre streamings")
public class BuscaController {

  private final BuscaService service;

  @Operation(summary = "Comparar streamings por categorias",
      description = "Consulta e ranqueia os streamings configurados (Netflix e Amazon Prime Video na Fase 1) com base nas categorias informadas (ex.: TERROR, DOCUMENTARIO, ACAO, AVENTURA).")
  @ApiResponses(value = {
      @ApiResponse(
          responseCode = "200",
          description = "Busca comparativa executada com sucesso",
          content = @Content(
              mediaType = "application/json",
              schema = @Schema(implementation = ResultsResponse.class))),
      @ApiResponse(
          responseCode = "400",
          description = "Parâmetros inválidos ou obrigatórios ausentes",
          content = @Content(
              mediaType = "application/json",
              schema = @Schema(implementation = ApiErrorMessageResponse.class))),
      @ApiResponse(
          responseCode = "500",
          description = "Erro interno no servidor",
          content = @Content(
              mediaType = "application/json",
              schema = @Schema(implementation = ApiErrorMessageResponse.class)))
  })
  @GetMapping("/streamings")
  public ResponseEntity<ResultsResponse> buscarStreamings(
      @Parameter(
          name = "categorias",
          description = "Categorias separadas por vírgula (aceita com ou sem acento). Exemplos: `TERROR`, `DOCUMENTARIO,ACAO`",
          example = "TERROR,SUSPENSE",
          required = true)
      @RequestParam String categorias,

      @Parameter(
          name = "regiao",
          description = "Código do país/mercado para consulta de disponibilidade",
          schema = @Schema(type = "string", allowableValues = {"BR", "US"}, defaultValue = "BR", example = "BR"),
          required = false)
      @RequestParam(defaultValue = "BR") String regiao,

      @Parameter(
          name = "tipo",
          description = "Tipo de mídia considerado na busca",
          schema = @Schema(type = "string", allowableValues = {"TODOS", "FILME", "SERIE"}, defaultValue = "TODOS",
              example = "TODOS"),
          required = false)
      @RequestParam(defaultValue = "TODOS") String tipo) {
    return ResponseEntity.ok(service.buscarStreamingsPorCategorias(categorias, regiao, tipo));
  }

  @Operation(
      summary = "Listar categorias suportadas",
      description = "Retorna todas as categorias válidas para filtro no parâmetro `categorias` e se suportam filmes e/ou séries."
  )
  @GetMapping("/categorias")
  public ResponseEntity<List<CategoriaDisponivelResponse>> listarCategorias() {
    return ResponseEntity.ok(service.listarCategoriasDisponiveis());
  }
}
