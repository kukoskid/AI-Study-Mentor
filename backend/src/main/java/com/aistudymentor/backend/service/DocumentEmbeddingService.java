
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

        // Validate a whole batch before writing vectors in input order.
        for (int start = 0; start < chunks.size(); start += 8) {
            List<DocumentChunk> batch = chunks.subList(start, Math.min(start + 8, chunks.size()));
            List<float[]> vectors = embeddingService.embedBatch(
                    batch.stream().map(DocumentChunk::getContent).toList());
            for (int i = 0; i < batch.size(); i++) {
                embeddingRepository.saveEmbedding(batch.get(i).getId(), vectors.get(i));
            }
        }
        return chunks.size();
    }
}
