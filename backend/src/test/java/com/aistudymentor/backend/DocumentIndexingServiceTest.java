package com.aistudymentor.backend;

import com.aistudymentor.backend.service.DocumentEmbeddingService;
import com.aistudymentor.backend.service.DocumentIndexingService;
import com.aistudymentor.backend.service.DocumentProcessingService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentIndexingServiceTest {

    @Mock
    private DocumentProcessingService processingService;

    @Mock
    private DocumentEmbeddingService embeddingService;

    private DocumentIndexingService indexingService;

    @BeforeEach
    void setUp() {
        indexingService = new DocumentIndexingService(
                processingService,
                embeddingService
        );
    }

    @Test
    void indexesPdfAndGeneratesEmbeddings() {

        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();

        byte[] pdfBytes = new byte[]{1, 2, 3};

        when(processingService.processPdf(
                userId,
                courseId,
                "notes.pdf",
                pdfBytes
        )).thenReturn(documentId);

        when(embeddingService.generateEmbeddings(
                userId,
                documentId
        )).thenReturn(5);

        DocumentIndexingService.IndexingResult result =
                indexingService.indexPdf(
                        userId,
                        courseId,
                        "notes.pdf",
                        pdfBytes
                );

        assertEquals(documentId, result.documentId());
        assertEquals(5, result.embeddedChunks());

        InOrder order = inOrder(
                processingService,
                embeddingService
        );

        order.verify(processingService).processPdf(
                userId,
                courseId,
                "notes.pdf",
                pdfBytes
        );

        order.verify(embeddingService).generateEmbeddings(
                userId,
                documentId
        );
    }

    @Test
    void doesNotGenerateEmbeddingsWhenPdfProcessingFails() {

        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();

        byte[] invalidPdf = new byte[]{1, 2, 3};

        when(processingService.processPdf(
                userId,
                courseId,
                "invalid.pdf",
                invalidPdf
        )).thenThrow(
                new IllegalArgumentException("Invalid PDF")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> indexingService.indexPdf(
                        userId,
                        courseId,
                        "invalid.pdf",
                        invalidPdf
                )
        );

        verifyNoInteractions(embeddingService);
    }

    @Test
    void propagatesEmbeddingFailure() {

        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();

        byte[] pdfBytes = new byte[]{1, 2, 3};

        when(processingService.processPdf(
                userId,
                courseId,
                "notes.pdf",
                pdfBytes
        )).thenReturn(documentId);

        when(embeddingService.generateEmbeddings(
                userId,
                documentId
        )).thenThrow(
                new IllegalStateException(
                        "Embedding API unavailable"
                )
        );

        assertThrows(
                IllegalStateException.class,
                () -> indexingService.indexPdf(
                        userId,
                        courseId,
                        "notes.pdf",
                        pdfBytes
                )
        );
    }
}