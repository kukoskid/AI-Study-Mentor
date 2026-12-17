-- Transfer quiz ownership to the course before a source is removed.
-- Existing attempts, reviews and mastery remain part of the learning record.
CREATE FUNCTION retain_source_quizzes() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF TG_TABLE_NAME = 'documents' THEN
        UPDATE quizzes SET course_id = OLD.course_id, document_id = NULL
        WHERE document_id = OLD.id AND EXISTS (SELECT 1 FROM courses WHERE id = OLD.course_id);
    ELSE
        UPDATE quizzes SET course_id = OLD.course_id, material_id = NULL
        WHERE material_id = OLD.id AND EXISTS (SELECT 1 FROM courses WHERE id = OLD.course_id);
    END IF;
    RETURN OLD;
END;
$$;
CREATE TRIGGER retain_material_history BEFORE DELETE ON study_materials
FOR EACH ROW EXECUTE FUNCTION retain_source_quizzes();
CREATE TRIGGER retain_document_history BEFORE DELETE ON documents
FOR EACH ROW EXECUTE FUNCTION retain_source_quizzes();

CREATE INDEX idx_completed_history ON quiz_attempts(user_id, submitted_at DESC, quiz_id)
WHERE status = 'COMPLETED';
