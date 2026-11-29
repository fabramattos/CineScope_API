*Mude o idioma:* [![pt-br](https://img.shields.io/badge/lang-pt--br-green.svg)](https://github.com/fabramattos/cineScope/blob/master/README_pt-BR.md)
# 🎬 CineScope 🎬
**CineScope** is a video streaming comparison API.<br>
With it, users can:<br>

☑️ Compare video streaming catalogs by single or combined categories (Horror, Thriller, Documentary, Action, Adventure, etc.)<br>
☑️ Rank platforms by total available titles and average rating of popular highlights across movies and series.<br>
❎ Pick a movie in under 5 minutes without scrolling through three different apps until dinner gets cold.<br>

Currently, we integrate with (Phase 1 — Architecture Validation):
- **Subscription (SVOD):** Netflix and Amazon Prime Video (powered by TMDB / JustWatch regional watch providers).

🚨 **_This repository contains the Backend API for CineScope_** 🚨

## 🚧 Project Status 🚧
![Badge in Development](http://img.shields.io/static/v1?label=STATUS&message=DEVELOPMENT&color=GREEN&style=for-the-badge)

## 🚀 Stack 🚀
 - Java 25 (LTS)
 - Spring Boot 4.1 (WebMVC, Validation, Actuator, Cache)
 - Spring Cloud OpenFeign (2025.1)
 - Redis (Spring Data Redis)
 - Docker & Docker Compose
 - Java Virtual Threads
 - Lombok
 - OpenAPI / Swagger (SpringDoc 3.2)

## 📖 How to Use (Standalone API)
1. Start the dedicated local Redis container (runs on port `6380` to avoid colliding with default `6379` containers):
   ```bash
   docker compose up -d
   ```
2. Set the `TMDB_API_READ_TOKEN` environment variable (via `.env` or IDE environment configuration) and run the application.
   - Local runs connect to `localhost:6380` by default; production (`SPRING_PROFILES_ACTIVE=prod`) uses `REDIS_HOST`, `REDIS_PORT` (default `6379`), and `REDIS_PASSWORD`.
3. Test directly via HTTP requests or the interactive Swagger UI:

- **Interactive Swagger-UI:** `http://localhost:8080/swagger-ui/index.html`
- **OpenAPI 3.0 Contract (JSON for Frontends / AI Agents):** `http://localhost:8080/swagger.json`
- **Health Check:** `http://localhost:8080/health`
- **Main Endpoints:**
  - `GET /v1/streamings?categorias=TERROR,SUSPENSE&regiao=BR&tipo=TODOS`
  - `GET /v1/categorias`

## 💡 Future Integrations 💡
### New Streaming Services:
- Disney+, Max (HBO Max), Paramount+, Apple TV+, Globoplay, Crunchyroll, and Mercado Play (free AVOD alternative).

### New Features
- [ ] Dedicated database to track subscription pricing history and compute titles-per-price value ratios
- [ ] Additional rating cross-checks (IMDb / streaming platform scores)

## 💻 Developers 💻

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
