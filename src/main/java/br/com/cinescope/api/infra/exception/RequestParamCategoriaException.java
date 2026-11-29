package br.com.cinescope.api.infra.exception;

import br.com.cinescope.api.entity.CategoriaVideo;

import java.util.Arrays;
import java.util.stream.Collectors;

public class RequestParamCategoriaException extends CineScopeException {

    public RequestParamCategoriaException() {
        super(
                ErrorCode.PARAMETRO_CATEGORIA_INVALIDO,
                "Parâmetro 'categorias' inválido ou vazio! Valores aceitos: " + categoriasDisponiveis()
        );
    }

    public RequestParamCategoriaException(String categoriaInvalida) {
        super(
                ErrorCode.PARAMETRO_CATEGORIA_INVALIDO,
                "Categoria '%s' inválida! Valores aceitos: %s".formatted(categoriaInvalida, categoriasDisponiveis())
        );
    }

    private static String categoriasDisponiveis() {
        return Arrays.stream(CategoriaVideo.values())
                .map(Enum::name)
                .collect(Collectors.joining(", "));
    }
}
