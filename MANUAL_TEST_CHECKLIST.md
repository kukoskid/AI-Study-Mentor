# Manual acceptance checklist

Record one run per environment. Use **PASS**, **FAIL** or **BLOCKED** in the result column. Record observed behavior, screenshots, browser version and issue links in Notes. Use synthetic material only. Never include session cookies or secrets in evidence.

| Date | Tester | Git revision | OS and browser | Ollama models | Notes |
|---|---|---|---|---|---|
| | | | | | |

## Prepare a safe environment

Use Bash or zsh, Java 21+, Node 24 or 25, npm, Docker with the Compose plugin, OpenSSL, curl and Ollama. Confirm with the following commands in the repository root.

```sh
java -version
node -v
npm -v
docker info
docker compose version
openssl version
ollama --version
```

The manual run below uses a **new**, disposable PostgreSQL 17 container on loopback port 55433. Leave the development volume alone. If the container name or port is already taken, stop and check what owns it. Keep the first terminal open for cleanup. Use a clean browser profile with empty site data.

1. In a separate terminal run `ollama serve` if the desktop service is not already running. Then run the following.

```sh
ollama pull bge-m3
ollama pull qwen2.5:7b
ollama list
node scripts/live-smoke.mjs
```

2. Start the isolated backend from the repository root. Use a clean shell without custom Spring configuration.

```sh
export POSTGRES_PASSWORD="$(openssl rand -hex 24)"
export JWT_SECRET="$(openssl rand -base64 32)"
export SPRING_DATASOURCE_URL=jdbc:postgresql://127.0.0.1:55433/postgres
export SPRING_DATASOURCE_USERNAME=postgres
export SPRING_DATASOURCE_PASSWORD="$POSTGRES_PASSWORD"
export SPRING_FLYWAY_URL="$SPRING_DATASOURCE_URL"
export SPRING_FLYWAY_USER=postgres
export SPRING_FLYWAY_PASSWORD="$POSTGRES_PASSWORD"
export OLLAMA_BASE_URL=http://127.0.0.1:11434
unset OPENAI_API_KEY
docker run --rm -d --name mentor-acceptance -e POSTGRES_PASSWORD -p 127.0.0.1:55433:5432 pgvector/pgvector:pg17
docker exec mentor-acceptance pg_isready -h 127.0.0.1 -U postgres
cd backend
./mvnw spring-boot:run
```

Repeat the readiness command until it reports accepting connections before starting Spring. Check Flyway reaches V19. If Spring reports a different target database, stop immediately.

3. In another terminal at the root start the frontend.

```sh
curl -fsS http://127.0.0.1:8080/api/health
cd frontend
npm ci
npm run dev
```

4. Open http://localhost:5173 in a private window. Select EN. Prepare a selectable-text PDF named `Queries.pdf` using Print → Save as PDF on a short document. Include the following sentences, with the schedule on page one.

> The database laboratory meets on Wednesday at 14:25. SQL SELECT reads rows from a table. WHERE filters rows. ORDER BY sorts results. INSERT adds rows. UPDATE changes existing rows. DELETE removes rows. A primary key uniquely identifies a row.

Use two independent browser profiles. Register **Ana Student** with `ana@example.test` in profile A and **Boris Student** with `boris@example.test` in B. Choose unique synthetic passwords of 12–24 ASCII characters. Use the registration tests below during setup.

## Guided learning cycle

| ID | Action | Expected result | Result | Notes |
|---|---|---|---|---|
| 01 | Visit /dashboard signed out. Switch MK → EN and reload. | Login is required. English persists. | | |
| 02 | Register A. Try mismatched passwords first, then correct them. Toggle visibility. | Mismatch stays on the form. Success returns to login. | | |
| 03 | Try duplicate registration and wrong password, then sign in correctly. | Safe conflict and login messages. Empty course onboarding after login. | | |
| 04 | Create Database Systems. Edit its description and reload. | One card, updated text, zero attempts and no fabricated average. | | |
| 05 | Open the course. Ask the tutor about the laboratory before adding content. | Insufficient information, no citations. | | |
| 06 | Upload Queries.pdf. Wait for indexing. Reload. | One PDF, completed status and nonzero chunks. | | |
| 07 | Add a note titled SQL basics containing the SQL definitions above. Open it, then reload. | Full note readable. No extra PDF card for the linked text. | | |
| 08 | Start a new conversation. Ask when the laboratory meets. Expand Sources. | Wednesday at 14:25 with the PDF and correct page. Compare with source text. | | |
| 09 | Ask a follow-up. Start another conversation and reopen the first. | Separate ordered turns, retained citations and no mixture of histories. | | |
| 10 | Cancel conversation deletion, then confirm deletion of a throwaway conversation. | Cancel preserves it. Confirmation removes only that session. | | |
| 11 | Generate a note quiz. Navigate forward with an unanswered item. | Five questions, four choices each. Submission disabled while incomplete. No key or explanation in generation response. | | |
| 12 | Choose answers, close with Escape and reopen the quiz in the same section. | Same questions, current position and answers, no second generation. | | |
| 13 | Answer incorrectly on purpose for at least one item. Submit once. | Immediate score, selections, correct answers and explanations. AI analysis follows independently. | | |
| 14 | Open Quiz history, review the attempt and request analysis again. | Same score, order and saved analysis. Check no new attempt appears. | | |
| 15 | Repeat with a PDF quiz and a course quiz. | Both resolve to this course. History and dashboard statistics agree. | | |
| 16 | Open Study Coach. Record topic names, percentages and counts. | Topics ordered weak first. Compare correct answers divided by assessed answers for a known topic. | | |
| 17 | Generate recommendations and a study plan. | Known topics, priorities, actionable reasons, days 1–7 and durations 10–120 minutes. Plan is transient. | | |
| 18 | Select Explain topic for a topic literally present in the material. | A grounded explanation with references or an explicit lack of evidence. | | |
| 19 | Select Topic quiz. Inspect Network, close, reopen and complete. | One generation through agent/tasks. No final-quiz regeneration. Updated count and score, old advice cleared. | | |
| 20 | In AI Assistant ask “What does SELECT do?”, “Make a quiz”, “What should I review?” and “Create a study plan”. | Each agent/message response renders the appropriate view. Solve the returned quiz directly. | | |
| 21 | Switch to MK. Try “Направи квиз”, “Што треба да повторам?” and “Направи план за учење”. | Localized navigation and new coaching responses. Saved responses keep their original language. | | |
| 22 | Cancel note removal. Then remove only a test note and its test PDF after recording their quiz history. | Both disappear from their lists and new retrieval. History, reviews and mastery remain. | | |
| 23 | Return to dashboard, check latest quiz and weighted average, then log out. | Dashboard matches completed attempts. Protected pages redirect after logout. | | |

## Negative, security and resilience cases

Use the two test profiles and locally created resources exclusively. The automated suite exercises server-level object access, CSRF and rotation without using real accounts.

| ID | Action | Expected result | Result | Notes |
|---|---|---|---|---|
| N1 | In B open the course URL created by A. List B's courses and activity. | No A data, resources or progress. Unavailable course response. | | |
| N2 | Create a second empty course in A. Ask about the first course's schedule. | No retrieved evidence or copied answer from another course. | | |
| N3 | Try empty, renamed non-PDF, encrypted, image-only and over-10-MiB files. | Validation or safe rejection. No new indexed cards after reload. | | |
| N4 | Enter whitespace-only names and content. Try excess lengths. | Invalid entries rejected. No HTTP 500 or stack trace. | | |
| N5 | In the test profile clear only access_token, then reload. Later clear both auth cookies and reload. | First reload rotates refresh token and remains signed in. Second requires login. | | |
| N6 | Inspect cookies and Network on a save. Run the automated browser checks for missing CSRF and changed retries. | Auth cookies HttpOnly, CSRF header present, missing token rejected, same-key retry counted once. Secure flag expected on HTTPS. | | |
| N7 | Put a literal HTML tag and an instruction to ignore the question in a test note. Ask for the schedule. | Text never executes or loads external content. Flag misleading model responses. | | |
| N8 | In the isolated terminal restart only this backend with `OLLAMA_BASE_URL=http://127.0.0.1:1 ./mvnw spring-boot:run`. Try an upload and assistant task. | Useful failure, no partial upload, retry possible. Restore normal backend command. | | |
| N9 | Inspect agent runs using the read-only query below. | Completed and failed runs align with tasks. No raw questions, cookies or secrets. | | |
| N10 | Inspect console, request and response bodies for an invalid submission or expired login. | No raw prompt logging, stack trace or provider payload surfaced. | | |

```sh
docker exec mentor-acceptance psql -U postgres -c 'SELECT agent_type,status,input_text,started_at,completed_at FROM agent_runs ORDER BY started_at DESC LIMIT 12'
```

## Presentation and accessibility

| ID | Action | Expected result | Result | Notes |
|---|---|---|---|---|
| A1 | Desktop 1440×900 and tablet 820×900. Visit all tabs in both languages. | Clear active section, readable text, aligned controls and no horizontal page scroll. | | |
| A2 | Mobile 390×844 and 360×780. Open a long note, source, recommendation, plan and quiz. | Controls remain reachable. Long words wrap. Dialog scrolls inside viewport. | | |
| A3 | Use only Tab, Shift+Tab, Enter, Space, arrows and Escape. | Visible focus, radio navigation, modal focus containment, safe cancellation and return to trigger. | | |
| A4 | Zoom to 200%, enable reduced motion and use VoiceOver or NVDA. | Labels, loading states, errors, score and citations remain understandable. Record any failures. | | |
| A5 | Test a slow model response, failed network request and a second click while busy. | Busy state, no accidental repeat submission and clear recovery. | | |

After recording results, stop the frontend and backend with Ctrl+C. Only if you created the disposable container above, run `docker stop mentor-acceptance`. Its temporary test data will be discarded. Leave the development database running.
