package br.com.cinescope.api.infra.sync;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "cinescope.sync.scheduler-enabled", havingValue = "true")
public class CatalogSyncScheduler {

    private final CatalogSyncService catalogSyncService;

    @Scheduled(cron = "${cinescope.sync.cron:0 0 3 * * *}", zone = "America/Sao_Paulo")
    public void runScheduledCatalogSync() {
        if (catalogSyncService.isSyncInProgress()) {
            log.warn("Skipping scheduled catalog sync because a sync job is already running.");
            return;
        }
        log.info("Starting scheduled catalog sync.");
        catalogSyncService.syncAll();
    }
}
