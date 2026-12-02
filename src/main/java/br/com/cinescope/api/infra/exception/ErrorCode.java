package br.com.cinescope.api.infra.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    INVALID_CATEGORY_PARAMETER(
            "CS_001",
            HttpStatus.BAD_REQUEST,
            "Parameter 'categorias' is invalid or empty!"
    ),
    INVALID_REGION_PARAMETER(
            "CS_002",
            HttpStatus.BAD_REQUEST,
            "Parameter 'regiao' has an invalid value!"
    ),
    INVALID_MEDIA_TYPE_PARAMETER(
            "CS_003",
            HttpStatus.BAD_REQUEST,
            "Parameter 'tipo' has an invalid value!"
    ),
    MISSING_REQUIRED_PARAMETER(
            "CS_004",
            HttpStatus.BAD_REQUEST,
            "Required parameter is missing!"
    ),
    EXTERNAL_API_AUTH_ERROR(
            "CS_005",
            HttpStatus.BAD_GATEWAY,
            "Authentication failed while querying external streaming data provider."
    ),
    EXTERNAL_API_RATE_LIMIT(
            "CS_006",
            HttpStatus.TOO_MANY_REQUESTS,
            "Rate limit exceeded on external streaming data provider."
    ),
    EXTERNAL_API_COMMUNICATION_ERROR(
            "CS_007",
            HttpStatus.BAD_GATEWAY,
            "Communication failure with external streaming data provider."
    ),
    INVALID_OPERATOR_PARAMETER(
            "CS_008",
            HttpStatus.BAD_REQUEST,
            "Parameter 'operador' has an invalid value!"
    ),
    INVALID_SORT_PARAMETER(
            "CS_009",
            HttpStatus.BAD_REQUEST,
            "Parameter 'ordenacao' has an invalid value!"
    ),
    INVALID_YEAR_PARAMETER(
            "CS_010",
            HttpStatus.BAD_REQUEST,
            "Parameters 'anoInicio' and 'anoFim' must define a valid year range!"
    ),
    INTERNAL_SERVER_ERROR(
            "CS_999",
            HttpStatus.INTERNAL_SERVER_ERROR,
            "Unexpected internal server error in CineScope API."
    );

    private final String code;
    private final HttpStatus httpStatus;
    private final String defaultMessage;
}
