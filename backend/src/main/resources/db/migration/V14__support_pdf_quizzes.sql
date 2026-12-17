ALTER TABLE quizzes
    ALTER COLUMN material_id DROP NOT NULL;

ALTER TABLE quizzes
    ADD COLUMN document_id UUID
        REFERENCES documents(id)
        ON DELETE CASCADE;

ALTER TABLE quizzes
    ADD CONSTRAINT chk_quiz_source
        CHECK (
            (material_id IS NOT NULL AND document_id IS NULL)
            OR
            (material_id IS NULL AND document_id IS NOT NULL)
        );

CREATE INDEX idx_quizzes_document_id
    ON quizzes(document_id);
