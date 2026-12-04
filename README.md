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


### Commit 6
## Story 3 - Task 1: Safe metadata filtering (retrieval-pre)

`GET /search` runs a similarity search over `vector_store` with optional metadata filters.

| Parameter | Required | Example | Notes |
|---|---|---|---|
| `q` | yes | `anxiety treatment` | max 1000 characters |
| `filter` | no | `source_type:eq:PDF` | `field:operator:value`, repeat for more filters (max 10) |
| `logic` | no | `and` / `or` | how filters are combined, default `and` |
| `topK` | no | `5` | between 1 and `max-top-k` (20) |

Through the gateway: `http://localhost:8090/retrieval-pre/search?q=anxiety&filter=source_type:eq:PDF&filter=page:gte:10&logic=and`

**Whitelisted fields and operators** (also returned by `GET /search/filters`):

| Field | Type | Operators |
|---|---|---|
| `doc_id`, `source`, `source_url` | text | eq, ne, in, nin |
| `source_type` | PDF, HTML, MARKDOWN, TEXT | eq, ne, in, nin |
| `version`, `page` | integer | eq, ne, gt, gte, lt, lte, in, nin |

For `in` / `nin`, separate values with `|` (URL-encoded `%7C`): `filter=source_type:in:HTML%7CMARKDOWN`.

**How it stays safe**
- URL parameters are parsed by `FilterParser` into a typed `MetadataFilter` object. Only that object is turned into a Spring AI `Filter.Expression` by `FilterExpressionMapper`; the raw text never reaches the vector database.
- Only whitelisted fields and operators are accepted. Integers must be whole numbers, `source_type` must be one of its values, and text values cannot contain quotes, backslashes or control characters.
- Any invalid filter returns **400** with every problem listed, the valid fields, their operators and an example.
- No `filter` parameter means no filter: the standard search runs unchanged.

Note: chunks from ingest-static (S1) have no `source_type`, so a `source_type` filter only matches ingest-dynamic (S2) chunks. Use `source` to filter local PDFs.

**Config** (`retrieval-pre/src/main/resources/application.yml`): `APP_RETRIEVAL_TOP_K` (5), `APP_RETRIEVAL_MAX_TOP_K` (20), `APP_SIMILARITY_THRESHOLD` (0.0), `APP_MAX_QUERY_LENGTH` (1000).

**Postman:** import `docs/s3-filtering.postman_collection.json` and run the collection. Requests 1-6 must return 200, requests 7-14 must return 400.

**Logs:** every search is logged with its query, filter, result count and time; rejected filters are logged as warnings.


### Commit 7
## Story 4 - Task 1: Reranker (retrieval-post)

`GET /search?q=...` gets the top **20** chunks from `vector_store`, scores each one against the question with a cross-encoder, and returns the best **5**.

| Parameter | Default | Notes |
|---|---|---|
| `q` | required | max 1000 characters |
| `candidates` | 20 | wider top-N from the vector search (max 50) |
| `topK` | 5 | final results, between 1 and `candidates` |
| `rerank` | true | `false` returns the plain vector order, for comparison |

Through the gateway: `http://localhost:8090/retrieval-post/search?q=first-line treatment for depression`

**Model:** `BAAI/bge-reranker-base` served by Hugging Face TEI (`ghcr.io/huggingface/text-embeddings-inference:cpu-1.7`). It's pinned to revision `2cfc18c9415c912f9d8155881c133215df768a70` in `docker-compose.yml`. `GET /rerank/info` shows the active config.

**Fallback:** if the reranker is down, times out (`APP_RERANK_TIMEOUT_MS`, 10 s) or returns an invalid response, the search keeps the original vector order and returns `"reranked": false` with a `fallbackReason`. The failure is logged as a warning. Tested by stopping the `reranker` container.

**Evaluation:** `GET /eval` runs the golden set in `retrieval-post/src/main/resources/eval/golden-set.yml` (12 questions) with and without reranking. A chunk counts as relevant when it contains at least 2 of the question's answer terms. Result: `docs/s4-eval-report.json`.

| Metric | Without reranker | With reranker |
|---|---|---|
| recall@5 | 1.0 | 1.0 |
| MRR@5 | 0.746 | **0.819** |

Both find a relevant chunk in the top 5 for every question; the reranker puts it higher (+0.073 MRR). Example: for "first-line treatment for depression", the vector search ranks a chunk that only says `DEPRESSION` at #2, and the reranker replaces it with chunks that list the actual treatments.

A first run (`docs/s4-eval-report-v1.json`) used looser labels (one keyword was enough, so title chunks counted as correct) and showed MRR 0.833 → 0.757. The labels were made stricter because they rewarded chunks that only mention the topic. With 12 questions the set is small, so the gain should be confirmed on a larger golden set.

**Added latency:** average 4263 ms, max 7419 ms for reranking 20 chunks on CPU (`avgRerankMs` / `maxRerankMs`). Each response also shows `retrieveMs` and `rerankMs`.

**Config:** `APP_RERANK_ENABLED` (true), `APP_RERANK_BASE_URL`, `APP_RERANK_MODEL`, `APP_RERANK_MODEL_REVISION`, `APP_RERANK_CANDIDATES` (20), `APP_RERANK_TOP_K` (5), `APP_RERANK_MAX_CANDIDATES` (50), `APP_RERANK_TIMEOUT_MS` (10000).

**Tests:** 12 unit tests (`RerankerTest`, `EvalMetricsTest`, `PostSearchServiceTest`) cover reranking 20 → 5, the fallback when the reranker fails or returns invalid data, the reranker turned off, and invalid `topK`.

**Logs:** every search logs the query, candidate count, whether it was reranked and both timings. Every eval run logs recall@5 and MRR before and after.