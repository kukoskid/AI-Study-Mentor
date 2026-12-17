
package com.aistudymentor.backend;

import com.aistudymentor.backend.service.DocumentProcessingService;
import com.aistudymentor.backend.controller.DocumentController;
import com.aistudymentor.backend.dto.DocumentUploadResponse;
import com.aistudymentor.backend.service.DocumentIndexingService;
import com.aistudymentor.backend.repository.DocumentRepository;
import com.aistudymentor.backend.repository.DocumentChunkRepository;
import com.aistudymentor.backend.repository.CourseRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentControllerTest {

    @Mock
    private DocumentIndexingService indexingService;

    @Mock
    private DocumentRepository documentRepository;

    @Mock
    private DocumentChunkRepository documentChunkRepository;

    @Mock
    private CourseRepository courseRepository;

    private DocumentController controller;

    private UUID userId;
    private UUID courseId;
    private Authentication authentication;

    @BeforeEach
    void setUp() {
        controller = new DocumentController(
                org.mockito.Mockito.mock(DocumentProcessingService.class),
                indexingService,
                documentRepository,
                documentChunkRepository,
                courseRepository
        );

        userId = UUID.randomUUID();
        courseId = UUID.randomUUID();

        authentication =
                new UsernamePasswordAuthenticationToken(
                        userId.toString(),
                        null,
                        java.util.List.of(
                                new org.springframework.security.core.authority
                                        .SimpleGrantedAuthority("ROLE_USER")
                        )
                );
    }

    @Test
    void validPdfReturnsCreated() throws IOException {

        UUID documentId = UUID.randomUUID();

        byte[] pdfBytes = "%PDF-1.7 test"
                .getBytes(java.nio.charset.StandardCharsets.US_ASCII);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "notes.pdf",
                "application/pdf",
                pdfBytes
        );

        when(indexingService.indexPdf(
                userId,
                courseId,
                "notes.pdf",
                pdfBytes
        )).thenReturn(
                new DocumentIndexingService.IndexingResult(
                        documentId,
                        3
                )
        );

        ResponseEntity<DocumentUploadResponse> response =
                controller.upload(
                        courseId,
                        file,
                        authentication
                );

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(documentId, response.getBody().documentId());
        assertEquals(3, response.getBody().embeddedChunks());
        assertEquals("INDEXED", response.getBody().status());
    }

    @Test
    void emptyPdfIsRejected() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "empty.pdf",
                "application/pdf",
                new byte[0]
        );

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> controller.upload(
                                courseId,
                                file,
                                authentication
                        )
                );

        assertEquals(400, exception.getStatusCode().value());

        verifyNoInteractions(indexingService);
    }

    @Test
    void nonPdfExtensionIsRejected() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "notes.txt",
                "text/plain",
                "Hello".getBytes()
        );

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> controller.upload(
                                courseId,
                                file,
                                authentication
                        )
                );

        assertEquals(400, exception.getStatusCode().value());

        verifyNoInteractions(indexingService);
    }

    @Test
    void invalidPdfSignatureIsRejected() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "notes.pdf",
                "application/pdf",
                "Not a PDF".getBytes()
        );

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> controller.upload(
                                courseId,
                                file,
                                authentication
                        )
                );

        assertEquals(400, exception.getStatusCode().value());

        verifyNoInteractions(indexingService);
    }

    @Test
    void unauthenticatedUploadIsRejected() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "notes.pdf",
                "application/pdf",
                "%PDF-1.7".getBytes()
        );

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> controller.upload(
                                courseId,
                                file,
                                null
                        )
                );

        assertEquals(401, exception.getStatusCode().value());

        verifyNoInteractions(indexingService);
    }
}
