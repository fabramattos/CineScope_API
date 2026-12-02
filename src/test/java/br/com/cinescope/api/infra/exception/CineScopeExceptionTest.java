package br.com.cinescope.api.infra.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class CineScopeExceptionTest {

    @Test
    void shouldSupportFixedMessageWithAndWithoutOriginalCause() {
        RuntimeException original = new RuntimeException("root cause");

        CineScopeException withoutCause = new CineScopeException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                ErrorCodes.MSG_INTERNAL_SERVER_ERROR
        );
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, withoutCause.getHttpStatus());
        assertEquals(ErrorCodes.MSG_INTERNAL_SERVER_ERROR, withoutCause.getMessage());
        assertNull(withoutCause.getCause());

        CineScopeException withCause = new CineScopeException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                ErrorCodes.MSG_INTERNAL_SERVER_ERROR,
                original
        );
        assertEquals(ErrorCodes.MSG_INTERNAL_SERVER_ERROR, withCause.getMessage());
        assertSame(original, withCause.getCause());
    }

    @Test
    void shouldFormatTemplateWithArgsAndTrailingOriginalCause() {
        RuntimeException original = new RuntimeException("io failure");

        ExternalCommunicationException trailingCause = new ExternalCommunicationException(
                ErrorCodes.EXTERNAL_API_COMMUNICATION_ERROR,
                ErrorCodes.ARG_TMDB,
                "discoverMovies",
                502,
                original
        );

        assertEquals(HttpStatus.BAD_GATEWAY, trailingCause.getHttpStatus());
        assertEquals("TMDB request failed on 'discoverMovies' (HTTP 502).", trailingCause.getMessage());
        assertSame(original, trailingCause.getCause());
    }

    @Test
    void shouldFormatTemplateWithLeadingOriginalCauseAndArgs() {
        RuntimeException original = new RuntimeException("unauthorized");

        ExternalCommunicationException leadingCause = new ExternalCommunicationException(
                ErrorCodes.EXTERNAL_API_AUTH_ERROR,
                original,
                ErrorCodes.ARG_TMDB,
                401
        );

        assertEquals(HttpStatus.BAD_GATEWAY, leadingCause.getHttpStatus());
        assertEquals(
                "TMDB API authentication failed (HTTP 401). Check TMDB_API_READ_TOKEN environment variable.",
                leadingCause.getMessage()
        );
        assertSame(original, leadingCause.getCause());
    }
}
