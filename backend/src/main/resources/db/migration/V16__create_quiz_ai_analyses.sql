-- V16: Persist AI mistake analyses for completed quiz attempts

CREATE TABLE quiz_ai_analyses (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    attempt_id UUID NOT NULL UNIQUE
        REFERENCES quiz_attempts(id)
        ON DELETE CASCADE,

    summary TEXT NOT NULL,

    weak_concepts JSONB NOT NULL DEFAULT '[]'::jsonb,

    recommendations JSONB NOT NULL DEFAULT '[]'::jsonb,

    created_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_ai_analysis_summary
        CHECK (length(trim(summary)) > 0),

    CONSTRAINT chk_ai_analysis_weak_concepts
        CHECK (jsonb_typeof(weak_concepts) = 'array'),

    CONSTRAINT chk_ai_analysis_recommendations
        CHECK (jsonb_typeof(recommendations) = 'array')
);
