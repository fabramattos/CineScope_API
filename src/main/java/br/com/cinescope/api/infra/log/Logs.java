package br.com.cinescope.api.infra.log;

import br.com.cinescope.api.dto.request.RequestParams;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;

@Slf4j(topic = "Logs")
public final class Logs {

    private Logs() {
    }

    public static void searchStarted(RequestParams request) {
        log.info("INFO: Pesquisando streamings: {}", request);
    }

    public static void searchCompleted(RequestParams request) {
        log.info("INFO: Busca finalizada: {}", request);
    }

    public static void info(String message, int requestId) {
        log.info("INFO: {} | requestId: {}", message, requestId);
    }

    public static void warn(String nomeStreaming, int requestId, String msg, Throwable ex) {
        log.warn("WARN: {} | msg: {}{} | requestId: {}", nomeStreaming, msg, formatarDetalhesExcecao(ex), requestId);
    }

    public static void error(String nomeStreaming, int requestId, String msg, Throwable ex) {
        log.error("ERRO EXTERNO: {} | requestId: {} | msg: {}{}", nomeStreaming, requestId, msg, formatarDetalhesExcecao(ex));
    }

    private static String formatarDetalhesExcecao(Throwable ex) {
        if (ex == null) {
            return "";
        }
        if (ex instanceof FeignException feignEx) {
            String body = feignEx.contentUTF8();
            String safeBody = (body != null && !body.isBlank()) ? body : "(corpo vazio)";
            return " | HttpStatusCode: %d | ResponseBody: %s".formatted(feignEx.status(), safeBody);
        }
        return " | Causa: %s - %s".formatted(ex.getClass().getSimpleName(), ex.getMessage());
    }
}
