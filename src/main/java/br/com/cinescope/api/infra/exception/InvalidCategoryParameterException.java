package br.com.cinescope.api.infra.exception;

import br.com.cinescope.api.entity.VideoCategory;

import java.util.Arrays;
import java.util.stream.Collectors;

public class InvalidCategoryParameterException extends CineScopeException {

    public InvalidCategoryParameterException() {
        super(
                ErrorCode.INVALID_CATEGORY_PARAMETER,
                "Parameter 'categorias' is invalid or empty! Accepted values: " + availableCategories()
        );
    }

    public InvalidCategoryParameterException(String invalidCategory) {
        super(
                ErrorCode.INVALID_CATEGORY_PARAMETER,
                "Category '%s' is invalid! Accepted values: %s".formatted(invalidCategory, availableCategories())
        );
    }

    private static String availableCategories() {
        return Arrays.stream(VideoCategory.values())
                .map(Enum::name)
                .collect(Collectors.joining(", "));
    }
}
