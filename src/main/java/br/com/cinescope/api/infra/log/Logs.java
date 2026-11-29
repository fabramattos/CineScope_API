package br.com.cinescope.api.infra.log;

import br.com.cinescope.api.dto.request.SearchRequestParams;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;

@Slf4j(topic = "Logs")
public final class Logs {

    private Logs() {
    }

    public static void searchStarted(SearchRequestParams request) {
        log.info("INFO: Searching streaming platforms: {}", request);
    }

    public static void searchCompleted(SearchRequestParams request) {
        log.info("INFO: Search completed: {}", request);
    }

    public static void info(String message, int requestId) {
        log.info("INFO: {} | requestId: {}", message, requestId);
    }

    public static void warn(String streamingName, int requestId, String msg, Throwable ex) {
        log.warn("WARN: {} | msg: {}{} | requestId: {}", streamingName, msg, formatExceptionDetails(ex), requestId);
    }

    public static void error(String streamingName, int requestId, String msg, Throwable ex) {
        log.error("EXTERNAL ERROR: {} | requestId: {} | msg: {}{}", streamingName, requestId, msg, formatExceptionDetails(ex));
    }

    private static String formatExceptionDetails(Throwable ex) {
        if (ex == null) {
            return "";
        }
        if (ex instanceof FeignException feignEx) {
            String body = feignEx.contentUTF8();
            String safeBody = (body != null && !body.isBlank()) ? body : "(empty body)";
            return " | HttpStatusCode: %d | ResponseBody: %s".formatted(feignEx.status(), safeBody);
        }
        return " | Cause: %s - %s".formatted(ex.getClass().getSimpleName(), ex.getMessage());
    }
}
