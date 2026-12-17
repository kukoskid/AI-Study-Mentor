# AI Study Mentor

A bilingual university project for studying from course PDFs and notes. Students can ask a source-backed tutor questions, take quizzes, review errors and turn topic mastery into recommendations, study plans and targeted practice. A unified assistant dispatches natural-language requests to the existing tutor, assessment and coach services.

[Architecture and diagrams](ARCHITECTURE.md) · [Review](REVIEW_REPORT.md) · [Test evidence](TEST_REPORT.md) · [Acceptance checklist](MANUAL_TEST_CHECKLIST.md) · [Development guide](AGENTS.md)

## Stack and prerequisites

- Java 21 or a compatible newer JDK, Maven wrapper in `backend/`, Spring Boot 4, JPA, Spring Security, PDFBox and Flyway.
- Node.js 24 or 25 and npm. React 19, TypeScript, Vite 8, React Router and i18next.
- Docker with Compose v2, PostgreSQL 17 and pgvector. The Compose service only runs the database.
- Ollama with `bge-m3` and `qwen2.5:7b`. Initial downloads require network access and enough disk and memory for both models.
- Bash, OpenSSL and curl for the commands below. Use separate terminals starting in the repository root.

## Run locally

**Existing database:** enter the existing database password. Changing an environment variable does not rotate a password on a persistent PostgreSQL volume. If the Compose database is already healthy, skip the Compose startup command. Back up important data before applying new Flyway migrations. Never use a real database for automation.

**First installation:** choose a new strong password, store it securely and enter it at the prompt. Generate a fresh Base64 JWT secret for the session or use your existing key from a secret manager. Regenerating this key invalidates outstanding access tokens.

Terminal 1, only when the Ollama desktop service is not running

```sh
ollama serve
```

Terminal 2, database and backend

```sh
ollama pull bge-m3
ollama pull qwen2.5:7b
printf 'Database password: '
read -rs DB_PASSWORD
echo
export DB_PASSWORD
export JWT_SECRET="$(openssl rand -base64 32)"
docker compose up -d --wait postgres
cd backend
./mvnw spring-boot:run
```

Terminal 3, frontend

```sh
curl -fsS http://127.0.0.1:8080/api/health
cd frontend
npm ci
npm run dev
```

Open [localhost:5173](http://localhost:5173). Create an account, sign in and create a course. Add a small text-based PDF or note. Start with a question whose answer is stated directly in the material. No paid API is required for the main workflow.

## Configuration

| Variable | Purpose |
| --- | --- |
| `DB_PASSWORD` | Required for local Compose and backend. Use the existing password on an initialized volume. |
| `DB_USERNAME` | Backend account, defaults to `mentor` in local development. |
| `SPRING_DATASOURCE_URL` | Defaults to `jdbc:postgresql://localhost:5433/ai_study_mentor`. Flyway runs against this target at startup. |
| `JWT_SECRET` | Base64 encoding at least 32 cryptographically random bytes. Required. |
| `APP_COOKIES_SECURE` | Use `true` on HTTPS deployments. Local plain HTTP defaults to false. |
| `APP_AUTH_PER_MINUTE` | Combined login, registration and refresh requests per client address. Default 30. |
| `OLLAMA_BASE_URL` | Default `http://localhost:11434`. Use a trusted private endpoint. |
| `OLLAMA_CHAT_MODEL`, `OLLAMA_EMBEDDING_MODEL` | Defaults `qwen2.5:7b` and `bge-m3`. Changing the embedding model requires a vector compatibility and reindex plan. |
| `OPENAI_API_KEY`, `OPENAI_MODEL` | Optional external material summaries only. Leave unset for local-only operation. |
| `API_DOCS_ENABLED` | Defaults to false. Enable only for trusted local development. |

## Automated checks

The scripted checks create a new randomly mapped loopback PostgreSQL container and a temporary Ollama-compatible fixture. They never need the Compose volume, captured credentials or a real model. They require Docker and available local port 5197 for browser tests. The browser run builds a separate API on a dynamic port. The script stops its own services on exit.

```sh
(cd frontend && npm ci && npm run typecheck && npm run lint && npm test && npm run build)
(cd frontend && npx playwright install chromium --only-shell)
bash scripts/check.sh
bash scripts/check.sh browser
```

Use `node scripts/live-smoke.mjs` separately for a synthetic loopback model check. For the real API, database, retrieval and Ollama path run `bash scripts/check.sh live` after installing frontend dependencies. It uses a disposable database and synthetic material. Screenshots from the latest browser run are under `frontend/test-results/`. The workflow in `.github/workflows/verify.yml` runs validation only. No deployment is configured.

## Operational notes

- Vite proxies same-origin `/api` requests. For a real deployment serve the built SPA with history fallback, proxy the API on the same HTTPS origin, protect service ports, set secure cookies, enforce gateway request limits and configure backups and monitoring. Never expose the Vite development server or Ollama publicly.
- The health check confirms the API process responds. Check `ollama list` and `curl -fsS http://localhost:11434/api/tags` separately. A 502 can indicate a missing model, timeout or invalid response. New notes and PDFs need embeddings. A failed upload rolls back and can be retried.
- PDFs require selectable text, at most 10 MiB, 200 pages and 250,000 extracted characters. There is no OCR. A missing answer may mean the source was outside the five retrieved passages or below the relevance threshold.
- A 403 on a write can mean CSRF validation failed. Reload and sign in again. A 429 indicates a local rate or concurrency limit. Wait a minute before retrying.
- A database authentication failure usually indicates a password mismatch or an overriding datasource variable. Inspect `docker compose ps` with the correct environment. Do not discard the volume. Never edit an applied migration or use a schema reset to bypass validation.
- Model output can be wrong. Compare explanations with the cited pages. Deleting a source retains prior assessments and chats. Review retention requirements before processing private material.
