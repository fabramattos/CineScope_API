package br.com.cinescope.api.infra.exception;

import br.com.cinescope.api.dto.response.ApiErrorMessageResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.Set;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Set<String> YEAR_FIELDS = Set.of(
            "yearFrom", "yearTo", "anoInicio", "anoFim", "yearRangeValid", "yearWithinCurrentHorizon"
    );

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

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorMessageResponse> handleValidationErrors(MethodArgumentNotValidException ex) {
        FieldError fieldError = ex.getBindingResult().getFieldErrors().stream()
                .min(Comparator
                        .comparing((FieldError err) -> isCrossFieldYearConstraint(err.getField()))
                        .thenComparing(err -> !"NotNull".equals(err.getCode()))
                        .thenComparing(FieldError::getField)
                        .thenComparing(err -> err.getCode() != null ? err.getCode() : ""))
                .orElse(null);

        ErrorCode code = resolveErrorCode(fieldError);
        String message = resolveErrorMessage(fieldError, code);

        log.warn("Request validation error [{}]: {}", code.getCode(), message);

        return ResponseEntity
                .status(code.getHttpStatus())
                .body(ApiErrorMessageResponse.builder()
                        .errorCode(code.getCode())
                        .errorMessage(message)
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

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorMessageResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String paramName = ex.getName();
        ErrorCode code = ("anoInicio".equals(paramName) || "anoFim".equals(paramName))
                ? ErrorCode.INVALID_YEAR_PARAMETER
                : ErrorCode.MISSING_REQUIRED_PARAMETER;
        String message = "Parameter '%s' has an invalid format!".formatted(paramName);

        return ResponseEntity
                .status(code.getHttpStatus())
                .body(ApiErrorMessageResponse.builder()
                        .errorCode(code.getCode())
                        .errorMessage(message)
                        .timestamp(OffsetDateTime.now())
                        .build());
    }

    private boolean isCrossFieldYearConstraint(String field) {
        return "yearRangeValid".equals(field) || "yearWithinCurrentHorizon".equals(field);
    }

    private ErrorCode resolveErrorCode(FieldError fieldError) {
        if (fieldError == null) {
            return ErrorCode.MISSING_REQUIRED_PARAMETER;
        }
        String field = fieldError.getField();
        if ("categories".equals(field) || "categorias".equals(field)) {
            return "NotNull".equals(fieldError.getCode())
                    ? ErrorCode.MISSING_REQUIRED_PARAMETER
                    : ErrorCode.INVALID_CATEGORY_PARAMETER;
        }
        if (YEAR_FIELDS.contains(field)) {
            return ErrorCode.INVALID_YEAR_PARAMETER;
        }
        return ErrorCode.MISSING_REQUIRED_PARAMETER;
    }

    private String resolveErrorMessage(FieldError fieldError, ErrorCode code) {
        if (fieldError == null) {
            return code.getDefaultMessage();
        }
        if (fieldError.isBindingFailure()) {
            String queryParam = switch (fieldError.getField()) {
                case "yearFrom" -> "anoInicio";
                case "yearTo" -> "anoFim";
                default -> fieldError.getField();
            };
            return "Parameter '%s' must be a valid integer!".formatted(queryParam);
        }
        return fieldError.getDefaultMessage() != null ? fieldError.getDefaultMessage() : code.getDefaultMessage();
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
