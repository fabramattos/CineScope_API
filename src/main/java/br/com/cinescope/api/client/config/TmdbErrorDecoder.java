package br.com.cinescope.api.client.config;

import br.com.cinescope.api.infra.exception.ErrorCode;
import br.com.cinescope.api.infra.exception.FalhaComunicacaoExternaException;
import feign.Response;
import feign.RetryableException;
import feign.codec.ErrorDecoder;

public class TmdbErrorDecoder implements ErrorDecoder {

    private final ErrorDecoder defaultDecoder = new Default();

    @Override
    public Exception decode(String methodKey, Response response) {
        int status = response.status();

        if (status == 401 || status == 403) {
            return new FalhaComunicacaoExternaException(
                    ErrorCode.ERRO_AUTENTICACAO_API_EXTERNA,
                    "Falha de autenticação na API do TMDB (HTTP %d). Verifique a variável TMDB_API_READ_TOKEN.".formatted(status)
            );
        }

        if (status == 429) {
            return new RetryableException(
                    status,
                    "Limite de requisições da API TMDB excedido (HTTP 429).",
                    response.request().httpMethod(),
                    1000L,
                    response.request()
            );
        }

        if (status >= 500) {
            return new RetryableException(
                    status,
                    "Erro temporário no servidor TMDB (HTTP %d).".formatted(status),
                    response.request().httpMethod(),
                    500L,
                    response.request()
            );
        }

        if (status >= 400) {
            return new FalhaComunicacaoExternaException(
                    ErrorCode.ERRO_COMUNICACAO_API_EXTERNA,
                    "Erro na requisição para o TMDB em '%s' (HTTP %d).".formatted(methodKey, status)
            );
        }

        return defaultDecoder.decode(methodKey, response);
    }
}
