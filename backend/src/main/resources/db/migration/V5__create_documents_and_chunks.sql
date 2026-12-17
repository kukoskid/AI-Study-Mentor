
-- V5: Documents and document chunks for RAG

CREATE TABLE documents (
                           id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                           course_id UUID NOT NULL
                               REFERENCES courses(id)
                                   ON DELETE CASCADE,

                           title VARCHAR(255) NOT NULL,

                           original_filename VARCHAR(255),

                           content_type VARCHAR(100),

                           processing_status VARCHAR(30) NOT NULL
                                               DEFAULT 'PENDING',

                           page_count INTEGER,

                           error_message TEXT,

                           created_at TIMESTAMPTZ NOT NULL
                                               DEFAULT CURRENT_TIMESTAMP,

                           updated_at TIMESTAMPTZ NOT NULL
                                               DEFAULT CURRENT_TIMESTAMP,

                           CONSTRAINT chk_document_status
                               CHECK (
                                       processing_status IN (
                                                             'PENDING',
                                                             'PROCESSING',
                                                             'COMPLETED',
                                                             'FAILED'
                                       )
                                   ),

                           CONSTRAINT chk_document_page_count
                               CHECK (
                                       page_count IS NULL OR page_count > 0
                                   )
);

CREATE INDEX idx_documents_course_id
    ON documents(course_id);

CREATE INDEX idx_documents_status
    ON documents(processing_status);


CREATE TABLE document_chunks (
                                 id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                                 document_id UUID NOT NULL
                                     REFERENCES documents(id)
                                         ON DELETE CASCADE,

                                 chunk_index INTEGER NOT NULL,

                                 page_number INTEGER NOT NULL,

                                 content TEXT NOT NULL,

                                 token_count INTEGER,

                                 created_at TIMESTAMPTZ NOT NULL
                                                     DEFAULT CURRENT_TIMESTAMP,

                                 CONSTRAINT uq_document_chunk_index
                                     UNIQUE (document_id, chunk_index),

                                 CONSTRAINT chk_chunk_index
                                     CHECK (chunk_index >= 0),

                                 CONSTRAINT chk_chunk_page
                                     CHECK (page_number > 0),

                                 CONSTRAINT chk_chunk_token_count
                                     CHECK (
                                             token_count IS NULL OR token_count >= 0
                                         )
);

CREATE INDEX idx_document_chunks_document_id
    ON document_chunks(document_id);

CREATE INDEX idx_document_chunks_page_number
    ON document_chunks(document_id, page_number);
