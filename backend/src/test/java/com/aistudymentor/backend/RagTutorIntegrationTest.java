
package com.aistudymentor.backend;

import com.aistudymentor.backend.dto.RagTutorResponse;
import com.aistudymentor.backend.service.RagTutorService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class RagTutorIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RagTutorService ragTutorService;

    @Test
    void authenticatedStudentCanAskQuestion() throws Exception {

        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();

        String question = "What is normalization?";

        RagTutorResponse expected = new RagTutorResponse(
                "Normalization reduces data redundancy.",
                List.of(
                        new RagTutorResponse.Source(
                                documentId,
                                "Database Systems.pdf",
                                12,
                                0.92
                        )
                )
        );

        when(ragTutorService.ask(
                eq(userId),
                eq(courseId),
                eq(question)
        )).thenReturn(expected);

        mockMvc.perform(
                        post("/api/courses/{courseId}/tutor/ask", courseId)
                                .with(user(userId.toString()))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                  "question": "What is normalization?"
                                }
                                """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer")
                        .value("Normalization reduces data redundancy."))
                .andExpect(jsonPath("$.sources.length()").value(1))
                .andExpect(jsonPath("$.sources[0].documentId")
                        .value(documentId.toString()))
                .andExpect(jsonPath("$.sources[0].documentTitle")
                        .value("Database Systems.pdf"))
                .andExpect(jsonPath("$.sources[0].pageNumber")
                        .value(12));

        verify(ragTutorService).ask(
                userId,
                courseId,
                question
        );
    }

    @Test
    void unauthenticatedStudentCannotAskQuestion() throws Exception {

        UUID courseId = UUID.randomUUID();

        mockMvc.perform(
                        post("/api/courses/{courseId}/tutor/ask", courseId)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                  "question": "What is AI?"
                                }
                                """)
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(ragTutorService);
    }

    @Test
    void requestWithoutCsrfIsRejected() throws Exception {

        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();

        mockMvc.perform(
                        post("/api/courses/{courseId}/tutor/ask", courseId)
                                .with(user(userId.toString()))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                  "question": "What is AI?"
                                }
                                """)
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(ragTutorService);
    }

    @Test
    void blankQuestionIsRejected() throws Exception {

        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();

        mockMvc.perform(
                        post("/api/courses/{courseId}/tutor/ask", courseId)
                                .with(user(userId.toString()))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                  "question": "   "
                                }
                                """)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(ragTutorService);
    }

    @Test
    void missingQuestionIsRejected() throws Exception {

        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();

        mockMvc.perform(
                        post("/api/courses/{courseId}/tutor/ask", courseId)
                                .with(user(userId.toString()))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(ragTutorService);
    }

    @Test
    void trimsQuestionBeforeCallingService() throws Exception {

        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();

        when(ragTutorService.ask(
                userId,
                courseId,
                "Explain indexing"
        )).thenReturn(
                new RagTutorResponse(
                        "Indexing improves data retrieval.",
                        List.of()
                )
        );

        mockMvc.perform(
                        post("/api/courses/{courseId}/tutor/ask", courseId)
                                .with(user(userId.toString()))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                  "question": "  Explain indexing  "
                                }
                                """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer")
                        .value("Indexing improves data retrieval."));

        verify(ragTutorService).ask(
                userId,
                courseId,
                "Explain indexing"
        );
    }
}
