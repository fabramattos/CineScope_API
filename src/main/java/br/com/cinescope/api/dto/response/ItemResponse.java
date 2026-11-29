package br.com.cinescope.api.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.math.BigDecimal;
import java.util.List;

@Builder
@JsonInclude(JsonInclude.Include.NON_EMPTY)
@Schema(description = "Resultado consolidado para uma plataforma de streaming específica")
public record ItemResponse(
        @Schema(description = "Nome da plataforma de streaming", example = "Netflix")
        String streaming,

        @Schema(description = "Modelo de acesso considerado na consulta (ex.: flatrate, free/ads)", example = "flatrate")
        String modeloMonetizacao,

        @Schema(description = "Categorias consultadas", example = "[\"Terror\", \"Suspense\"]")
        List<String> consultaCategorias,

        @Schema(description = "Quantidade total de títulos encontrados para o filtro informado", example = "384")
        Integer totalTitulos,

        @Schema(description = "Média das notas dos principais títulos populares na categoria", example = "7.14")
        Double notaMediaTopTitulos,

        @Schema(description = "Preço mensal de referência (reservado para futura persistência em banco próprio)", nullable = true)
        BigDecimal precoMensalReferencia,

        @ArraySchema(schema = @Schema(implementation = TituloDestaqueResponse.class))
        List<TituloDestaqueResponse> titulosDestaque,

        @Schema(description = "Mensagem de erro caso a consulta falhe especificamente para este streaming", nullable = true)
        String erro
) {
}
