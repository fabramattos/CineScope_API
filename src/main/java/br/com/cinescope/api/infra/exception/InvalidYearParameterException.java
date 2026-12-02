package br.com.cinescope.api.infra.exception;

public class InvalidYearParameterException extends CineScopeException {

    public InvalidYearParameterException(String message) {
        super(ErrorCode.INVALID_YEAR_PARAMETER, message);
    }
}
