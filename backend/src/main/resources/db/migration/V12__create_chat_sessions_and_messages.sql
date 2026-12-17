-- V12: Persistent AI Tutor conversation history

CREATE TABLE chat_sessions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    user_id UUID NOT NULL
        REFERENCES users(id) ON DELETE CASCADE,

    course_id UUID NOT NULL
        REFERENCES courses(id) ON DELETE CASCADE,

    title VARCHAR(200) NOT NULL DEFAULT 'Нов разговор',

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_chat_sessions_user_course
    ON chat_sessions(user_id, course_id, updated_at DESC);


CREATE TABLE chat_messages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    session_id UUID NOT NULL
        REFERENCES chat_sessions(id) ON DELETE CASCADE,

    role VARCHAR(20) NOT NULL,

    content TEXT NOT NULL,

    sources JSONB NOT NULL DEFAULT '[]'::jsonb,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_chat_message_role
        CHECK (role IN ('USER', 'ASSISTANT')),

    CONSTRAINT chk_chat_message_content
        CHECK (length(trim(content)) > 0),

    CONSTRAINT chk_chat_message_sources
        CHECK (jsonb_typeof(sources) = 'array')
);

CREATE INDEX idx_chat_messages_session_created
    ON chat_messages(session_id, created_at, id);
