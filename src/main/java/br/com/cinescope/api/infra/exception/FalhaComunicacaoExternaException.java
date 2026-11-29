package br.com.cinescope.api.infra.exception;

public class FalhaComunicacaoExternaException extends CineScopeException {

    public FalhaComunicacaoExternaException(ErrorCode errorCode, String mensagemDetalhada) {
        super(errorCode, mensagemDetalhada);
    }

    public FalhaComunicacaoExternaException(ErrorCode errorCode, String mensagemDetalhada, Throwable cause) {
        super(errorCode, mensagemDetalhada, cause);
    }
}
