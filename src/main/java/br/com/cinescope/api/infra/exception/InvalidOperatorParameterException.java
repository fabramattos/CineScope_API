package br.com.cinescope.api.infra.exception;

import br.com.cinescope.api.entity.CategoryOperator;

import java.util.Arrays;

public class InvalidOperatorParameterException extends CineScopeException {

    public InvalidOperatorParameterException() {
        super(
                ErrorCode.INVALID_OPERATOR_PARAMETER,
                "Parameter 'operador' has an invalid value! Accepted values: " + Arrays.toString(CategoryOperator.values())
        );
    }
}
