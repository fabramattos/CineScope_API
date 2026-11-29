package br.com.cinescope.api.infra.exception;

import br.com.cinescope.api.dto.request.RequestRegiao;

import java.util.Arrays;

public class RequestParamRegiaoException extends CineScopeException {

    public RequestParamRegiaoException() {
        super(
                ErrorCode.PARAMETRO_REGIAO_INVALIDO,
                "Parâmetro 'regiao' com valor inválido! Valores válidos: " + Arrays.toString(RequestRegiao.values())
        );
    }
}
