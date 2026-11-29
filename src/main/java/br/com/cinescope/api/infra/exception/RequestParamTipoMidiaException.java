package br.com.cinescope.api.infra.exception;

import br.com.cinescope.api.entity.TipoMidia;

import java.util.Arrays;

public class RequestParamTipoMidiaException extends CineScopeException {

    public RequestParamTipoMidiaException() {
        super(
                ErrorCode.PARAMETRO_TIPO_MIDIA_INVALIDO,
                "Parâmetro 'tipo' com valor inválido! Valores válidos: " + Arrays.toString(TipoMidia.values())
        );
    }
}
