
-- V7: Topic mastery and personalized study plans

CREATE TABLE topic_mastery (
                               id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                               user_id UUID NOT NULL
                                   REFERENCES users(id)
                                       ON DELETE CASCADE,

                               course_id UUID NOT NULL
                                   REFERENCES courses(id)
                                       ON DELETE CASCADE,

                               topic_name VARCHAR(255) NOT NULL,

                               mastery_score NUMERIC(5,2) NOT NULL DEFAULT 0,

                               assessment_count INTEGER NOT NULL DEFAULT 0,

                               last_assessed_at TIMESTAMPTZ,

                               created_at TIMESTAMPTZ NOT NULL
                                   DEFAULT CURRENT_TIMESTAMP,

                               updated_at TIMESTAMPTZ NOT NULL
                                   DEFAULT CURRENT_TIMESTAMP,

                               CONSTRAINT uq_topic_mastery
                                   UNIQUE (user_id, course_id, topic_name),

                               CONSTRAINT chk_mastery_score
                                   CHECK (mastery_score BETWEEN 0 AND 100),

                               CONSTRAINT chk_assessment_count
                                   CHECK (assessment_count >= 0)
);

CREATE INDEX idx_topic_mastery_user_course
    ON topic_mastery(user_id, course_id);


CREATE TABLE study_plans (
                             id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                             user_id UUID NOT NULL
                                 REFERENCES users(id)
                                     ON DELETE CASCADE,

                             course_id UUID NOT NULL
                                 REFERENCES courses(id)
                                     ON DELETE CASCADE,

                             title VARCHAR(255) NOT NULL,

                             description TEXT,

                             status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',

                             start_date DATE,

                             end_date DATE,

                             created_at TIMESTAMPTZ NOT NULL
                                 DEFAULT CURRENT_TIMESTAMP,

                             updated_at TIMESTAMPTZ NOT NULL
                                 DEFAULT CURRENT_TIMESTAMP,

                             CONSTRAINT chk_study_plan_status
                                 CHECK (
                                         status IN (
                                                    'ACTIVE',
                                                    'COMPLETED',
                                                    'ARCHIVED'
                                         )
                                     ),

                             CONSTRAINT chk_study_plan_dates
                                 CHECK (
                                         start_date IS NULL
                                         OR end_date IS NULL
                                         OR end_date >= start_date
                                     )
);

CREATE INDEX idx_study_plans_user_course
    ON study_plans(user_id, course_id);


CREATE TABLE study_tasks (
                             id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                             study_plan_id UUID NOT NULL
                                 REFERENCES study_plans(id)
                                     ON DELETE CASCADE,

                             title VARCHAR(255) NOT NULL,

                             description TEXT,

                             topic_name VARCHAR(255),

                             priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',

                             status VARCHAR(20) NOT NULL DEFAULT 'TODO',

                             due_date DATE,

                             completed_at TIMESTAMPTZ,

                             created_at TIMESTAMPTZ NOT NULL
                                 DEFAULT CURRENT_TIMESTAMP,

                             updated_at TIMESTAMPTZ NOT NULL
                                 DEFAULT CURRENT_TIMESTAMP,

                             CONSTRAINT chk_study_task_priority
                                 CHECK (
                                         priority IN (
                                                      'LOW',
                                                      'MEDIUM',
                                                      'HIGH'
                                         )
                                     ),

                             CONSTRAINT chk_study_task_status
                                 CHECK (
                                         status IN (
                                                    'TODO',
                                                    'IN_PROGRESS',
                                                    'COMPLETED'
                                         )
                                     ),

                             CONSTRAINT chk_study_task_completion
                                 CHECK (
                                         (
                                                     status = 'COMPLETED'
                                                 AND completed_at IS NOT NULL
                                             )
                                         OR
                                         (
                                                     status <> 'COMPLETED'
                                                 AND completed_at IS NULL
                                             )
                                     )
);

CREATE INDEX idx_study_tasks_plan_id
    ON study_tasks(study_plan_id);

CREATE INDEX idx_study_tasks_due_date
    ON study_tasks(due_date);
