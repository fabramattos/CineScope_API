package br.com.cinescope.api.infra.exception;

import br.com.cinescope.api.dto.response.ApiErrorMessageResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.OffsetDateTime;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(CineScopeException.class)
    public ResponseEntity<ApiErrorMessageResponse> handleCineScopeException(CineScopeException ex) {
        ErrorCode code = ex.getErrorCode();
        log.warn("Business/integration error [{}]: {}", code.getCode(), ex.getMessage());

        return ResponseEntity
                .status(code.getHttpStatus())
                .body(ApiErrorMessageResponse.builder()
                        .errorCode(code.getCode())
                        .errorMessage(ex.getMessage())
                        .timestamp(OffsetDateTime.now())
                        .build());
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiErrorMessageResponse> handleMissingParams(MissingServletRequestParameterException ex) {
        ErrorCode code = ErrorCode.MISSING_REQUIRED_PARAMETER;
        String message = "Required parameter '%s' was not provided!".formatted(ex.getParameterName());

        return ResponseEntity
                .status(code.getHttpStatus())
                .body(ApiErrorMessageResponse.builder()
                        .errorCode(code.getCode())
                        .errorMessage(message)
                        .timestamp(OffsetDateTime.now())
                        .build());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorMessageResponse> handleGenericException(Exception ex) {
        ErrorCode code = ErrorCode.INTERNAL_SERVER_ERROR;
        log.error("Unhandled exception in CineScope API [{}]", code.getCode(), ex);

        return ResponseEntity
                .status(code.getHttpStatus())
                .body(ApiErrorMessageResponse.builder()
                        .errorCode(code.getCode())
                        .errorMessage(code.getDefaultMessage())
                        .timestamp(OffsetDateTime.now())
                        .build());
    }
}
