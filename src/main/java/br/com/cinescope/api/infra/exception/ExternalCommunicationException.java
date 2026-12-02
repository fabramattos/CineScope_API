package br.com.cinescope.api.infra.exception;

import org.springframework.http.HttpStatus;

public class ExternalCommunicationException extends CineScopeException {

    public ExternalCommunicationException(String message) {
        super(HttpStatus.BAD_GATEWAY, message);
    }

    public ExternalCommunicationException(String message, Throwable cause) {
        super(HttpStatus.BAD_GATEWAY, message, cause);
    }

    public ExternalCommunicationException(String messageTemplate, Object... args) {
        super(HttpStatus.BAD_GATEWAY, messageTemplate, args);
    }

    public ExternalCommunicationException(String messageTemplate, Throwable cause, Object... args) {
        super(HttpStatus.BAD_GATEWAY, messageTemplate, cause, args);
    }
}
