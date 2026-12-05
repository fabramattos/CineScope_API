package br.com.cinescope.api.infra.sync;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableConfigurationProperties(CatalogSyncProperties.class)
public class CatalogSyncConfig {

    @Configuration
    @EnableScheduling
    @ConditionalOnProperty(name = "cinescope.sync.scheduler-enabled", havingValue = "true")
    static class SchedulingConfiguration {
    }
}
