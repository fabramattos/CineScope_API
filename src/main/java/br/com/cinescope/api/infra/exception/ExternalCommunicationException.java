package br.com.cinescope.api.infra.exception;

public class ExternalCommunicationException extends CineScopeException {

    public ExternalCommunicationException(ErrorCode errorCode, String detailedMessage) {
        super(errorCode, detailedMessage);
    }

    public ExternalCommunicationException(ErrorCode errorCode, String detailedMessage, Throwable cause) {
        super(errorCode, detailedMessage, cause);
    }
}
