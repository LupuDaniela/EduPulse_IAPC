# TherapyPulse AI

RAG platform for clinical guidelines and protocols, built with Spring Boot 4, Spring Cloud, Spring AI and Ollama.

Scope: Epic 1 (RAG), Story 1 – Static ingestion resource

## Modules

| Module         | Port | What it does                                       |
|----------------|------|----------------------------------------------------|
| eureka-server  | 8761 | Service registry                                   |
| api-gateway    | 8090 | Single public entry point, routes via Eureka       |
| ingest-static  | 8081 | PDF ingestion from `./resources` (Epic 1, Story 1) |
| ingest-dynamic | 8082 | Internet ingestion (not in scope yet)              |
| retrieval-pre  | 8083 | Pre-retrieval pipeline (not in scope yet)          |
| retrieval-post | 8084 | Post-retrieval and grounding (not in scope yet)    |

## Versions

Java 21, Spring Boot 4.0.7, Spring Cloud 2025.1.2, Spring AI 2.0.0, Ollama.

## Run with Docker

1. Copy `.env.example` to `.env` and set `POSTGRES_PASSWORD` and `VENDOR_WEBHOOK_SECRET`.
   Compose refuses to start if either is empty.
2. Put the PDFs in `./resources` (mounted read-only into the ingestion services).
3. Run `docker compose up --build -d`.
4. Check status with `docker compose ps` (all services should be `healthy`).

Startup order: `pgvector`, `ollama` and `eureka-server` start first and must be healthy →
`ingest-static` (the only service that creates the `vector_store` table) → the other 3 services.
The gateway starts after Eureka.

Exposed ports: only the gateway (8080) is public. Eureka (8761), Postgres (5431) and Ollama (internal)
are bound to localhost. The services are reachable only through the gateway.

## Run locally (without Docker)

1. Start `eureka-server` first.
2. Start the other modules in any order.
3. Open http://localhost:8761 and check that all services are listed.
4. Test routing through the gateway: `GET http://localhost:8080/ingest-static/ping`
## Progress

### Commit 1 – Architecture skeleton (`v0.1-architecture`)
- Created a Maven multi-module project with a parent `pom.xml` (Java 21, Spring Boot 4.0.7, Spring Cloud and Spring AI BOMs).
- Added 6 modules: `eureka-server`, `api-gateway`, `ingest-static`, `ingest-dynamic`, `retrieval-pre`, `retrieval-post`.
- `eureka-server`: service registry on port 8761.
- `api-gateway`: single entry point on port 8080; routes are built automatically from Eureka (e.g. `/ingest-static/**`).
- The 4 services register with Eureka and expose `/actuator/health` (needed for Docker healthchecks later).
- Each service has a temporary `/ping` endpoint to test gateway routing.
- Added `.gitignore` (excludes `target/`, `.idea/` and `.env` so no secrets are committed).

**Verification:** all services appear in the Eureka dashboard, and `GET http://localhost:8080/ingest-static/ping` returns `{"service":"ingest-static","status":"ok"}`.

### Commit 2 – Docker and configuration (`v0.2-docker`)
- Added one multi-stage `Dockerfile` for all modules (Maven build with cache → Java 21 JRE runtime).
- Added `docker-compose.yml` with pgvector, Ollama, Eureka, the gateway and the 4 services.
- Startup order is enforced with healthchecks; `ingest-static` starts before the other services.
- Only the gateway (8080) is public; Eureka, Postgres and Ollama are bound to localhost.
- Added `.env.example`; compose refuses to start if `POSTGRES_PASSWORD` or `VENDOR_WEBHOOK_SECRET` is empty.
- Using Ollama instead of OpenAI, so no LLM API key is needed (embedding model: `nomic-embed-text`, 768 dimensions).
- Added `./resources` folder for the PDFs (mounted read-only).

**How to verify:** `docker compose up --build -d`, then `docker compose ps` shows all services healthy,
and `GET http://localhost:8080/ingest-static/ping` works.

### Commit 3
## Configuration (ingest-static)

| Variable | Default | What it does |
|---|---|---|
| `APP_CHUNK_SIZE` | 800 | Size of each chunk |
| `APP_CHUNK_OVERLAP` | 100 | How much two chunks overlap (must be smaller than the chunk size) |
| `APP_EMBEDDING_MODEL` | nomic-embed-text | Ollama embedding model |
| `EMBEDDING_DIMENSIONS` | 768 | Vector size, must match the model |
| `APP_RESOURCES_DIR` | ./resources | Folder with the PDFs |

Every chunk carries this metadata: `doc_id, version, source, page, chunk_index, checksum`.
- `doc_id` comes from the file's path inside `resources`, so it stays the same when the file changes.
- `checksum` is the SHA-256 of the file, so a changed file is easy to detect.


### Commit 4
## Ingesting PDFs (Story 1, Task 1)

1. Put the PDFs in `./resources` (sample set: one simple, one with tables, one with two columns).
2. `docker compose up --build -d`
3. `POST http://localhost:8090/ingest-static/ingest`

- Text is cleaned (ligatures, hyphenated line breaks, page numbers), then split by paragraph, then sentence, with overlap. Chunk size and overlap are in characters.
- Running it again on an unchanged file is skipped (same checksum), so there are no duplicates. Chunk ids are also fixed (doc_id + version + chunk_index).
- A broken PDF is logged as FAILED and does not stop the other files.
- Manual check: run `docs/chunk-check.sql` in Postgres (20 random chunks, chunk count per file, duplicates = 0 rows).


### Commit 5
## Internet ingestion (Story 2, Task 1)

`POST http://localhost:8090/ingest-dynamic/ingest` with a JSON body `{"urls": ["https://..."]}` (example: `docs/s2-sample-urls.json`).

- Supported sources: web pages (HTML), remote PDFs and repository docs (Markdown, e.g. a GitHub README on raw.githubusercontent.com).
- Boilerplate is removed from HTML pages: navigation, header, footer, sidebars, cookie banners, share buttons, scripts and styles.
- Every chunk stores the S1 metadata plus `source_url`, `fetched_at` (UTC timestamp) and `source_type` (html/pdf/markdown/text).
- A source that fails (404, timeout, unsupported type, too large) is logged and marked FAILED; the rest of the batch continues.
- An unchanged source is skipped (checksum of the extracted text), so re-running creates no duplicates.
- Only HTTPS URLs are accepted by default.

| Variable | Default | What it does |
|---|---|---|
| `APP_FETCH_TIMEOUT_SECONDS` | 20 | Timeout per URL |
| `APP_MAX_DOWNLOAD_BYTES` | 20971520 | Max size of one download (20 MB) |
| `APP_ALLOW_HTTP` | false | Allow plain http:// URLs (only for local tests) |