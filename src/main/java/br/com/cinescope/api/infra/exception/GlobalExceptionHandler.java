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
    public ResponseEntity<ApiErrorMessageResponse> tratarCineScopeException(CineScopeException ex) {
        ErrorCode code = ex.getErrorCode();
        log.warn("Erro de negócio/integração [{}]: {}", code.getCodigo(), ex.getMessage());

        return ResponseEntity
                .status(code.getHttpStatus())
                .body(ApiErrorMessageResponse.builder()
                        .codigoErro(code.getCodigo())
                        .erroApi(ex.getMessage())
                        .timestamp(OffsetDateTime.now())
                        .build());
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiErrorMessageResponse> tratarParametrosAusentes(MissingServletRequestParameterException ex) {
        ErrorCode code = ErrorCode.PARAMETRO_OBRIGATORIO_AUSENTE;
        String mensagem = "Parâmetro obrigatório '%s' não informado!".formatted(ex.getParameterName());

        return ResponseEntity
                .status(code.getHttpStatus())
                .body(ApiErrorMessageResponse.builder()
                        .codigoErro(code.getCodigo())
                        .erroApi(mensagem)
                        .timestamp(OffsetDateTime.now())
                        .build());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorMessageResponse> tratarErroGenerico(Exception ex) {
        ErrorCode code = ErrorCode.ERRO_INTERNO_SERVIDOR;
        log.error("Exceção não tratada na API CineScope [{}]", code.getCodigo(), ex);

        return ResponseEntity
                .status(code.getHttpStatus())
                .body(ApiErrorMessageResponse.builder()
                        .codigoErro(code.getCodigo())
                        .erroApi(code.getMensagemPadrao())
                        .timestamp(OffsetDateTime.now())
                        .build());
    }
}
