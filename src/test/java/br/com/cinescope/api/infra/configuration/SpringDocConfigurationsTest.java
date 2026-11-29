package br.com.cinescope.api.infra.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SpringDocConfigurationsTest {

    @Test
    void shouldUseRelativeServerUrlFirstWhenNoProductionEnvIsProvided() {
        SpringDocConfigurations config = new SpringDocConfigurations();
        OpenAPI openAPI = config.customOpenAPI(null, "", "");

        assertEquals(2, openAPI.getServers().size());
        assertEquals("/", openAPI.getServers().get(0).getUrl());
        assertEquals("http://localhost:8080", openAPI.getServers().get(1).getUrl());
    }

    @Test
    void shouldIncludeRailwayHttpsServerWhenRailwayDomainIsPresent() {
        SpringDocConfigurations config = new SpringDocConfigurations();
        OpenAPI openAPI = config.customOpenAPI(null, "", "cinescope-prod.up.railway.app");

        assertEquals(3, openAPI.getServers().size());
        assertEquals("/", openAPI.getServers().get(0).getUrl());
        assertEquals("https://cinescope-prod.up.railway.app", openAPI.getServers().get(1).getUrl());
        assertEquals("http://localhost:8080", openAPI.getServers().get(2).getUrl());
    }
}
