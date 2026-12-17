ALTER TABLE quizzes
    ADD COLUMN course_id UUID
        REFERENCES courses(id)
        ON DELETE CASCADE;

ALTER TABLE quizzes
    DROP CONSTRAINT chk_quiz_source;

ALTER TABLE quizzes
    ADD CONSTRAINT chk_quiz_source
        CHECK (
            (
                material_id IS NOT NULL
                AND document_id IS NULL
                AND course_id IS NULL
            )
            OR
            (
                material_id IS NULL
                AND document_id IS NOT NULL
                AND course_id IS NULL
            )
            OR
            (
                material_id IS NULL
                AND document_id IS NULL
                AND course_id IS NOT NULL
            )
        );

CREATE INDEX idx_quizzes_course_id
    ON quizzes(course_id);
