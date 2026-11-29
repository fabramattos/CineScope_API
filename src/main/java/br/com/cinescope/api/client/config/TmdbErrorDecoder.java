package br.com.cinescope.api.client.config;

import br.com.cinescope.api.infra.exception.ErrorCode;
import br.com.cinescope.api.infra.exception.ExternalCommunicationException;
import feign.Response;
import feign.RetryableException;
import feign.codec.ErrorDecoder;

public class TmdbErrorDecoder implements ErrorDecoder {

    private final ErrorDecoder defaultDecoder = new Default();

    @Override
    public Exception decode(String methodKey, Response response) {
        int status = response.status();

        if (status == 401 || status == 403) {
            return new ExternalCommunicationException(
                    ErrorCode.EXTERNAL_API_AUTH_ERROR,
                    "TMDB API authentication failed (HTTP %d). Check TMDB_API_READ_TOKEN environment variable.".formatted(status)
            );
        }

        if (status == 429) {
            return new RetryableException(
                    status,
                    "TMDB API rate limit exceeded (HTTP 429).",
                    response.request().httpMethod(),
                    1000L,
                    response.request()
            );
        }

        if (status >= 500) {
            return new RetryableException(
                    status,
                    "Temporary TMDB server error (HTTP %d).".formatted(status),
                    response.request().httpMethod(),
                    500L,
                    response.request()
            );
        }

        if (status >= 400) {
            return new ExternalCommunicationException(
                    ErrorCode.EXTERNAL_API_COMMUNICATION_ERROR,
                    "TMDB request failed on '%s' (HTTP %d).".formatted(methodKey, status)
            );
        }

        return defaultDecoder.decode(methodKey, response);
    }
}
