# Engineering review and implementation record

Review date: 17 December 2026. Baseline: `54b03f4` plus the existing staged development guide. Scope covered active React routes, API clients, security filters, controllers, service and repository flows, DTOs and entities, SQL migrations, configuration and automated tests. Historical backups are excluded from the build. The existing database, dump and captured sessions were never used as test inputs.

## Execution plan and outcome

1. Inventory the working tree and authentication, retrieval, quiz and coach paths. Establish the 228-test baseline with isolated PostgreSQL and deterministic embedding responses.
2. Preserve ownership and CSRF checks, narrow sensitive data exposure, make source deletion safe for history, and improve model and database failure behavior.
3. Bind the redesigned bilingual student experience to the verified APIs. Connect natural-language requests to the existing orchestrator.
4. Exercise the main workflow using browser automation and synthetic data. Run a separate local model check. Document setup, remaining risk and acceptance criteria.

## Findings and changes

| Priority | Observed problem | Implementation and evidence |
|---|---|---|
| High | A PostgreSQL dump, authentication cookies, password-bearing requests and captured responses were tracked. | Removed 18 artifacts from the Git index with local files preserved. Added ignore rules. History still contains previous versions. Do not publish this history. |
| High | Default database password embedded in configuration, verbose SQL and raw retrieval questions logged. | Required a database secret in Compose, removed the fallback password and debug logs, disabled SQL output and default API docs, limited the API bind address to loopback. |
| High | Client access ended after 15 minutes despite server rotation support. | Single-flight CSRF acquisition and refresh, one protected retry and an expired-session event. The access cookie lifetime follows JWT configuration. Unit and browser checks cover this. |
| High | Unbounded prompt and extraction work, synchronous model calls without explicit RAG timeouts. | Input limits, PDF checks and extracted text budget, rate and concurrency guard, bounded recent messages, batch embedding and explicit model timeouts. See residual limits below. |
| High | A PDF could commit as completed before vectors were saved. Notes appeared among PDFs. | One transaction for the complete indexed upload, MIME-based listing, separate note deletion, grouped chunk counts and safe text filenames. Browser test simulates a provider outage and checks after reload. |
| High | Deleting sources cascaded into assessment history, leaving mastery without supporting attempts. | V18 transfers assessments to the same course before source removal. The browser test verifies two attempts remain after deleting the note. |
| High | Repeated submission could add duplicate attempts and concurrent recalculation could overwrite progress. | V19 adds optional retry keys. Quiz locking and payload comparison return the original attempt for an identical retry or 409 for a changed payload. A course lock serializes mastery writes. Assessment time uses the most recent actual attempt for each topic. |
| Medium | Chat pulled the whole session and kept a database transaction open during inference. | Fetch at most eight messages, release the connection during inference and compare message IDs under the session lock before saving both turns. |
| Medium | Summary's internal method call bypassed its transaction annotation. Concurrent analysis writes could race. | Explicit read transaction for material loading and an attempt lock before checking for an existing analysis. Two overlapping requests can still perform duplicate inference. |
| Medium | Quiz persistence logic repeated in three places and long PDFs favored early passages. | Shared persistence and public DTO construction, evenly spaced sampling, filtering for topic-bearing chunks, and preserving selected topic spelling. New tests cover late chapters and the coach handoff. |
| Medium | Errors could leak implementation details or appear as raw status codes. | Sanitized problem details for expected failures, security and rate responses, explicit registration conflicts, localized client errors and busy states. |
| Medium | Dashboard had no aggregate learning view or editing path. | Owner-scoped PUT and progress query, recent quiz by course, real completed counts and weighted score. Ownership and edit checks added. |
| Medium | Agent message API had no unified interface. Dialog state and analysis could outlive the displayed attempt. | Assistant and coach render typed outcomes, route topic actions directly and reuse a keyed quiz dialog. Open and close preserve a quiz within its section. Analysis is scoped to an attempt. |
| Medium | Hardcoded interface copy, emoji icons, uneven navigation and no automated frontend checks. | Local font, SVGs, shared controls, native dialogs, loading and empty states, translated labels and errors, responsive workspace and automated browser checks. |
| High | npm reported a critical advisory for the existing Vite version. | Updated the locked Vite version from 8.3.5 to 8.4.4. See [the advisory](https://github.com/advisories/GHSA-p4f5-76q4-ffq7) and the audit record in TEST_REPORT.md. |

## Security boundaries

The review used OWASP guidance on [REST APIs](https://cheatsheetseries.owasp.org/cheatsheets/REST_Security_Cheat_Sheet.html), [file uploads](https://cheatsheetseries.owasp.org/cheatsheets/File_Upload_Cheat_Sheet.html) and [LLM prompt injection](https://cheatsheetseries.owasp.org/cheatsheets/LLM_Prompt_Injection_Prevention_Cheat_Sheet.html).

- The API keeps BCrypt, HttpOnly SameSite cookies, token type validation, hashed and locked refresh rotation, CSRF and default authentication. No permissive cross-origin policy was added. Use HTTPS and secure cookies outside loopback. Access JWTs remain valid until expiry if copied before logout.
- Course and session checks bind nested resources to the authenticated UUID. Similarity SQL binds both user and course. Dashboard aggregation applies owner and submitting user predicates. Externally supplied query values use repository parameters or JDBC parameters.
- Uploaded text is data. The model cannot issue SQL or call privileged tools. The answer renderer emits React text with a limited bold and inline-code Markdown subset. It does not parse raw HTML or load model-supplied resources. Citations come from retrieval. The browser fixture deliberately returns a literal script tag to test this boundary.
- Client-side controls complement server validation. Model responses are checked for expected structure, types, options, indices, topic membership, priorities, numeric bounds and selected script where applicable. Prompt instructions and validation cannot fully prevent hallucination or indirect injection.
- An optional summary endpoint transmits material to OpenAI only when configured and requested. It was not invoked against a paid endpoint. Other default model paths are local.

## Outstanding release risks

1. Rotate any real credentials previously captured and invalidate relevant sessions. Historical Git cleanup requires a coordinated decision. No history rewrite or account changes were performed.
2. This is a local acceptance candidate. Before public service, provide TLS, secure cookie deployment configuration, trusted proxy settings, request body limits, retention and backup procedures, monitoring and infrastructure-level limits. Current counters reset each minute and operate per process. A shared proxy address may group users.
3. PDF parsing runs in process. Bounds on input size, pages and extracted text cannot guarantee protection against all parser resource exhaustion. Use a sandboxed worker and malware scanning for untrusted public uploads. Requests still wait for embeddings, and failed note indexing rolls back the save. Preserve the draft and retry.
4. The exact topic filter can miss synonyms. Very large courses can exceed the generation budget. The coach uses answers with nonempty topic names. Some older quizzes have no topic. History, materials and mastery still need pagination or aggregation for large deployments.
5. Generated plans and unsubmitted quizzes are transient across navigation or reload. Stored analysis and chats retain their original language. The classifier is rule-based. New coaching text follows the selected language, while quiz questions use the source language. Model quality needs subject-specific evaluation.
6. No public deployment, live student study, browser matrix, screen-reader certification, high-load benchmark or external penetration test was performed. Use the acceptance checklist and record any model errors before presenting.
