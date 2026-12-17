-- Switch embeddings from nomic-embed-text (768)
-- to multilingual bge-m3 (1024).
--
-- Existing embeddings are incompatible with the new model.
-- Preserve document chunks and text, but clear old vectors.

DROP INDEX IF EXISTS idx_document_chunks_embedding_hnsw;

ALTER TABLE document_chunks
ALTER COLUMN embedding TYPE vector(1024)
    USING NULL::vector(1024);

CREATE INDEX idx_document_chunks_embedding_hnsw
    ON document_chunks
    USING hnsw (embedding vector_cosine_ops);
