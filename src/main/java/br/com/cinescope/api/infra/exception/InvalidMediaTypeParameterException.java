package br.com.cinescope.api.infra.exception;

import br.com.cinescope.api.entity.MediaType;

import java.util.Arrays;

public class InvalidMediaTypeParameterException extends CineScopeException {

    public InvalidMediaTypeParameterException() {
        super(
                ErrorCode.INVALID_MEDIA_TYPE_PARAMETER,
                "Parameter 'tipo' has an invalid value! Accepted values: " + Arrays.toString(MediaType.values())
        );
    }
}
