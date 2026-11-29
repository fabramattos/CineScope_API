package br.com.cinescope.api.infra.exception;

import br.com.cinescope.api.dto.request.SearchRegion;

import java.util.Arrays;

public class InvalidRegionParameterException extends CineScopeException {

    public InvalidRegionParameterException() {
        super(
                ErrorCode.INVALID_REGION_PARAMETER,
                "Parameter 'regiao' has an invalid value! Accepted values: " + Arrays.toString(SearchRegion.values())
        );
    }
}
