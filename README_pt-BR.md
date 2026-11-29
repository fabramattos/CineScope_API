*Change language:* [![en](https://img.shields.io/badge/lang-en-red.svg)](https://github.com/fabramattos/cineScope)<br>
# 🎬 CineScope 🎬
**CineScope** é uma API de comparação de streamings de vídeo.<br>
Com ela, o usuário pode:<br>
- ☑️ comparar catálogos de streamings de vídeo por categorias isoladas ou combinadas (Terror, Suspense, Documentário, Ação, Aventura, etc.).<br>
- ☑️ ranquear plataformas pela quantidade de títulos disponíveis e média de avaliação dos destaques entre filmes e séries.<br>
- ❎ escolher um filme em menos de 5 minutos sem rodar três aplicativos até o jantar esfriar.<br>

No momento, conectamos com (Fase 1 — Validação de Arquitetura):
- **Assinatura (SVOD):** Netflix e Amazon Prime Video (via provedores regionais do TMDB / JustWatch).

🚨 **_Este repositório contém a API Backend do CineScope_** 🚨

## 🚧 Status do projeto 🚧
![Badge em Desenvolvimento](http://img.shields.io/static/v1?label=STATUS&message=EM%20DESENVOLVIMENTO&color=GREEN&style=for-the-badge)

## 🚀 Stack 🚀
 - Java 25 (LTS)
 - Spring Boot 4.1 (WebMVC, Validation, Actuator, Cache)
 - Spring Cloud OpenFeign (2025.1)
 - Redis (Spring Data Redis)
 - Docker & Docker-Compose
 - Java Virtual Threads
 - Lombok
 - OpenAPI / Swagger (SpringDoc 3.2)

## 📖 Como utilizar (API isolada)
1. Suba o container dedicado do Redis local (porta `6380` para não conflitar com containers padrão na `6379`):
   ```bash
   docker compose up -d
   ```
2. Configure a variável de ambiente `TMDB_API_READ_TOKEN` (via `.env` ou configuração da IDE) e inicie a aplicação.
   - Em execução local pela IDE, a aplicação conecta automaticamente em `localhost:6380`; em produção (`SPRING_PROFILES_ACTIVE=prod`), utiliza `REDIS_HOST`, `REDIS_PORT` (padrão `6379`) e `REDIS_PASSWORD`.
3. Teste diretamente via requisições HTTP ou pela documentação interativa do Swagger UI:

- **Swagger-UI Interativo:** `http://localhost:8080/swagger-ui/index.html`
- **Contrato OpenAPI 3.0 (JSON para Frontends / Agentes de IA):** `http://localhost:8080/swagger.json`
- **Status da API (Healthcheck):** `http://localhost:8080/health`
- **Endpoints principais:**
  - `GET /v1/streamings?categorias=TERROR,SUSPENSE&regiao=BR&tipo=TODOS`
  - `GET /v1/categorias`

## 💡 Futuras implementações 💡
### Novos Streamings:
- Disney+, Max (HBO Max), Paramount+, Apple TV+, Globoplay, Crunchyroll e Mercado Play (alternativa gratuita com anúncios).

### Novas funcionalidades
- [ ] Banco de dados próprio para histórico de preços de assinatura e cálculo de custo-benefício (títulos/preço)
- [ ] Cruzamento com avaliações externas (IMDb e notas dos próprios streamings)

## 💻 Desenvolvedores 💻

<table>
  <tr>
    <td align="center">
      <a href="https://github.com/fabramattos">
        <img src="https://avatars.githubusercontent.com/u/45768087?v=4" width="100" height="100">
      </a>
      <br>Felipe Mattos (Backend)</br>
    </td>
  </tr>
</table>
