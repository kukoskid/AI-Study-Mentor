ALTER TABLE study_materials
ADD COLUMN document_id UUID;

ALTER TABLE study_materials
ADD CONSTRAINT fk_study_materials_document
FOREIGN KEY (document_id)
REFERENCES documents(id)
ON DELETE SET NULL;

CREATE INDEX idx_study_materials_document_id
ON study_materials(document_id);
