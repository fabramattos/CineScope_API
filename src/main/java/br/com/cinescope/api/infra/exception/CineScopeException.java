package br.com.cinescope.api.infra.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class CineScopeException extends RuntimeException {

    private final HttpStatus httpStatus;

    public CineScopeException(HttpStatus httpStatus, String message) {
        super(message);
        this.httpStatus = httpStatus;
    }

    public CineScopeException(HttpStatus httpStatus, String message, Throwable cause) {
        super(message, cause);
        this.httpStatus = httpStatus;
    }

    public CineScopeException(HttpStatus httpStatus, String messageTemplate, Object... args) {
        super(formatMessage(messageTemplate, stripTrailingThrowable(args)), extractTrailingThrowable(args));
        this.httpStatus = httpStatus;
    }

    public CineScopeException(HttpStatus httpStatus, String messageTemplate, Throwable cause, Object... args) {
        super(formatMessage(messageTemplate, args), cause);
        this.httpStatus = httpStatus;
    }

    private static Throwable extractTrailingThrowable(Object... args) {
        if (args != null && args.length > 0 && args[args.length - 1] instanceof Throwable throwable) {
            return throwable;
        }
        return null;
    }

    private static Object[] stripTrailingThrowable(Object... args) {
        if (args != null && args.length > 0 && args[args.length - 1] instanceof Throwable) {
            return java.util.Arrays.copyOf(args, args.length - 1);
        }
        return args;
    }

    private static String formatMessage(String template, Object... args) {
        if (template == null || args == null || args.length == 0) {
            return template;
        }
        return template.formatted(args);
    }
}
