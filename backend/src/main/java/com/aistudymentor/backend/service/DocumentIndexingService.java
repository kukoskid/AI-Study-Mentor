package com.aistudymentor.backend.service;

import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class DocumentIndexingService {

    private final DocumentProcessingService processingService;
    private final DocumentEmbeddingService embeddingService;

    public DocumentIndexingService(
            DocumentProcessingService processingService,
            DocumentEmbeddingService embeddingService
    ) {
        this.processingService = processingService;
        this.embeddingService = embeddingService;
    }

    // Publish a PDF only when all of its vectors have been stored.
    @org.springframework.transaction.annotation.Transactional
    public IndexingResult indexPdf(
            UUID userId,
            UUID courseId,
            String filename,
            byte[] pdfBytes
    ) {

        UUID documentId = processingService.processPdf(
                userId,
                courseId,
                filename,
                pdfBytes
        );

        int embeddedChunks = embeddingService.generateEmbeddings(
                userId,
                documentId
        );

        return new IndexingResult(
                documentId,
                embeddedChunks
        );
    }


    public IndexingResult indexText(
            UUID userId,
            UUID courseId,
            String title,
            String content
    ) {
        UUID documentId = processingService.processText(
                userId,
                courseId,
                title,
                content
        );

        int embeddedChunks = embeddingService.generateEmbeddings(
                userId,
                documentId
        );

        return new IndexingResult(
                documentId,
                embeddedChunks
        );
    }

    public record IndexingResult(
            UUID documentId,
            int embeddedChunks
    ) {
    }
}