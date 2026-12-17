# AI Study Mentor architecture

## System boundary

```mermaid
flowchart LR
  Browser[React 19 + Vite] -->|same origin /api| Edge[Vite proxy in development]
  Edge --> Security[CSRF and JWT filters]
  Security --> MVC[Spring MVC controllers]
  MVC --> Services[Application services]
  Services --> JPA[JPA repositories]
  Services --> Vector[JdbcTemplate vector search]
  MVC --> Stats[Dashboard aggregation]
  JPA --> DB[(PostgreSQL 17 + pgvector)]
  Vector --> DB
  Stats --> DB
  Services --> Local[Ollama on loopback]
  Services -. material summary only .-> Remote[Optional OpenAI Responses API]
```

The Maven project is a modular Spring Boot application. The browser sends credentials as cookies. Writes send a CSRF token retrieved from the same origin. The access token carries a UUID, and refresh tokens are stored as hashes with row locking for rotation. The client shares one in-flight refresh per tab and retries protected requests once. All resource identifiers from URLs are untrusted. Check the authenticated owner and course relationship before using a nested ID.

## Retrieval and generation

```mermaid
flowchart TD
  PDF[PDF upload] --> Validate[Signature, type, size and page checks]
  Validate --> Pages[PDFBox page extraction]
  Note[Text note] --> Chunk
  Pages --> Chunk[Normalize and chunk with overlap]
  Chunk --> Embed[Ollama bge-m3]
  Embed --> Store[(Chunks, pages and 1024-dimensional vectors)]
  Ask[Question + previous student question] --> Scope[Check course and session ownership]
  Scope --> Query[Embed query]
  Query --> Retrieve[Cosine retrieval in owned course]
  Store --> Retrieve
  Retrieve --> Filter[Top five, similarity at least 0.40, deduplicate]
  Filter -->|empty| Decline[Localized insufficient context response]
  Filter -->|evidence| Model[Qwen with excerpts and up to eight recent messages]
  Model --> Answer[Text plus server-selected source metadata]
  Answer --> History[(Session messages and JSONB sources)]
  Decline --> History
```

The normal PDF endpoint is `documents/upload`. Extraction and embedding run synchronously in one transaction. Failure rolls back the upload. The same atomic rule applies to new notes. The legacy `materials/upload` endpoint only extracts text. Retrieval uses a parameterized query with explicit user and course predicates, completed documents and non-null embeddings. A page reference identifies retrieved evidence. It does not establish that every sentence is correct. The stateless tutor endpoint omits storage. Session chat reads recent turns, releases the transaction for inference, locks and rechecks the session before saving a pair, and rejects stale history.

## Agent orchestration

```mermaid
flowchart TD
  Message[POST agent/message] --> Intent[Keyword intent classifier]
  Intent --> Route
  Task[POST agent/tasks with optional topic] --> Route[Authorized dispatch]
  Route --> Run[Log RUNNING in independent transaction]
  Run --> Tutor[Tutor service]
  Run --> Assessment[Quiz service]
  Run --> Coach[Study Coach service]
  Tutor --> Result
  Assessment --> Result
  Coach --> Result[Typed response or exception]
  Result --> Success[COMPLETED with task label]
  Result --> Failure[FAILED with task label]
```

These are application services with distinct responsibilities. The classifier uses ordered rules for plans, quizzes and recommendations, falling back to tutor questions. Direct service endpoints remain available. Only orchestration requests create agent runs. Agent messages have schema support but the orchestrator records task labels and status, without raw prompts. The assistant renders typed responses. Topic actions use explicit tasks, avoiding a second generation call.

## Personalized learning

```mermaid
flowchart LR
  Source[Note, PDF or course] --> Quiz[Five generated questions]
  Quiz --> Grade[Validate answers and grade on server]
  Grade --> Attempts[(Completed attempts and answers)]
  Attempts --> Analysis[Cached mistake analysis]
  Attempts --> Mastery[Course-locked topic recalculation]
  Mastery --> Coach[Weak topics first]
  Coach --> Plan[On-demand plan]
  Coach --> Recommend[Prioritized recommendations]
  Recommend --> Explain[Grounded explanation]
  Recommend --> Topic[Targeted quiz from matching chunks]
  Topic --> Grade
```

Generation hides answer keys and explanations until submission. A client submission key deduplicates identical retries for a quiz. A different payload with the same key returns 409. Legacy clients without a key can submit separate attempts. Mastery equals correct answers divided by all answered questions with the same trimmed topic, expressed as a percentage. A course lock serializes concurrent recalculations. The displayed overall mastery weights topics by answer count. Dashboard averages weight completed attempts equally. New coaching and analysis prompts use the selected language. Previously saved analyses and chat messages keep their original language. Recommendations and plans are generated on request and held in page state.

## Main database relationships

```mermaid
erDiagram
  USERS ||--o{ COURSES : owns
  USERS ||--o{ REFRESH_TOKENS : rotates
  COURSES ||--o{ STUDY_MATERIALS : contains
  COURSES ||--o{ DOCUMENTS : contains
  DOCUMENTS o|--o{ STUDY_MATERIALS : indexes
  DOCUMENTS ||--o{ DOCUMENT_CHUNKS : holds
  COURSES ||--o{ CHAT_SESSIONS : scopes
  USERS ||--o{ CHAT_SESSIONS : owns
  CHAT_SESSIONS ||--o{ CHAT_MESSAGES : records
  COURSES o|--o{ QUIZZES : covers
  STUDY_MATERIALS o|--o{ QUIZZES : supplies
  DOCUMENTS o|--o{ QUIZZES : supplies
  QUIZZES ||--o{ QUESTIONS : contains
  QUIZZES ||--o{ QUIZ_ATTEMPTS : assesses
  USERS ||--o{ QUIZ_ATTEMPTS : submits
  QUIZ_ATTEMPTS ||--o{ QUIZ_ANSWERS : records
  QUESTIONS ||--o{ QUIZ_ANSWERS : answers
  QUIZ_ATTEMPTS ||--o| QUIZ_AI_ANALYSES : caches
  COURSES ||--o{ TOPIC_MASTERY : tracks
  USERS ||--o{ TOPIC_MASTERY : earns
  COURSES ||--o{ STUDY_PLANS : supports
  STUDY_PLANS ||--o{ STUDY_TASKS : contains
  COURSES ||--o{ AGENT_RUNS : scopes
  AGENT_RUNS ||--o{ AGENT_MESSAGES : supports
```

Exactly one of material, document or course must own each quiz. Flyway V18 transfers source quizzes to the course before source deletion. Attempts, explanations, analyses and historical chats may still contain derived material after deletion. V19 adds the optional submission key and a partial unique index. Flyway owns schema evolution. Hibernate validates mappings at startup.
