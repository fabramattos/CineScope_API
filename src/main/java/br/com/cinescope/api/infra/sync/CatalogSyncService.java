package br.com.cinescope.api.infra.sync;

import br.com.cinescope.api.client.api.TmdbClient;
import br.com.cinescope.api.client.dto.tmdb.TmdbDiscoverQueryParams;
import br.com.cinescope.api.client.dto.tmdb.TmdbDiscoverResponse;
import br.com.cinescope.api.client.dto.tmdb.TmdbTitleItemDto;
import br.com.cinescope.api.dto.request.SearchRegion;
import br.com.cinescope.api.entity.MediaType;
import br.com.cinescope.api.infra.configuration.RedisCacheConfig;
import br.com.cinescope.api.persistence.entity.CatalogSyncRunEntity;
import br.com.cinescope.api.persistence.entity.CategoryEntity;
import br.com.cinescope.api.persistence.entity.StreamingPlatformEntity;
import br.com.cinescope.api.persistence.repository.CatalogSyncRunRepository;
import br.com.cinescope.api.persistence.repository.CategoryRepository;
import br.com.cinescope.api.persistence.repository.StreamingPlatformRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
@RequiredArgsConstructor
public class CatalogSyncService {

    static final int TMDB_MAX_PAGES = 500;
    private static final String MOVIE_SORT_ASC = "primary_release_date.asc";
    private static final String TV_SORT_ASC = "first_air_date.asc";
    private static final LocalDate MIN_DISCOVERY_PROBE_DATE = LocalDate.of(1880, 1, 1);

    private final TmdbClient tmdbClient;
    private final StreamingPlatformRepository platformRepository;
    private final CategoryRepository categoryRepository;
    private final CatalogSyncRunRepository syncRunRepository;
    private final CatalogSyncJdbcWriter jdbcWriter;
    private final CatalogSyncProperties properties;
    private final ObjectProvider<CacheManager> cacheManagerProvider;

    private final AtomicBoolean syncInProgress = new AtomicBoolean(false);

    public boolean isSyncInProgress() {
        return syncInProgress.get();
    }

    public boolean triggerAsyncSync() {
        return triggerAsyncSync(null);
    }

    public boolean triggerAsyncSync(List<String> platformCodes) {
        if (!syncInProgress.compareAndSet(false, true)) {
            return false;
        }
        List<String> normalizedCodes = normalizePlatformCodes(platformCodes);
        Thread.startVirtualThread(() -> {
            try {
                executeSyncAll(normalizedCodes);
            } finally {
                syncInProgress.set(false);
            }
        });
        return true;
    }

    public SyncSummary syncAll() {
        return syncPlatforms(null);
    }

    public SyncSummary syncPlatforms(List<String> platformCodes) {
        if (!syncInProgress.compareAndSet(false, true)) {
            throw new IllegalStateException("Catalog sync is already running");
        }
        try {
            return executeSyncAll(normalizePlatformCodes(platformCodes));
        } finally {
            syncInProgress.set(false);
        }
    }

    private SyncSummary executeSyncAll(List<String> platformCodes) {
        List<StreamingPlatformEntity> platforms = (platformCodes == null || platformCodes.isEmpty())
                ? platformRepository.findAllByActiveTrueOrderByIdAsc()
                : platformRepository.findAllByActiveTrueAndCodeInOrderByIdAsc(platformCodes);
        List<CategoryEntity> categories = categoryRepository.findAll();

        Map<Integer, List<Short>> movieGenreMap = buildGenreMap(categories, true);
        Map<Integer, List<Short>> tvGenreMap = buildGenreMap(categories, false);

        int succeededRuns = 0;
        int failedRuns = 0;
        int totalTitlesUpserted = 0;
        int totalTitlesRemoved = 0;

        for (StreamingPlatformEntity platform : platforms) {
            for (SearchRegion region : properties.getRegions()) {
                for (MediaType mediaType : List.of(MediaType.MOVIE, MediaType.SERIES)) {
                    Map<Integer, List<Short>> genreMap = mediaType == MediaType.MOVIE ? movieGenreMap : tvGenreMap;
                    CatalogSyncRunEntity run = syncCatalog(platform, region, mediaType, genreMap);
                    if (run.getStatus() == CatalogSyncRunEntity.Status.SUCCESS) {
                        succeededRuns++;
                        totalTitlesUpserted += run.getTitlesUpserted();
                        totalTitlesRemoved += run.getTitlesRemoved();
                    } else {
                        failedRuns++;
                    }
                }
            }
        }

        if (succeededRuns > 0) {
            evictSearchCaches();
        }

        SyncSummary summary = new SyncSummary(succeededRuns, failedRuns, totalTitlesUpserted, totalTitlesRemoved);
        log.info("Catalog sync finished: {}", summary);
        return summary;
    }

    private List<String> normalizePlatformCodes(List<String> platformCodes) {
        if (platformCodes == null || platformCodes.isEmpty()) {
            return List.of();
        }
        return platformCodes.stream()
                .filter(code -> code != null && !code.isBlank())
                .map(code -> code.trim().toUpperCase())
                .distinct()
                .toList();
    }

    CatalogSyncRunEntity syncCatalog(
            StreamingPlatformEntity platform,
            SearchRegion region,
            MediaType mediaType,
            Map<Integer, List<Short>> genreMap
    ) {
        OffsetDateTime runStartedAt = OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
        CatalogSyncRunEntity run = syncRunRepository.save(CatalogSyncRunEntity.builder()
                .platform(platform)
                .region(region.getValue())
                .mediaType(mediaType)
                .status(CatalogSyncRunEntity.Status.RUNNING)
                .pagesFetched(0)
                .titlesUpserted(0)
                .titlesRemoved(0)
                .startedAt(runStartedAt)
                .build());

        AtomicInteger pagesFetched = new AtomicInteger(0);
        AtomicInteger titlesUpserted = new AtomicInteger(0);

        try {
            log.info("Starting catalog sync for platform={} region={} type={}",
                    platform.getCode(), region.getValue(), mediaType);

            TmdbDiscoverResponse initialResponse = fetchPage(platform, region, mediaType, null, null, 1, pagesFetched);
            if (initialResponse != null && safeInt(initialResponse.getTotalResults()) > 0) {
                int totalPages = safeInt(initialResponse.getTotalPages());

                if (totalPages <= TMDB_MAX_PAGES) {
                    persistResponsePage(platform, region, mediaType, initialResponse, runStartedAt, genreMap, titlesUpserted);
                    for (int page = 2; page <= totalPages; page++) {
                        TmdbDiscoverResponse pageResponse = fetchPage(platform, region, mediaType, null, null, page, pagesFetched);
                        persistResponsePage(platform, region, mediaType, pageResponse, runStartedAt, genreMap, titlesUpserted);
                    }
                } else {
                    LocalDate minDate = resolveMinimumReleaseDate(platform, region, mediaType, pagesFetched);
                    LocalDate maxDate = LocalDate.now(ZoneOffset.UTC).plusYears(1);
                    log.info("Catalog exceeded {} pages ({} pages) for platform={} region={} type={}. Splitting range [{}..{}]",
                            TMDB_MAX_PAGES, totalPages, platform.getCode(), region.getValue(), mediaType, minDate, maxDate);

                    syncDateRange(
                            platform, region, mediaType,
                            minDate, maxDate,
                            runStartedAt, genreMap, pagesFetched, titlesUpserted
                    );
                }
            }

            int removed = deleteStaleCatalogEntries(platform.getId(), region, mediaType, runStartedAt);

            run.setStatus(CatalogSyncRunEntity.Status.SUCCESS);
            run.setPagesFetched(pagesFetched.get());
            run.setTitlesUpserted(titlesUpserted.get());
            run.setTitlesRemoved(removed);
            run.setFinishedAt(OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS));
            return syncRunRepository.save(run);

        } catch (Exception ex) {
            log.error("Catalog sync failed for platform={} region={} type={}",
                    platform.getCode(), region.getValue(), mediaType, ex);
            run.setStatus(CatalogSyncRunEntity.Status.FAILED);
            run.setPagesFetched(pagesFetched.get());
            run.setTitlesUpserted(titlesUpserted.get());
            run.setFinishedAt(OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS));
            run.setErrorMessage(truncateError(ex.getMessage()));
            return syncRunRepository.save(run);
        }
    }

    private void syncDateRange(
            StreamingPlatformEntity platform,
            SearchRegion region,
            MediaType mediaType,
            LocalDate from,
            LocalDate to,
            OffsetDateTime runStartedAt,
            Map<Integer, List<Short>> genreMap,
            AtomicInteger pagesFetched,
            AtomicInteger titlesUpserted
    ) {
        TmdbDiscoverResponse firstPage = fetchPage(platform, region, mediaType, from, to, 1, pagesFetched);
        if (firstPage == null || safeInt(firstPage.getTotalResults()) == 0) {
            return;
        }

        int totalPages = safeInt(firstPage.getTotalPages());
        if (totalPages <= TMDB_MAX_PAGES || !from.isBefore(to)) {
            if (totalPages > TMDB_MAX_PAGES) {
                log.warn("Single-day catalog exceeded {} pages ({} pages) for platform={} region={} type={} date={}",
                        TMDB_MAX_PAGES, totalPages, platform.getCode(), region.getValue(), mediaType, from);
            }
            int pagesToFetch = Math.min(totalPages, TMDB_MAX_PAGES);
            persistResponsePage(platform, region, mediaType, firstPage, runStartedAt, genreMap, titlesUpserted);
            for (int page = 2; page <= pagesToFetch; page++) {
                TmdbDiscoverResponse pageResponse = fetchPage(platform, region, mediaType, from, to, page, pagesFetched);
                persistResponsePage(platform, region, mediaType, pageResponse, runStartedAt, genreMap, titlesUpserted);
            }
            return;
        }

        long totalDays = ChronoUnit.DAYS.between(from, to);
        LocalDate mid = from.plusDays(totalDays / 2);

        syncDateRange(platform, region, mediaType, from, mid, runStartedAt, genreMap, pagesFetched, titlesUpserted);
        syncDateRange(platform, region, mediaType, mid.plusDays(1), to, runStartedAt, genreMap, pagesFetched, titlesUpserted);
    }

    private LocalDate resolveMinimumReleaseDate(
            StreamingPlatformEntity platform,
            SearchRegion region,
            MediaType mediaType,
            AtomicInteger pagesFetched
    ) {
        TmdbDiscoverResponse probe = fetchPage(
                platform, region, mediaType,
                MIN_DISCOVERY_PROBE_DATE, null, 1, pagesFetched
        );
        if (probe != null && probe.getResults() != null) {
            for (TmdbTitleItemDto item : probe.getResults()) {
                String rawDate = mediaType == MediaType.MOVIE ? item.getReleaseDate() : item.getFirstAirDate();
                LocalDate parsed = parseDateOrNull(rawDate);
                if (parsed != null) {
                    return parsed;
                }
            }
        }
        return properties.getFallbackMinDate();
    }

    private TmdbDiscoverResponse fetchPage(
            StreamingPlatformEntity platform,
            SearchRegion region,
            MediaType mediaType,
            LocalDate from,
            LocalDate to,
            int page,
            AtomicInteger pagesFetched
    ) {
        throttle();

        TmdbDiscoverQueryParams.TmdbDiscoverQueryParamsBuilder builder = TmdbDiscoverQueryParams.builder()
                .watch_region(region.getValue())
                .with_watch_providers(platform.getTmdbProviderIds())
                .with_watch_monetization_types(platform.getMonetizationModel())
                .sort_by(mediaType == MediaType.MOVIE ? MOVIE_SORT_ASC : TV_SORT_ASC)
                .language(resolveLanguage(region))
                .page(page)
                .include_adult(false);

        if (mediaType == MediaType.MOVIE) {
            if (from != null) {
                builder.primaryReleaseDateGte(from.toString());
            }
            if (to != null) {
                builder.primaryReleaseDateLte(to.toString());
            }
            pagesFetched.incrementAndGet();
            return tmdbClient.discoverMovies(builder.build());
        } else {
            if (from != null) {
                builder.firstAirDateGte(from.toString());
            }
            if (to != null) {
                builder.firstAirDateLte(to.toString());
            }
            pagesFetched.incrementAndGet();
            return tmdbClient.discoverTv(builder.build());
        }
    }

    private void persistResponsePage(
            StreamingPlatformEntity platform,
            SearchRegion region,
            MediaType mediaType,
            TmdbDiscoverResponse response,
            OffsetDateTime syncTimestamp,
            Map<Integer, List<Short>> genreMap,
            AtomicInteger titlesUpserted
    ) {
        if (response == null || response.getResults() == null || response.getResults().isEmpty()) {
            return;
        }
        int saved = mediaType == MediaType.MOVIE
                ? jdbcWriter.persistMoviePage(platform.getId(), region, response.getResults(), syncTimestamp, genreMap)
                : jdbcWriter.persistSeriesPage(platform.getId(), region, response.getResults(), syncTimestamp, genreMap);
        titlesUpserted.addAndGet(saved);
    }

    private int deleteStaleCatalogEntries(
            short platformId,
            SearchRegion region,
            MediaType mediaType,
            OffsetDateTime runStartedAt
    ) {
        return mediaType == MediaType.MOVIE
                ? jdbcWriter.deleteStaleStreamingMovies(platformId, region, runStartedAt)
                : jdbcWriter.deleteStaleStreamingSeries(platformId, region, runStartedAt);
    }

    private Map<Integer, List<Short>> buildGenreMap(List<CategoryEntity> categories, boolean movies) {
        Map<Integer, List<Short>> map = new HashMap<>();
        for (CategoryEntity category : categories) {
            Integer tmdbGenreId = movies ? category.getTmdbMovieGenreId() : category.getTmdbTvGenreId();
            if (tmdbGenreId != null) {
                map.computeIfAbsent(tmdbGenreId, ignored -> new ArrayList<>()).add(category.getId());
            }
        }
        return map;
    }

    private void evictSearchCaches() {
        CacheManager cacheManager = cacheManagerProvider != null ? cacheManagerProvider.getIfAvailable() : null;
        if (cacheManager == null) {
            return;
        }
        clearCache(cacheManager, RedisCacheConfig.STREAMING_SEARCH_CACHE);
        clearCache(cacheManager, RedisCacheConfig.STREAMING_CATALOG_COUNT_CACHE);
    }

    private void clearCache(CacheManager cacheManager, String cacheName) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            cache.clear();
        }
    }

    private void throttle() {
        long delayMs = properties.getRequestDelayMs();
        if (delayMs <= 0) {
            return;
        }
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Catalog sync interrupted during rate-limit pause", ex);
        }
    }

    private String resolveLanguage(SearchRegion region) {
        return region == SearchRegion.BR ? "pt-BR" : "en-US";
    }

    private LocalDate parseDateOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    private int safeInt(Integer value) {
        return value != null ? value : 0;
    }

    private String truncateError(String message) {
        if (message == null) {
            return "Unknown error";
        }
        return message.length() <= 2000 ? message : message.substring(0, 2000);
    }

    public record SyncSummary(int succeededRuns, int failedRuns, int titlesUpserted, int titlesRemoved) {
    }
}
