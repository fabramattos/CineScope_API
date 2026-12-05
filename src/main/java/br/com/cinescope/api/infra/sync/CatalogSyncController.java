package br.com.cinescope.api.infra.sync;

import br.com.cinescope.api.persistence.entity.CatalogSyncRunEntity;
import br.com.cinescope.api.persistence.repository.CatalogSyncRunRepository;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Hidden
@RestController
@RequestMapping("/internal/sync")
@RequiredArgsConstructor
public class CatalogSyncController {

    private static final int DEFAULT_STATUS_LIMIT = 60;
    private static final int MAX_STATUS_LIMIT = 200;

    private final CatalogSyncService catalogSyncService;
    private final CatalogSyncRunRepository syncRunRepository;
    private final CatalogSyncProperties properties;

    @PostMapping
    public ResponseEntity<Map<String, Object>> triggerSync(
            @RequestHeader(value = "X-Sync-Token", required = false) String token,
            @RequestParam(value = "platforms", required = false) List<String> platforms
    ) {
        if (!isAuthorized(token)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid or missing sync admin token"));
        }

        boolean started = (platforms == null || platforms.isEmpty())
                ? catalogSyncService.triggerAsyncSync()
                : catalogSyncService.triggerAsyncSync(platforms);
        if (!started) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("message", "Catalog sync is already running"));
        }

        return ResponseEntity.accepted()
                .body(Map.of("message", "Catalog sync started in background"));
    }

    @GetMapping("/status")
    public ResponseEntity<Object> getSyncStatus(
            @RequestHeader(value = "X-Sync-Token", required = false) String token,
            @RequestParam(value = "limit", defaultValue = "" + DEFAULT_STATUS_LIMIT) int limit
    ) {
        if (!isAuthorized(token)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid or missing sync admin token"));
        }

        int boundedLimit = Math.max(1, Math.min(MAX_STATUS_LIMIT, limit));
        List<SyncRunView> recentRuns = syncRunRepository.findRecentWithPlatform(PageRequest.of(0, boundedLimit))
                .stream()
                .map(run -> new SyncRunView(
                        run.getId(),
                        run.getPlatform().getCode(),
                        run.getRegion(),
                        run.getMediaType().name(),
                        run.getStatus().name(),
                        run.getPagesFetched(),
                        run.getTitlesUpserted(),
                        run.getTitlesRemoved(),
                        run.getStartedAt(),
                        run.getFinishedAt(),
                        run.getErrorMessage()
                ))
                .toList();

        return ResponseEntity.ok(Map.of(
                "running", catalogSyncService.isSyncInProgress(),
                "recentRuns", recentRuns
        ));
    }

    private boolean isAuthorized(String providedToken) {
        String expectedToken = properties.getAdminToken();
        if (expectedToken == null || expectedToken.isBlank() || providedToken == null || providedToken.isBlank()) {
            return false;
        }
        return MessageDigest.isEqual(
                expectedToken.trim().getBytes(StandardCharsets.UTF_8),
                providedToken.trim().getBytes(StandardCharsets.UTF_8)
        );
    }

    public record SyncRunView(
            Long id,
            String platform,
            String region,
            String mediaType,
            String status,
            int pagesFetched,
            int titlesUpserted,
            int titlesRemoved,
            OffsetDateTime startedAt,
            OffsetDateTime finishedAt,
            String errorMessage
    ) {
    }
}
