package br.com.cinescope.api.infra.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.info.BuildProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.ArrayList;
import java.util.List;

@Configuration
public class SpringDocConfigurations implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/v3/api-docs").setViewName("forward:/swagger.json");
        registry.addViewController("/v3/api-docs/").setViewName("forward:/swagger.json");
    }

    @Bean
    public OpenAPI customOpenAPI(
            @Autowired(required = false) BuildProperties buildProperties,
            @Value("${SWAGGER_SERVER_URL:}") String swaggerServerUrl,
            @Value("${RAILWAY_PUBLIC_DOMAIN:}") String railwayPublicDomain
    ) {
        String version = buildProperties != null ? buildProperties.getVersion() : "0.1.00";

        List<Server> servers = new ArrayList<>();
        servers.add(new Server().url("/").description("Current Server"));

        if (swaggerServerUrl != null && !swaggerServerUrl.isBlank()) {
            servers.add(new Server().url(swaggerServerUrl.trim()).description("Configured Server"));
        } else if (railwayPublicDomain != null && !railwayPublicDomain.isBlank()) {
            servers.add(new Server().url("https://" + railwayPublicDomain.trim()).description("Production Server (Railway)"));
        }

        servers.add(new Server().url("http://localhost:8080").description("Local Development Server"));

        return new OpenAPI()
                .servers(servers)
                .info(new Info()
                        .version(version)
                        .title("CineScope API")
                        .description("""
                                ### Visão Geral
                                API agregadora de catálogos de streaming de vídeo focada em encontrar a melhor plataforma para o usuário com base em categorias (Terror, Documentário, Ação, Aventura, etc.).
                                
                                **Streamings ativos:**
                                - Netflix
                                - Amazon Prime Video
                                - Disney+
                                - HBO Max (Max)
                                
                                ### Fonte de Dados
                                Consulta via OpenFeign na API do TMDB (dados regionais JustWatch), com separação estrita entre DTOs externos e contratos locais.
                                
                                ### Contrato OpenAPI
                                Especificação OpenAPI 3.0 em JSON disponível em `/swagger.json`.
                                """)
                        .contact(new Contact().name("Felipe Mattos"))
                );
    }
}
