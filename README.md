# CineScope Backend

API agregadora para comparação de catálogos de streaming de vídeo focada em ajudar o usuário a encontrar o **melhor streaming por categoria** (Terror, Documentário, Ação, Aventura, etc.).

---

## Stack Tecnológica

- **Linguagem:** Java 25 (LTS) + Virtual Threads (`spring.threads.virtual.enabled=true`)
- **Framework:** Spring Boot 4.1.3 (`spring-boot-starter-webmvc`, `actuator`, `validation`)
- **Cliente HTTP Declarativo:** Spring Cloud OpenFeign (`2025.1.5`)
- **Produtividade:** Lombok `1.18.48`
- **Documentação OpenAPI:** SpringDoc OpenAPI `3.2.1` (`/swagger-ui` e `/swagger.json`)
- **Resiliência:** Spring Framework 7 `@EnableResilientMethods` + Feign `Retryer` & `TmdbErrorDecoder`
- **Testes:** JUnit 5, Mockito, Spring Boot WebMVC Test (`MockMvc`)

---

## Separação de Pacotes (`br.com.cinescope.api`)

```text
br.com.cinescope.api
├── controller/               # Endpoints REST (/v1/streamings, /v1/categorias)
├── service/                  # CommandStreamingVideo, BuscaService (Virtual Threads) e implementações (Netflix, Prime Video)
├── entity/                   # Entidades e Enums de domínio (CategoriaVideo, TipoMidia, StreamingPlataforma)
├── dto/                      # Contratos LOCAIS da API CineScope (isolados dos clients externos)
│   ├── request/              # RequestParams, RequestRegiao
│   └── response/             # ResultsResponse, ItemResponse, TituloDestaqueResponse, ApiErrorMessageResponse
├── client/                   # Camada isolada de integração externa via OpenFeign
│   ├── api/                  # @FeignClient (TmdbClient)
│   ├── config/               # TmdbFeignConfig, TmdbErrorDecoder
│   └── dto/tmdb/             # Request/Response isolados da API externa TMDB
├── infra/
│   ├── configuration/        # ApiHealthIndicator, CorsConfig, ResilienceConfig, SpringDocConfigurations
│   ├── exception/            # ErrorCode enum, CineScopeException, exceções específicas, GlobalExceptionHandler
│   └── log/                  # Logs estruturados
└── utilitario/               # Normalização de parâmetros (StringUtils)
```

---

## Streamings Ativos (Fase 1 — Validação Arquitetural)

- **Netflix** (`provider_id: 8|1796`, modelo `flatrate`)
- **Amazon Prime Video** (`provider_id: 119`, modelo `flatrate` — exclui loja de aluguel/compra)

---

## Configuração e Execução Local

1. Gere um **Read Access Token (Bearer v4)** gratuito em [TMDB Settings → API](https://www.themoviedb.org/settings/api).
2. Configure a variável de ambiente (use `.env.example` como referência):
   ```bash
   export TMDB_API_READ_TOKEN="seu_token_bearer_aqui"
   ```
3. Execute a aplicação:
   ```bash
   ./gradlew bootRun
   ```
4. Acesse:
   - **Swagger UI:** `http://localhost:8080/swagger-ui`
   - **OpenAPI JSON:** `http://localhost:8080/swagger.json`
   - **Healthcheck:** `http://localhost:8080/health`
   - **Comparar streamings:** `GET http://localhost:8080/v1/streamings?categorias=TERROR,SUSPENSE&regiao=BR&tipo=TODOS`
   - **Listar categorias:** `GET http://localhost:8080/v1/categorias`
