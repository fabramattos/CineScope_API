package br.com.cinescope.api.infra.configuration;

import org.junit.jupiter.api.Test;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;
import org.springframework.boot.info.BuildProperties;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApiHealthIndicatorTest {

    @Test
    void shouldReturnUpStatusWithDevVersionWhenBuildPropertiesIsNull() {
        ApiHealthIndicator indicator = new ApiHealthIndicator(null);
        Health health = indicator.health();

        assertEquals(Status.UP, health.getStatus());
        assertEquals(true, health.getDetails().get("available"));
        assertEquals("dev", health.getDetails().get("version"));
    }

    @Test
    void shouldReturnBuildPropertiesVersionWhenAvailable() {
        Properties properties = new Properties();
        properties.setProperty("version", "0.1.00");
        BuildProperties buildProperties = new BuildProperties(properties);

        ApiHealthIndicator indicator = new ApiHealthIndicator(buildProperties);
        Health health = indicator.health();

        assertEquals(Status.UP, health.getStatus());
        assertEquals(true, health.getDetails().get("available"));
        assertEquals("0.1.00", health.getDetails().get("version"));
    }
}
