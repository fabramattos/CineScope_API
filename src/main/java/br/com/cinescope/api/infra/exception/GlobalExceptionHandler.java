package br.com.cinescope.api.infra.exception;

import br.com.cinescope.api.dto.response.ApiErrorMessageResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ResolvableType;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.BindParam;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.InvalidFormatException;

import java.lang.reflect.Field;
import java.lang.reflect.RecordComponent;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(CineScopeException.class)
    public ResponseEntity<ApiErrorMessageResponse> handleCineScopeException(CineScopeException ex) {
        HttpStatus status = ex.getHttpStatus();
        log.warn("Business/integration error [{}]: {}", status.value(), ex.getMessage());

        return buildErrorResponse(status, ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorMessageResponse> handleValidationErrors(MethodArgumentNotValidException ex) {
        BindingResult bindingResult = ex.getBindingResult();
        Class<?> targetClass = bindingResult.getTarget() != null
                ? bindingResult.getTarget().getClass()
                : ex.getParameter().getParameterType();

        FieldError fieldError = bindingResult.getFieldErrors().stream()
                .min(Comparator
                        .comparing((FieldError err) -> isCrossFieldYearConstraint(err.getField()))
                        .thenComparing(err -> !"NotNull".equals(err.getCode()))
                        .thenComparing(FieldError::getField)
                        .thenComparing(err -> err.getCode() != null ? err.getCode() : ""))
                .orElse(null);

        String message = resolveValidationMessage(fieldError, bindingResult, targetClass);

        log.warn("Request validation error [{}]: {}", HttpStatus.BAD_REQUEST.value(), message);
        return buildErrorResponse(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiErrorMessageResponse> handleMissingParams(MissingServletRequestParameterException ex) {
        String message = ErrorCodes.MISSING_PARAMETER.formatted(ex.getParameterName());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorMessageResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        Class<?> requiredType = ex.getRequiredType();
        String message = (requiredType != null && requiredType.isEnum())
                ? buildInvalidEnumMessage(ex.getName(), ex.getValue(), requiredType)
                : ErrorCodes.INVALID_FORMAT.formatted(ex.getName());

        log.warn("Parameter type mismatch [{}]: {}", HttpStatus.BAD_REQUEST.value(), message);
        return buildErrorResponse(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorMessageResponse> handleUnreadableMessage(HttpMessageNotReadableException ex) {
        CineScopeException cineScopeEx = findCause(ex, CineScopeException.class);
        if (cineScopeEx != null) {
            return handleCineScopeException(cineScopeEx);
        }

        InvalidFormatException invalidFormatEx = findCause(ex, InvalidFormatException.class);
        if (invalidFormatEx != null
                && invalidFormatEx.getTargetType() != null
                && invalidFormatEx.getTargetType().isEnum()) {
            String fieldName = extractJsonFieldPath(invalidFormatEx);
            String message = buildInvalidEnumMessage(
                    fieldName,
                    invalidFormatEx.getValue(),
                    invalidFormatEx.getTargetType()
            );
            log.warn("JSON enum deserialization error [{}]: {}", HttpStatus.BAD_REQUEST.value(), message);
            return buildErrorResponse(HttpStatus.BAD_REQUEST, message);
        }

        log.warn("Malformed request body [{}]: {}", HttpStatus.BAD_REQUEST.value(), ex.getMessage());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ErrorCodes.MSG_MALFORMED_REQUEST_BODY);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiErrorMessageResponse> handleNoResourceFound(NoResourceFoundException ex) {
        String path = "/" + ex.getResourcePath().replaceFirst("^/+", "");
        String message = ErrorCodes.RESOURCE_NOT_FOUND.formatted(path);
        log.warn("Resource not found [{}]: {}", HttpStatus.NOT_FOUND.value(), message);
        return buildErrorResponse(HttpStatus.NOT_FOUND, message);
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<ApiErrorMessageResponse> handleNoHandlerFound(NoHandlerFoundException ex) {
        String message = ErrorCodes.RESOURCE_NOT_FOUND.formatted(ex.getRequestURL());
        log.warn("Endpoint not found [{}]: {}", HttpStatus.NOT_FOUND.value(), message);
        return buildErrorResponse(HttpStatus.NOT_FOUND, message);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiErrorMessageResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        String message = ErrorCodes.METHOD_NOT_ALLOWED.formatted(ex.getMethod());
        log.warn("Method not allowed [{}]: {}", HttpStatus.METHOD_NOT_ALLOWED.value(), message);
        return buildErrorResponse(HttpStatus.METHOD_NOT_ALLOWED, message);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorMessageResponse> handleGenericException(Exception ex) {
        log.error("Unhandled exception in CineScope API [{}]", HttpStatus.INTERNAL_SERVER_ERROR.value(), ex);
        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCodes.MSG_INTERNAL_SERVER_ERROR);
    }

    private ResponseEntity<ApiErrorMessageResponse> buildErrorResponse(HttpStatus status, String message) {
        return ResponseEntity
                .status(status)
                .body(ApiErrorMessageResponse.builder()
                        .status(status.value())
                        .errorMessage(message)
                        .timestamp(OffsetDateTime.now())
                        .build());
    }

    private boolean isCrossFieldYearConstraint(String field) {
        return "yearRangeValid".equals(field) || "yearWithinCurrentHorizon".equals(field);
    }

    private String resolveValidationMessage(
            FieldError fieldError,
            BindingResult bindingResult,
            Class<?> targetClass
    ) {
        if (fieldError == null) {
            return ErrorCodes.MSG_INVALID_PARAMETER;
        }
        if (fieldError.isBindingFailure()) {
            String paramName = resolveQueryParamName(targetClass, fieldError.getField());
            Class<?> expectedType = resolveExpectedElementType(targetClass, fieldError.getField(), bindingResult);
            if (expectedType != null && expectedType.isEnum()) {
                return buildInvalidEnumMessage(paramName, fieldError.getRejectedValue(), expectedType);
            }
            if (expectedType != null && (Integer.class.equals(expectedType) || int.class.equals(expectedType))) {
                return ErrorCodes.INVALID_INTEGER.formatted(paramName);
            }
            return ErrorCodes.INVALID_FIELD_VALUE.formatted(paramName);
        }
        if (fieldError.getDefaultMessage() != null) {
            return fieldError.getDefaultMessage();
        }
        return ("NotNull".equals(fieldError.getCode()) && !fieldError.getField().contains("["))
                ? ErrorCodes.MSG_MISSING_REQUIRED_PARAMETER
                : ErrorCodes.MSG_INVALID_PARAMETER;
    }

    private String resolveQueryParamName(Class<?> targetClass, String fieldName) {
        if (targetClass == null) {
            return fieldName;
        }
        if (targetClass.isRecord()) {
            for (RecordComponent component : targetClass.getRecordComponents()) {
                BindParam bindParam = component.getAnnotation(BindParam.class);
                if (component.getName().equals(fieldName) && bindParam != null) {
                    return bindParam.value();
                }
                if (bindParam != null && bindParam.value().equals(fieldName)) {
                    return bindParam.value();
                }
            }
        }
        return fieldName;
    }

    private Class<?> resolveExpectedElementType(Class<?> targetClass, String fieldName, BindingResult bindingResult) {
        if (targetClass != null) {
            if (targetClass.isRecord()) {
                for (RecordComponent component : targetClass.getRecordComponents()) {
                    BindParam bindParam = component.getAnnotation(BindParam.class);
                    boolean matches = component.getName().equals(fieldName)
                            || (bindParam != null && bindParam.value().equals(fieldName));
                    if (matches) {
                        return unwrapCollectionElementType(
                                component.getType(),
                                ResolvableType.forType(component.getGenericType())
                        );
                    }
                }
            }
            for (Field field : targetClass.getDeclaredFields()) {
                BindParam bindParam = field.getAnnotation(BindParam.class);
                boolean matches = field.getName().equals(fieldName)
                        || (bindParam != null && bindParam.value().equals(fieldName));
                if (matches) {
                    return unwrapCollectionElementType(
                            field.getType(),
                            ResolvableType.forField(field)
                    );
                }
            }
        }
        return bindingResult.getFieldType(fieldName);
    }

    private Class<?> unwrapCollectionElementType(Class<?> rawType, ResolvableType resolvableType) {
        if (Collection.class.isAssignableFrom(rawType)) {
            Class<?> generic = resolvableType.asCollection().resolveGeneric(0);
            if (generic != null) {
                return generic;
            }
        }
        return rawType;
    }

    private String buildInvalidEnumMessage(String fieldName, Object rejectedValue, Class<?> enumType) {
        List<String> acceptedValues = Arrays.stream(enumType.getEnumConstants())
                .map(constant -> ((Enum<?>) constant).name())
                .toList();
        return ErrorCodes.INVALID_ENUM_VALUE
                .formatted(formatRejectedValue(rejectedValue), fieldName, acceptedValues);
    }

    private String formatRejectedValue(Object rejectedValue) {
        if (rejectedValue == null) {
            return "null";
        }
        if (rejectedValue instanceof String[] array) {
            return String.join(",", array);
        }
        return Objects.toString(rejectedValue);
    }

    private String extractJsonFieldPath(InvalidFormatException ex) {
        if (ex.getPath() == null || ex.getPath().isEmpty()) {
            return ErrorCodes.ARG_REQUEST;
        }
        String path = ex.getPath().stream()
                .map(JacksonException.Reference::getPropertyName)
                .filter(Objects::nonNull)
                .collect(Collectors.joining("."));
        return path.isBlank() ? ErrorCodes.ARG_REQUEST : path;
    }

    private <T extends Throwable> T findCause(Throwable throwable, Class<T> targetType) {
        Throwable current = throwable;
        while (current != null) {
            if (targetType.isInstance(current)) {
                return targetType.cast(current);
            }
            current = current.getCause();
        }
        return null;
    }
}
