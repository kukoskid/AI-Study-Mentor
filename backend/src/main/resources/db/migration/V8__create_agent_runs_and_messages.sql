
-- V8: Multi-Agent execution tracking and messages

CREATE TABLE agent_runs (
                            id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                            user_id UUID NOT NULL
                                REFERENCES users(id)
                                    ON DELETE CASCADE,

                            course_id UUID
                                REFERENCES courses(id)
                                    ON DELETE CASCADE,

                            agent_type VARCHAR(30) NOT NULL,

                            status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

                            input_text TEXT,

                            output_text TEXT,

                            error_message TEXT,

                            started_at TIMESTAMPTZ,

                            completed_at TIMESTAMPTZ,

                            created_at TIMESTAMPTZ NOT NULL
                                DEFAULT CURRENT_TIMESTAMP,

                            CONSTRAINT chk_agent_type
                                CHECK (
                                        agent_type IN (
                                                       'TUTOR',
                                                       'ASSESSMENT',
                                                       'STUDY_COACH',
                                                       'ORCHESTRATOR'
                                        )
                                    ),

                            CONSTRAINT chk_agent_run_status
                                CHECK (
                                        status IN (
                                                   'PENDING',
                                                   'RUNNING',
                                                   'COMPLETED',
                                                   'FAILED'
                                        )
                                    ),

                            CONSTRAINT chk_agent_run_timestamps
                                CHECK (
                                        completed_at IS NULL
                                        OR (
                                                started_at IS NOT NULL
                                                AND completed_at >= started_at
                                            )
                                    ),

                            CONSTRAINT chk_agent_run_lifecycle
                                CHECK (
                                        (
                                                    status = 'PENDING'
                                                AND started_at IS NULL
                                                AND completed_at IS NULL
                                            )
                                        OR (
                                                    status = 'RUNNING'
                                                AND started_at IS NOT NULL
                                                AND completed_at IS NULL
                                            )
                                        OR (
                                                    status IN ('COMPLETED', 'FAILED')
                                                AND started_at IS NOT NULL
                                                AND completed_at IS NOT NULL
                                            )
                                    )
);

CREATE INDEX idx_agent_runs_user_id
    ON agent_runs(user_id);

CREATE INDEX idx_agent_runs_course_id
    ON agent_runs(course_id);

CREATE INDEX idx_agent_runs_status
    ON agent_runs(status);

CREATE INDEX idx_agent_runs_created_at
    ON agent_runs(created_at DESC);


CREATE TABLE agent_messages (
                                id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                                agent_run_id UUID NOT NULL
                                    REFERENCES agent_runs(id)
                                        ON DELETE CASCADE,

                                role VARCHAR(20) NOT NULL,

                                content TEXT NOT NULL,

                                message_index INTEGER NOT NULL,

                                metadata JSONB NOT NULL DEFAULT '{}'::jsonb,

                                created_at TIMESTAMPTZ NOT NULL
                                    DEFAULT CURRENT_TIMESTAMP,

                                CONSTRAINT chk_agent_message_role
                                    CHECK (
                                            role IN (
                                                     'SYSTEM',
                                                     'USER',
                                                     'ASSISTANT',
                                                     'TOOL'
                                            )
                                        ),

                                CONSTRAINT chk_agent_message_index
                                    CHECK (message_index >= 0),

                                CONSTRAINT chk_agent_message_metadata
                                    CHECK (jsonb_typeof(metadata) = 'object'),

                                CONSTRAINT uq_agent_message_index
                                    UNIQUE (agent_run_id, message_index)
);

CREATE INDEX idx_agent_messages_run_id
    ON agent_messages(agent_run_id);
