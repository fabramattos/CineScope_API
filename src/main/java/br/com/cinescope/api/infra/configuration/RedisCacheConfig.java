package br.com.cinescope.api.infra.configuration;

import br.com.cinescope.api.dto.response.ResultsResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;

@Configuration
@ConditionalOnProperty(name = "spring.cache.type", havingValue = "redis", matchIfMissing = true)
public class RedisCacheConfig {

    public static final String STREAMING_SEARCH_CACHE = "streamingSearch";
    public static final String STREAMING_CATALOG_COUNT_CACHE = "streamingCatalogCount";
    private static final String CACHE_KEY_PREFIX = "cinescope:v2:";

    @Bean
    public RedisCacheManagerBuilderCustomizer redisCacheManagerBuilderCustomizer(
            @Value("${spring.cache.redis.time-to-live:30m}") Duration cacheTtl
    ) {
        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(cacheTtl)
                .prefixCacheNameWith(CACHE_KEY_PREFIX)
                .disableCachingNullValues()
                .serializeKeysWith(
                        RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer())
                )
                .serializeValuesWith(
                        RedisSerializationContext.SerializationPair.fromSerializer(RedisSerializer.json())
                );

        RedisCacheConfiguration streamingSearchConfig = defaultConfig
                .serializeValuesWith(
                        RedisSerializationContext.SerializationPair.fromSerializer(
                                new JacksonJsonRedisSerializer<>(ResultsResponse.class)
                        )
                );

        RedisCacheConfiguration catalogCountConfig = defaultConfig
                .serializeValuesWith(
                        RedisSerializationContext.SerializationPair.fromSerializer(
                                new JacksonJsonRedisSerializer<>(Integer.class)
                        )
                );

        return builder -> builder
                .cacheDefaults(defaultConfig)
                .withCacheConfiguration(STREAMING_SEARCH_CACHE, streamingSearchConfig)
                .withCacheConfiguration(STREAMING_CATALOG_COUNT_CACHE, catalogCountConfig);
    }
}
