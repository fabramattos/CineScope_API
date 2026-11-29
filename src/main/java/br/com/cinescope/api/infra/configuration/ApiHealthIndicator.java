package br.com.cinescope.api.infra.configuration;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.boot.info.BuildProperties;
import org.springframework.stereotype.Component;

@Component("api")
public class ApiHealthIndicator implements HealthIndicator {

    private final BuildProperties buildProperties;

    public ApiHealthIndicator(@Autowired(required = false) BuildProperties buildProperties) {
        this.buildProperties = buildProperties;
    }

    @Override
    public Health health() {
        String version = buildProperties != null ? buildProperties.getVersion() : "dev";
        return Health.up()
                .withDetail("available", true)
                .withDetail("version", version)
                .withDetail("description", "CineScope API is operational")
                .build();
    }
}
