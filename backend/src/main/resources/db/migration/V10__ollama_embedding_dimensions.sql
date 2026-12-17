
-- Switch embedding dimensions from OpenAI (1536)
-- to Ollama nomic-embed-text (768).

DROP INDEX IF EXISTS idx_document_chunks_embedding_hnsw;

ALTER TABLE document_chunks
ALTER COLUMN embedding TYPE vector(768)
    USING NULL::vector(768);

CREATE INDEX idx_document_chunks_embedding_hnsw
    ON document_chunks
    USING hnsw (embedding vector_cosine_ops);
