package com.aistudymentor.backend;

import com.aistudymentor.backend.dto.DocumentSearchResult;
import com.aistudymentor.backend.entity.Course;
import com.aistudymentor.backend.entity.User;
import com.aistudymentor.backend.repository.CourseRepository;
import com.aistudymentor.backend.repository.DocumentEmbeddingRepository;
import com.aistudymentor.backend.service.DocumentSearchService;
import com.aistudymentor.backend.service.OpenAiEmbeddingService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentSearchServiceTest {

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private DocumentEmbeddingRepository embeddingRepository;

    @Mock
    private OpenAiEmbeddingService embeddingService;

    private DocumentSearchService searchService;

    @BeforeEach
    void setUp() {
        searchService = new DocumentSearchService(
                courseRepository,
                embeddingRepository,
                embeddingService
        );
    }

    @Test
    void ownerCanSearchOwnCourse() {

        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();

        User user = mock(User.class);
        Course course = mock(Course.class);

        when(user.getId()).thenReturn(userId);
        when(course.getUser()).thenReturn(user);

        float[] vector = new float[1536];
        vector[0] = 1.0f;

        DocumentSearchResult result =
                new DocumentSearchResult(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "Java Notes",
                        2,
                        "Polymorphism allows different implementations",
                        0.92
                );

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(embeddingService.embed("What is polymorphism?"))
                .thenReturn(vector);

        when(embeddingRepository.searchSimilarChunks(
                eq(userId),
                eq(courseId),
                same(vector),
                eq(5)
        )).thenReturn(List.of(result));

        List<DocumentSearchResult> results =
                searchService.search(
                        userId,
                        courseId,
                        "What is polymorphism?"
                );

        assertEquals(1, results.size());
        assertEquals("Java Notes", results.get(0).documentTitle());
        assertEquals(2, results.get(0).pageNumber());
        assertEquals(0.92, results.get(0).similarity());

        verify(embeddingService)
                .embed("What is polymorphism?");
    }

    @Test
    void anotherUserCannotSearchCourse() {

        UUID ownerId = UUID.randomUUID();
        UUID otherUserId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();

        User owner = mock(User.class);
        Course course = mock(Course.class);

        when(owner.getId()).thenReturn(ownerId);
        when(course.getUser()).thenReturn(owner);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> searchService.search(
                                otherUserId,
                                courseId,
                                "Explain Java"
                        )
                );

        assertEquals(404, exception.getStatusCode().value());

        verifyNoInteractions(
                embeddingService,
                embeddingRepository
        );
    }

    @Test
    void blankQuestionIsRejected() {

        assertThrows(
                ResponseStatusException.class,
                () -> searchService.search(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "   "
                )
        );

        verifyNoInteractions(
                embeddingService,
                embeddingRepository
        );
    }

    @Test
    void missingCourseReturns404() {

        UUID courseId = UUID.randomUUID();

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> searchService.search(
                                UUID.randomUUID(),
                                courseId,
                                "What is Spring Boot?"
                        )
                );

        assertEquals(404, exception.getStatusCode().value());

        verifyNoInteractions(
                embeddingService,
                embeddingRepository
        );
    }
}