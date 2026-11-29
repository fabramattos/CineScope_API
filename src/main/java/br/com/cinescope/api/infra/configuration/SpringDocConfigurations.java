package br.com.cinescope.api.infra.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.info.BuildProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class SpringDocConfigurations {

    @Bean
    public OpenAPI customOpenAPI(@Autowired(required = false) BuildProperties buildProperties) {
        String version = buildProperties != null ? buildProperties.getVersion() : "0.1.00";

        return new OpenAPI()
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Local Development Server")
                ))
                .info(new Info()
                        .version(version)
                        .title("CineScope API")
                        .description("""
                                ### Visão Geral
                                API agregadora de catálogos de streaming de vídeo focada em encontrar a melhor plataforma para o usuário com base em categorias (Terror, Documentário, Ação, Aventura, etc.).
                                
                                **Streamings ativos (Fase 1 - Validação):**
                                - Netflix
                                - Amazon Prime Video
                                
                                ### Fonte de Dados
                                Consulta via OpenFeign na API do TMDB (dados regionais JustWatch), com separação estrita entre DTOs externos e contratos locais.
                                
                                ### Contrato OpenAPI
                                Especificação OpenAPI 3.0 em JSON disponível em `/swagger.json`.
                                """)
                        .contact(new Contact().name("Felipe Mattos"))
                );
    }
}
