
package com.aistudymentor.backend.service;

import com.aistudymentor.backend.entity.DocumentChunk;
import com.aistudymentor.backend.repository.DocumentChunkRepository;
import com.aistudymentor.backend.repository.DocumentEmbeddingRepository;
import com.aistudymentor.backend.repository.DocumentRepository;

import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class DocumentEmbeddingService {

    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository chunkRepository;
    private final DocumentEmbeddingRepository embeddingRepository;
    private final OpenAiEmbeddingService embeddingService;

    public DocumentEmbeddingService(
            DocumentRepository documentRepository,
            DocumentChunkRepository chunkRepository,
            DocumentEmbeddingRepository embeddingRepository,
            OpenAiEmbeddingService embeddingService
    ) {
        this.documentRepository = documentRepository;
        this.chunkRepository = chunkRepository;
        this.embeddingRepository = embeddingRepository;
        this.embeddingService = embeddingService;
    }

    public int generateEmbeddings(
            UUID userId,
            UUID documentId
    ) {

        // Проверка дали документот му припаѓа на корисникот.
        // Без пристап до LAZY Course entity.
        if (!documentRepository.existsByIdAndOwnerId(
                documentId,
                userId
        )) {
            throw new ResponseStatusException(
                    NOT_FOUND,
                    "Document not found"
            );
        }

        // Ги вчитуваме chunks директно преку documentId.
        List<DocumentChunk> chunks =
                chunkRepository.findByDocumentIdOrderByChunkIndexAsc(
                        documentId
                );

        int count = 0;

        for (DocumentChunk chunk : chunks) {

            // Генерирање embedding преку OpenAI.
            float[] vector = embeddingService.embed(
                    chunk.getContent()
            );

            // Зачувување на embedding во PostgreSQL pgvector.
            embeddingRepository.saveEmbedding(
                    chunk.getId(),
                    vector
            );

            count++;
        }

        return count;
    }
}
