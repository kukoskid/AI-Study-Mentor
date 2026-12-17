package com.aistudymentor.backend.repository;

import com.aistudymentor.backend.dto.DocumentSearchResult;
import com.aistudymentor.backend.service.OpenAiEmbeddingService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public class DocumentEmbeddingRepository {

    private static final int DIMENSIONS =
            OpenAiEmbeddingService.DIMENSIONS;

    private final JdbcTemplate jdbcTemplate;

    public DocumentEmbeddingRepository(
            JdbcTemplate jdbcTemplate
    ) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void saveEmbedding(
            UUID chunkId,
            float[] embedding
    ) {
        String vector = toPgVector(embedding);

        int updated = jdbcTemplate.update(
                """
                UPDATE document_chunks
                SET embedding = CAST(? AS vector)
                WHERE id = ?
                """,
                vector,
                chunkId
        );

        if (updated != 1) {
            throw new IllegalArgumentException(
                    "Document chunk not found: " + chunkId
            );
        }
    }

    public List<DocumentSearchResult> searchSimilarChunks(
            UUID userId,
            UUID courseId,
            float[] queryEmbedding,
            int limit
    ) {

        if (limit < 1 || limit > 20) {
            throw new IllegalArgumentException(
                    "Limit must be between 1 and 20"
            );
        }

        String vector = toPgVector(queryEmbedding);

        return jdbcTemplate.query(
                """
                SELECT
                    dc.id AS chunk_id,
                    d.id AS document_id,
                    d.title AS document_title,
                    dc.page_number,
                    dc.content,
                    1 - (
                        dc.embedding <=> CAST(? AS vector)
                    ) AS similarity
                FROM document_chunks dc
                JOIN documents d
                    ON d.id = dc.document_id
                JOIN courses c
                    ON c.id = d.course_id
                WHERE c.user_id = ?
                  AND c.id = ?
                  AND d.processing_status = 'COMPLETED'
                  AND dc.embedding IS NOT NULL
                ORDER BY dc.embedding <=> CAST(? AS vector)
                LIMIT ?
                """,
                (rs, rowNum) -> new DocumentSearchResult(
                        rs.getObject("chunk_id", UUID.class),
                        rs.getObject("document_id", UUID.class),
                        rs.getString("document_title"),
                        rs.getInt("page_number"),
                        rs.getString("content"),
                        rs.getDouble("similarity")
                ),
                vector,
                userId,
                courseId,
                vector,
                limit
        );
    }

    private String toPgVector(float[] embedding) {

        if (embedding == null
                || embedding.length != DIMENSIONS) {
            throw new IllegalArgumentException(
                    "Embedding must have exactly "
                            + DIMENSIONS
                            + " dimensions"
            );
        }

        StringBuilder result = new StringBuilder("[");

        for (int i = 0; i < embedding.length; i++) {

            if (!Float.isFinite(embedding[i])) {
                throw new IllegalArgumentException(
                        "Embedding contains invalid values"
                );
            }

            if (i > 0) {
                result.append(",");
            }

            result.append(embedding[i]);
        }

        return result.append("]").toString();
    }
}