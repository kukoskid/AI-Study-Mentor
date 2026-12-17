
package com.aistudymentor.backend;

import com.aistudymentor.backend.service.DocumentIndexingService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.AdditionalMatchers.aryEq;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class DocumentUploadIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DocumentIndexingService indexingService;

    private MockMultipartFile validPdf() {
        return new MockMultipartFile(
                "file",
                "notes.pdf",
                "application/pdf",
                "%PDF-1.7 sample content".getBytes(
                        StandardCharsets.US_ASCII
                )
        );
    }

    @Test
    void authenticatedStudentCanUploadPdf() throws Exception {

        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();

        byte[] pdfBytes = validPdf().getBytes();

        when(indexingService.indexPdf(
                eq(userId),
                eq(courseId),
                eq("notes.pdf"),
                aryEq(pdfBytes)
        )).thenReturn(
                new DocumentIndexingService.IndexingResult(
                        documentId,
                        4
                )
        );

        mockMvc.perform(
                        multipart(
                                "/api/courses/{courseId}/documents/upload",
                                courseId
                        )
                                .file(validPdf())
                                .with(user(userId.toString()))
                                .with(csrf())
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.documentId")
                        .value(documentId.toString()))
                .andExpect(jsonPath("$.embeddedChunks")
                        .value(4))
                .andExpect(jsonPath("$.status")
                        .value("INDEXED"));

        verify(indexingService).indexPdf(
                eq(userId),
                eq(courseId),
                eq("notes.pdf"),
                aryEq(pdfBytes)
        );
    }

    @Test
    void unauthenticatedStudentCannotUploadPdf() throws Exception {

        UUID courseId = UUID.randomUUID();

        mockMvc.perform(
                        multipart(
                                "/api/courses/{courseId}/documents/upload",
                                courseId
                        )
                                .file(validPdf())
                                .with(csrf())
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(indexingService);
    }

    @Test
    void uploadWithoutCsrfIsRejected() throws Exception {

        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();

        mockMvc.perform(
                        multipart(
                                "/api/courses/{courseId}/documents/upload",
                                courseId
                        )
                                .file(validPdf())
                                .with(user(userId.toString()))
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(indexingService);
    }

    @Test
    void invalidPdfIsRejected() throws Exception {

        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();

        MockMultipartFile invalidPdf = new MockMultipartFile(
                "file",
                "notes.pdf",
                "application/pdf",
                "This is not a PDF".getBytes(
                        StandardCharsets.UTF_8
                )
        );

        mockMvc.perform(
                        multipart(
                                "/api/courses/{courseId}/documents/upload",
                                courseId
                        )
                                .file(invalidPdf)
                                .with(user(userId.toString()))
                                .with(csrf())
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(indexingService);
    }

    @Test
    void emptyPdfIsRejected() throws Exception {

        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();

        MockMultipartFile emptyPdf = new MockMultipartFile(
                "file",
                "empty.pdf",
                "application/pdf",
                new byte[0]
        );

        mockMvc.perform(
                        multipart(
                                "/api/courses/{courseId}/documents/upload",
                                courseId
                        )
                                .file(emptyPdf)
                                .with(user(userId.toString()))
                                .with(csrf())
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(indexingService);
    }
}
