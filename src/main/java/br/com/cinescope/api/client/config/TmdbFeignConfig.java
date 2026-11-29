package br.com.cinescope.api.client.config;

import feign.Logger;
import feign.RequestInterceptor;
import feign.Retryer;
import feign.codec.ErrorDecoder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

import java.util.concurrent.TimeUnit;

/**
 * Configuração específica do FeignClient do TMDB.
 * Sem @Configuration global para permanecer isolada ao client TMDB.
 */
public class TmdbFeignConfig {

    @Bean
    public RequestInterceptor tmdbAuthInterceptor(@Value("${secrets.tmdb_api.token:}") String bearerToken) {
        return requestTemplate -> {
            requestTemplate.header("Accept", "application/json");
            if (bearerToken != null && !bearerToken.isBlank()) {
                requestTemplate.header("Authorization", "Bearer " + bearerToken.trim());
            }
        };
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
