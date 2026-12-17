# AI Study Mentor development guide

## Start here

- Run Git commands from the repository root. Check `git status --short` before and after changes. Preserve unrelated work.
- Edit active sources under `frontend/src` and `backend/src`. Exclude `*.bak*`, `target/`, `dist/` and `node_modules/` from searches and edits. Some historical source backups are tracked. Local request captures and dumps are excluded from new commits.
- Treat the root database dump, backend cookie jar and captured request and response files as sensitive. Never use them as fixtures, restore them for tests or include their contents in logs or commits. Use synthetic users and fresh secrets.

## Local development

1. Export `DB_PASSWORD` for the existing volume (or choose a new secret for a fresh install). From the root, `docker compose up -d --wait postgres` starts only PostgreSQL 17 with pgvector on loopback port 5433. The database is `ai_study_mentor`. Compose uses a persistent volume. Preserve it across restarts.
2. Start Ollama on port 11434. Pull missing models with `ollama pull bge-m3` and `ollama pull qwen2.5:7b`. The first supports batched indexing and search. The second supports tutor answers, quizzes, mistake analysis and coaching.
3. In `backend/`, use Java 21 and the Maven wrapper. Supply `JWT_SECRET` as Base64 encoding at least 32 random bytes. For a temporary local session use `export JWT_SECRET="$(openssl rand -base64 32)"`. Changing the secret invalidates existing access tokens. Run `./mvnw spring-boot:run`. Check `GET /api/health` on port 8080.
4. In `frontend/`, use npm with the committed lockfile. Run `npm ci` for a clean install and `npm run dev`. Vite serves port 5173 and proxies `/api` to port 8080. Serve the same API path in deployments.

See `backend/src/main/resources/application.yml` for configuration. Override database settings via `SPRING_DATASOURCE_URL`, `DB_USERNAME` and `DB_PASSWORD`. Local HTTP uses non-secure cookies. Keep the API bound to loopback during development. For HTTPS deployments set `APP_COOKIES_SECURE=true` and supply deployment-specific credentials.

## Trace a change through the stack

- React 19 and TypeScript use React Router in `frontend/src/App.tsx`. `AuthContext` loads the signed-in user, `ProtectedRoute` gates pages, `DashboardPage` manages courses and `CourseDetailPage` coordinates the PDF, notes, tutor, quiz, coach and unified assistant sections. Keep feature logic in the corresponding components and typed calls in `src/api/`.
- Use `apiRequest` from `src/api/client.ts` with paths relative to `/api`. Set `csrf: true` for mutations, including login and logout. It fetches `/auth/csrf`, sets `X-XSRF-TOKEN` and includes cookies. Protected 401s share one refresh and retry once. Preserve the X-Study-Language header for generated responses. Pass uploads as `FormData` with field `file`. Let the browser set the multipart boundary.
- Keep new interface copy in both `mk` and `en` in `src/i18n.ts`. Check loading, empty, error and retry states. Scope delayed responses to the active course, session or attempt.
- Spring Boot 4 sources live under `backend/src/main/java/com/aistudymentor/backend/`. Follow `controller` → `service` → `repository`. Use validated request DTOs and explicit response DTOs. Update TypeScript contracts and callers together with API changes.
- Derive the UUID principal from Spring Security. Verify course ownership and nested resource membership on the server before reading, calling a model or writing. Return 404 for inaccessible resources. Test with a second user and a different course belonging to the same user.
- Preserve HttpOnly access and refresh cookies, CSRF enforcement, BCrypt password hashing and locked rotation of hashed refresh tokens. Never store raw tokens in browser storage or log student text, passwords, cookies or model prompts.

## Persistence and feature rules

- Flyway owns the schema in `backend/src/main/resources/db/migration/`. Add the next unused version after the latest migration (currently V19). Keep Hibernate in validate mode and open-in-view disabled. Resolve lazy relationships within transactions. Prefer short transactions around reads and writes with model calls in between, as in `QuizService`.
- A text note creates a study material and a linked text document for retrieval. The UI uploads PDFs to `/courses/{courseId}/documents/upload`, which indexes pages. The separate `/materials/upload` endpoint extracts text into a material only. Document listing exposes PDFs only. The underlying documents table includes text. V18 moves source quizzes to their course on deletion, preserving attempts, history and mastery. Keep indexing atomic and validate each ordered batch of up to eight vectors.
- Preserve the PDF size and page checks, chunk ordering and page numbers. `DocumentEmbeddingRepository` uses JDBC for cosine search scoped by user and course. Keep `OpenAiEmbeddingService.DIMENSIONS`, the embedding model and pgvector column aligned (currently 1024). A model change needs a migration or reindex plan. The optional `app.maintenance.reindex-embeddings` runner processes only missing vectors across all courses.
- Despite their names, `OpenAiEmbeddingService`, `OpenAiRagService` and `OpenAiQuizService` use Ollama. Material summaries use `OpenAiService` and send material content to OpenAI when `OPENAI_API_KEY` is configured. Keep provider boundaries explicit and use synthetic content in tests.
- Tutor sessions persist messages and source metadata. `ChatHistoryService` passes up to eight previous messages to `RagTutorService`. Preserve session isolation, source deduplication and the no-relevant-results response. Treat retrieved text and model output as untrusted.
- Each quiz references exactly one material, document or course. Topic quizzes are course-backed. Generation currently produces five questions with four options each. Keep correct answers and explanations out of public questions. Validate one answer per question, grade server-side and flush answers before recalculating mastery from completed attempts. Verify ownership before returning cached analysis. V19 keys retries per user and quiz. Replaying changed answers under the same key must return 409. Refresh mastery on completion.
- Coach recommendations and plans use topic mastery. Plans are generated on demand. The assistant renders typed replies from `/agent/message` and the coach uses `/agent/tasks` for handoffs. Reuse QuizPanel with initialQuiz for an existing quiz. Agent tasks and keyword-classified messages dispatch through `AgentOrchestratorService`. Preserve independent run logging and both completion and failure paths.

## Verification

- In `backend/` run `./mvnw '-Dtest=!*IntegrationTest,!BackendApplicationTests' test` for the current unit suite. Use `./mvnw -Dtest=QuizSubmissionServiceTest test` for a focused example.
- From the root use `bash scripts/check.sh` for the full backend suite. It starts a fresh loopback pgvector container and deterministic local Ollama fixture. Direct Spring integration tests can commit to the configured database. Never point them at development data. Preserve CSRF, ownership and retry tests.
- In `frontend/` run `npm run typecheck`, `npm run lint`, `npm test` and `npm run build`. Node 24+ runs the API tests. Keep UI strings in both language dictionaries. Use the local Manrope font, Lucide icons, shared modal, loading, error and score components. Render model text through safe React nodes.
- After installing `npx playwright install chromium --only-shell` under `frontend/`, run `bash scripts/check.sh browser` from the root. It packages a separate API and drives Vite on 5197. Screenshots use fabricated study content under `frontend/test-results/`. Use `bash scripts/check.sh live` only for the optional loopback Ollama check.
- The authentication threshold is raised for bulk MockMvc account setup only. Browser and live modes use application defaults. Test model failures, empty courses and delayed responses. Record executed checks, blockers and whether inference was real or stubbed. Keep README, architecture, review and test records aligned with behavior.
