# Verification results

**Run date** 17 December 2026 · macOS arm64 · OpenJDK 23.0.1 targeting Java 21 · Node 25.9.0 · PostgreSQL 17 with pgvector · Playwright Chromium headless shell.

The checks used synthetic users, temporary signing keys and separate loopback-only PostgreSQL containers. The development database and backup were left untouched. Tests in the backend suite include MockMvc, Mockito, local HTTP fixtures and database integration tests. The deterministic model fixture is in `scripts/model-stub.mjs`. Only the bulk backend suite sets a higher local authentication request allowance for repeated setup. The browser and live runs use normal limits.

## Baseline and final checks

| Check | Result | Evidence |
|---|---|---|
| Baseline backend before major edits | PASS | 228 tests, 0 failures, 0 errors, 0 skipped. All 17 migrations applied to a fresh container. Temporary embedding stub used. |
| Baseline web client | Build passed, 8 lint warnings | No frontend tests were configured. Vite 8.3.5, 363.92 kB JS and 112.04 kB compressed. |
| `bash scripts/check.sh` | PASS | 234 tests, 0 failures, 0 errors, 0 skipped. All 19 Flyway migrations applied. Maven reported 2 min 51 s on the final run. |
| `npm ci` in a clean temporary copy | PASS | 44 packages installed. |
| `npm run typecheck` | PASS | TypeScript project build, including Playwright configuration and scenarios. |
| `npm run lint` | PASS | No diagnostics for application, browser tests, Node tests or build configurations. |
| `npm test` | PASS | 3 Node tests covering concurrent 401 recovery, safe login errors, multipart headers and HTTP 204. |
| `npm run build` | PASS | Vite 8.4.4. JS 368.70 kB, gzip 116.55 kB. CSS 15.00 kB, gzip 6.84 kB. Font subsets emitted separately. |
| `bash scripts/check.sh browser` | PASS | 2 Playwright scenarios, 14.1 seconds of browser test time. Actual React, proxy, Spring API, cookies, CSRF, PDFBox, SQL and pgvector. Deterministic embedding and chat results. |
| `bash scripts/check.sh live` | PASS | Real local Ollama, Spring, authentication and pgvector. Empty course returned no sources. The indexed synthetic note returned the correct weekday and time with one page-one source. |
| Local model probe | PASS | Direct calls to /api/embed and /api/chat. Two 1024-dimensional vectors, dot product about 0.746 and correct schedule. The equivalent probe is provided in scripts/live-smoke.mjs. |
| Dependency checks | PASS for returned results | npm initially reported one critical Vite advisory. The corrected lockfile reported zero. An OSV batch lookup of 118 runtime Maven coordinates returned no advisory matches. This snapshot excludes non-runtime dependencies and cannot prove absence of vulnerabilities. |
| Working tree | Reviewed | `git diff HEAD --check` clean. Checked changed paths and new files. All 18 untracked sensitive captures and backup files still existed on disk. No deployment or history rewrite. |

## Coverage

The six added Java tests cover cross-user edit denial and CSRF, duplicate registration, request-window isolation, representative PDF sampling, invalid embedding counts and dimensions, and ordered embedding batches. Existing tests exercise login, refresh rotation, logout, user isolation, documents, summaries, grading, attempts, mistake reports, chat, tutor fallback, topic scores, structured coach responses, intent classification, handoffs and execution logging. The existing mastery tests now mock the locked course lookup. Their assertions remain in place.

The primary browser scenario signs up, signs in, creates and edits a course, clears only the access cookie and verifies recovery. It checks rollback on simulated model failure, uploads a generated PDF, adds a note, reloads the document list and asks the persistent tutor a question. It expands real stored citations and checks that a literal script string does not create a script element. It solves a note quiz, verifies missing CSRF rejection, an identical retry returning the same attempt and changed answers returning conflict. It checks review and analysis, requests recommendations, a plan, an explanation and a targeted quiz. Closing and reopening generates no second quiz. Two correct answers out of five followed by five out of five produce **40% then 70%** mastery and ten assessed answers. The test checks natural-language assistant actions, language switching, source deletion with two attempts retained, dashboard average, logout and a protected 401. The second scenario tests password visibility, invalid sign-in feedback and persistent Macedonian selection at 360 pixels.

Playwright captured 21 synthetic screenshots across seven views at widths 1440, 820 and 390. The tests checked page-level horizontal overflow. Representative screenshots were visually inspected, including the mobile quiz close control after refinement. Selected captures are retained for review.

[Sign in](docs/qa/login-1440.png) · [Dashboard](docs/qa/dashboard-1440.png) · [Study Coach](docs/qa/coach-820.png) · [Mobile quiz](docs/qa/quiz-390.png) · [Mobile assistant](docs/qa/assistant-390.png)

## Failures encountered during verification

- An earlier audit run with the embedding provider disabled had 13 material-setup failures. Isolated deterministic runs supply a local provider, and the browser suite tests a failed request separately.
- System Chrome timed out during page initialization. Switching to Playwright's installed headless shell resolved startup. Separate runs exposed a prefilled text area label issue and a CSRF rejection from a direct replay. The edit field now has an explicit label. Browser replay fetches CSRF through the page, and the missing-token assertion remains.
- The first clean-copy lint run traversed vendor packages because the temporary copy lacked Git ignore files. The lint script now names the project source and test paths explicitly. Clean-copy and repository runs passed.
- The first OSV request encountered a Python certificate-store error. Retrying through curl with system certificate verification succeeded. No TLS checks were disabled.

## Remaining verification

No known automated failures remain in the final local runs. The CI workflow was authored but not executed on a remote runner. No external OpenAI requests, live full quiz or coach quality assessment, production traffic tests, accessibility certification, independent security assessment, historical database upgrade rehearsal or Safari/Firefox/device matrix was performed. Manual testing should use [the checklist](MANUAL_TEST_CHECKLIST.md). Fixed model responses establish integration behavior, not general educational accuracy.
