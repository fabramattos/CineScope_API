package br.com.cinescope.api.service;

import br.com.cinescope.api.dto.request.SearchRequestParams;
import br.com.cinescope.api.entity.StreamingPlatform;
import br.com.cinescope.api.infra.configuration.RedisCacheConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class StreamingCatalogCountService {

    private final ObjectProvider<CacheManager> cacheManagerProvider;

    public Optional<Integer> findCachedTotalCount(StreamingPlatform platform, SearchRequestParams requestParams) {
        Cache cache = resolveCache();
        if (cache == null) {
            return Optional.empty();
        }
        String key = requestParams.buildCatalogCountCacheKey(platform);
        return Optional.ofNullable(cache.get(key, Integer.class));
    }

    public void cacheTotalCount(StreamingPlatform platform, SearchRequestParams requestParams, int totalTitles) {
        Cache cache = resolveCache();
        if (cache != null) {
            String key = requestParams.buildCatalogCountCacheKey(platform);
            cache.put(key, totalTitles);
        }
    }

    private Cache resolveCache() {
        CacheManager cacheManager = cacheManagerProvider != null ? cacheManagerProvider.getIfAvailable() : null;
        return cacheManager != null
                ? cacheManager.getCache(RedisCacheConfig.STREAMING_CATALOG_COUNT_CACHE)
                : null;
    }
}
