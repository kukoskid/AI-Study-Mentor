package com.aistudymentor.backend.maintenance;

import com.aistudymentor.backend.repository.DocumentEmbeddingRepository;
import com.aistudymentor.backend.service.OpenAiEmbeddingService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@ConditionalOnProperty(
        name = "app.maintenance.reindex-embeddings",
        havingValue = "true"
)
public class EmbeddingReindexRunner implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;
    private final OpenAiEmbeddingService embeddingService;
    private final DocumentEmbeddingRepository embeddingRepository;

    public EmbeddingReindexRunner(
            JdbcTemplate jdbcTemplate,
            OpenAiEmbeddingService embeddingService,
            DocumentEmbeddingRepository embeddingRepository
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.embeddingService = embeddingService;
        this.embeddingRepository = embeddingRepository;
    }

    @Override
    public void run(ApplicationArguments args) {

        List<ChunkToReindex> chunks = jdbcTemplate.query(
                """
                SELECT id, content
                FROM document_chunks
                WHERE embedding IS NULL
                ORDER BY created_at, id
                """,
                (rs, rowNum) -> new ChunkToReindex(
                        rs.getObject("id", UUID.class),
                        rs.getString("content")
                )
        );

        System.out.println(
                "=== EMBEDDING REINDEX: " + chunks.size()
                        + " chunks to process ==="
        );

        int completed = 0;

        for (ChunkToReindex chunk : chunks) {

            if (chunk.content() == null
                    || chunk.content().isBlank()) {
                System.err.println(
                        "Skipping empty chunk: " + chunk.id()
                );
                continue;
            }

            try {
                float[] embedding =
                        embeddingService.embed(chunk.content());

                embeddingRepository.saveEmbedding(
                        chunk.id(),
                        embedding
                );

                completed++;

                System.out.println(
                        "Reindexed " + completed + "/"
                                + chunks.size()
                                + " - chunk " + chunk.id()
                );

            } catch (Exception e) {
                System.err.println(
                        "Failed to reindex chunk "
                                + chunk.id() + ": "
                                + e.getClass().getSimpleName()
                );
            }
        }

        System.out.println(
                "=== EMBEDDING REINDEX FINISHED: "
                        + completed + "/"
                        + chunks.size() + " ==="
        );
    }

    private record ChunkToReindex(
            UUID id,
            String content
    ) {
    }
}
