package br.com.cinescope.api.infra.exception;

import br.com.cinescope.api.entity.SortOption;

import java.util.Arrays;

public class InvalidSortParameterException extends CineScopeException {

    public InvalidSortParameterException() {
        super(
                ErrorCode.INVALID_SORT_PARAMETER,
                "Parameter 'ordenacao' has an invalid value! Accepted values: " + Arrays.toString(SortOption.values())
        );
    }
}
