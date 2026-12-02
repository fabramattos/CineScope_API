package br.com.cinescope.api.client.config;

import feign.Logger;
import feign.QueryMapEncoder;
import feign.RequestInterceptor;
import feign.Retryer;
import feign.codec.ErrorDecoder;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.openfeign.support.SpringFieldQueryMapEncoder;
import org.springframework.context.annotation.Bean;

import java.util.concurrent.TimeUnit;

/**
 * Feign configuration isolated to TmdbClient (no global @Configuration annotation).
 */
public class TmdbFeignConfig {

    @Bean
    public RequestInterceptor tmdbAuthInterceptor(@Value("${secrets.tmdb_api.token:}") String bearerToken) {
        return requestTemplate -> {
            requestTemplate.header("Accept", "application/json");
            if (StringUtils.isNotBlank(bearerToken)) {
                requestTemplate.header("Authorization", "Bearer " + bearerToken.trim());
            }
        };
    }

    @Bean
    public QueryMapEncoder tmdbQueryMapEncoder() {
        return new SpringFieldQueryMapEncoder();
    }

    @Bean
    public ErrorDecoder tmdbErrorDecoder() {
        return new TmdbErrorDecoder();
    }

    @Bean
    public Retryer tmdbRetryer() {
        return new Retryer.Default(300L, TimeUnit.SECONDS.toMillis(2), 3);
    }

    @Bean
    public Logger.Level tmdbFeignLoggerLevel() {
        return Logger.Level.BASIC;
    }
}
