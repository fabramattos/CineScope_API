package br.com.cinescope.api.infra.exception;

import lombok.Getter;

@Getter
public class CineScopeException extends RuntimeException {

    private final ErrorCode errorCode;

    public CineScopeException(ErrorCode errorCode) {
        super(errorCode.getMensagemPadrao());
        this.errorCode = errorCode;
    }

    public CineScopeException(ErrorCode errorCode, String mensagemDetalhada) {
        super(mensagemDetalhada);
        this.errorCode = errorCode;
    }

    public CineScopeException(ErrorCode errorCode, String mensagemDetalhada, Throwable cause) {
        super(mensagemDetalhada, cause);
        this.errorCode = errorCode;
    }
}
