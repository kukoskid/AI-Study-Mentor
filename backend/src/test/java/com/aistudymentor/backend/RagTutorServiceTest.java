
package com.aistudymentor.backend;

import com.aistudymentor.backend.dto.DocumentSearchResult;
import com.aistudymentor.backend.dto.RagTutorResponse;
import com.aistudymentor.backend.service.DocumentSearchService;
import com.aistudymentor.backend.service.OpenAiRagService;
import com.aistudymentor.backend.service.RagTutorService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RagTutorServiceTest {

    @Mock
    private DocumentSearchService searchService;

    @Mock
    private OpenAiRagService openAiRagService;

    private RagTutorService ragTutorService;

    @BeforeEach
    void setUp() {
        ragTutorService = new RagTutorService(
                searchService,
                openAiRagService
        );
    }

    @Test
    void generatesAnswerWithSources() {

        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();

        String question = "What is normalization?";

        DocumentSearchResult chunk =
                new DocumentSearchResult(
                        UUID.randomUUID(),
                        documentId,
                        "Database Systems.pdf",
                        12,
                        "Normalization reduces data redundancy.",
                        0.92
                );

        when(searchService.search(
                userId,
                courseId,
                question
        )).thenReturn(List.of(chunk));

        when(openAiRagService.generateAnswer(
                question,
                List.of(chunk),
                java.util.List.of()
        )).thenReturn(
                "Normalization reduces data redundancy."
        );

        RagTutorResponse response = ragTutorService.ask(
                userId,
                courseId,
                question
        );

        assertEquals(
                "Normalization reduces data redundancy.",
                response.answer()
        );

        assertEquals(1, response.sources().size());

        assertEquals(
                "Database Systems.pdf",
                response.sources().get(0).documentTitle()
        );

        assertEquals(
                12,
                response.sources().get(0).pageNumber()
        );
    }

    @Test
    void returnsMessageWhenNoChunksExist() {

        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();

        when(searchService.search(
                userId,
                courseId,
                "What is AI?"
        )).thenReturn(List.of());

        RagTutorResponse response = ragTutorService.ask(
                userId,
                courseId,
                "What is AI?"
        );

        assertTrue(response.sources().isEmpty());

        assertTrue(
                response.answer().contains(
                        "I couldn't find enough relevant information"
                )
        );

        verifyNoInteractions(openAiRagService);
    }

    @Test
    void rejectsBlankQuestion() {

        assertThrows(
                ResponseStatusException.class,
                () -> ragTutorService.ask(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "   "
                )
        );

        verifyNoInteractions(searchService);
        verifyNoInteractions(openAiRagService);
    }

    @Test
    void removesDuplicateSourcesFromSamePage() {

        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();

        DocumentSearchResult first =
                new DocumentSearchResult(
                        UUID.randomUUID(),
                        documentId,
                        "Lecture.pdf",
                        5,
                        "First paragraph",
                        0.95
                );

        DocumentSearchResult second =
                new DocumentSearchResult(
                        UUID.randomUUID(),
                        documentId,
                        "Lecture.pdf",
                        5,
                        "Second paragraph",
                        0.90
                );

        List<DocumentSearchResult> chunks =
                List.of(first, second);

        when(searchService.search(
                userId,
                courseId,
                "Explain topic"
        )).thenReturn(chunks);

        when(openAiRagService.generateAnswer(
                "Explain topic",
                chunks,
                java.util.List.of()
        )).thenReturn("Explanation");

        RagTutorResponse response = ragTutorService.ask(
                userId,
                courseId,
                "Explain topic"
        );

        assertEquals(1, response.sources().size());
        assertEquals(5, response.sources().get(0).pageNumber());
    }

    @Test
    void propagatesSearchAuthorizationFailure() {

        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();

        when(searchService.search(
                userId,
                courseId,
                "Question"
        )).thenThrow(
                new ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND,
                        "Course not found"
                )
        );

        assertThrows(
                ResponseStatusException.class,
                () -> ragTutorService.ask(
                        userId,
                        courseId,
                        "Question"
                )
        );

        verifyNoInteractions(openAiRagService);
    }
}
