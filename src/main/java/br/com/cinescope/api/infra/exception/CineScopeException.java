package br.com.cinescope.api.infra.exception;

import lombok.Getter;

@Getter
public class CineScopeException extends RuntimeException {

    private final ErrorCode errorCode;

    public CineScopeException(ErrorCode errorCode) {
        super(errorCode.getDefaultMessage());
        this.errorCode = errorCode;
    }

    public CineScopeException(ErrorCode errorCode, String detailedMessage) {
        super(detailedMessage);
        this.errorCode = errorCode;
    }

    public CineScopeException(ErrorCode errorCode, String detailedMessage, Throwable cause) {
        super(detailedMessage, cause);
        this.errorCode = errorCode;
    }
}
