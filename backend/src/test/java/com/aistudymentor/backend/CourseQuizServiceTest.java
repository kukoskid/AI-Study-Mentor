package com.aistudymentor.backend;

import com.aistudymentor.backend.entity.Document;
import com.aistudymentor.backend.entity.DocumentChunk;
import com.aistudymentor.backend.entity.Quiz;
import com.aistudymentor.backend.entity.Question;
import com.aistudymentor.backend.dto.quiz.QuizQuestionResponse;
import org.mockito.ArgumentCaptor;
import java.util.ArrayList;
import com.aistudymentor.backend.entity.Course;
import com.aistudymentor.backend.entity.User;
import com.aistudymentor.backend.repository.CourseRepository;
import com.aistudymentor.backend.repository.DocumentRepository;
import com.aistudymentor.backend.repository.DocumentChunkRepository;
import com.aistudymentor.backend.repository.StudyMaterialRepository;
import com.aistudymentor.backend.repository.QuizRepository;
import com.aistudymentor.backend.repository.QuestionRepository;
import com.aistudymentor.backend.service.OpenAiQuizService;
import com.aistudymentor.backend.service.QuizService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CourseQuizServiceTest {

    private CourseRepository courseRepository;
    private DocumentRepository documentRepository;
    private OpenAiQuizService openAiQuizService;
    private QuizService quizService;

    private UUID userId;
    private UUID courseId;

    @BeforeEach
    void setUp() {
        courseRepository = mock(CourseRepository.class);
        documentRepository = mock(DocumentRepository.class);
        openAiQuizService = mock(OpenAiQuizService.class);

        PlatformTransactionManager transactionManager =
                mock(PlatformTransactionManager.class);

        when(transactionManager.getTransaction(any()))
                .thenReturn(new SimpleTransactionStatus());

        quizService = new QuizService(
                courseRepository,
                mock(StudyMaterialRepository.class),
                documentRepository,
                mock(DocumentChunkRepository.class),
                openAiQuizService,
                mock(QuizRepository.class),
                mock(QuestionRepository.class),
                transactionManager
        );

        userId = UUID.randomUUID();
        courseId = UUID.randomUUID();
    }

    @Test
    void rejectsCourseOwnedByAnotherUser() {
        User owner = mock(User.class);
        when(owner.getId()).thenReturn(UUID.randomUUID());

        Course course = mock(Course.class);
        when(course.getUser()).thenReturn(owner);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> quizService.generateCourseQuiz(userId, courseId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verifyNoInteractions(openAiQuizService);
    }

    @Test
    void rejectsCourseWithoutIndexedPdfContent() {
        User owner = mock(User.class);
        when(owner.getId()).thenReturn(userId);

        Course course = mock(Course.class);
        when(course.getUser()).thenReturn(owner);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(documentRepository.findByCourseIdOrderByCreatedAtDesc(courseId))
                .thenReturn(List.of());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> quizService.generateCourseQuiz(userId, courseId)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(openAiQuizService);
    }

    @Test
    void generatesFinalQuizFromMultiplePdfDocuments() {
        User owner = mock(User.class);
        when(owner.getId()).thenReturn(userId);

        Course course = mock(Course.class);
        when(course.getUser()).thenReturn(owner);
        when(course.getTitle()).thenReturn("Java");

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        Document first = mock(Document.class);
        Document second = mock(Document.class);

        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();

        when(first.getId()).thenReturn(firstId);
        when(second.getId()).thenReturn(secondId);
        when(first.getTitle()).thenReturn("Java Basics");
        when(second.getTitle()).thenReturn("Spring Boot");

        when(documentRepository.findByCourseIdOrderByCreatedAtDesc(courseId))
                .thenReturn(List.of(first, second));

        DocumentChunk firstChunk = mock(DocumentChunk.class);
        DocumentChunk secondChunk = mock(DocumentChunk.class);

        when(firstChunk.getContent()).thenReturn("Java classes and objects.");
        when(secondChunk.getContent()).thenReturn("Spring dependency injection.");

        DocumentChunkRepository chunkRepository =
                mock(DocumentChunkRepository.class);

        when(chunkRepository.findByDocumentIdOrderByChunkIndexAsc(firstId))
                .thenReturn(List.of(firstChunk));
        when(chunkRepository.findByDocumentIdOrderByChunkIndexAsc(secondId))
                .thenReturn(List.of(secondChunk));

        QuizRepository quizRepository = mock(QuizRepository.class);
        QuestionRepository questionRepository = mock(QuestionRepository.class);

        PlatformTransactionManager transactionManager =
                mock(PlatformTransactionManager.class);

        when(transactionManager.getTransaction(any()))
                .thenReturn(new SimpleTransactionStatus());

        QuizService service = new QuizService(
                courseRepository,
                mock(StudyMaterialRepository.class),
                documentRepository,
                chunkRepository,
                openAiQuizService,
                quizRepository,
                questionRepository,
                transactionManager
        );

        when(openAiQuizService.generateQuiz(any(), any()))
                .thenReturn(List.of(
                        new QuizQuestionResponse(
                                "What is dependency injection?",
                                List.of("A", "B", "C", "D"),
                                1,
                                "Explanation"
                        )
                ));

        when(questionRepository.findByQuizIdOrderByQuestionIndexAsc(any()))
                .thenReturn(List.of());

        service.generateCourseQuiz(userId, courseId);

        ArgumentCaptor<String> contentCaptor =
                ArgumentCaptor.forClass(String.class);

        verify(openAiQuizService).generateQuiz(
                eq("Финален квиз - Java"),
                contentCaptor.capture()
        );

        String content = contentCaptor.getValue();

        assertTrue(content.contains("Java classes and objects."));
        assertTrue(content.contains("Spring dependency injection."));

        ArgumentCaptor<Quiz> quizCaptor =
                ArgumentCaptor.forClass(Quiz.class);

        verify(quizRepository).save(quizCaptor.capture());

        assertSame(course, quizCaptor.getValue().getCourse());

        ArgumentCaptor<Question> questionCaptor =
                ArgumentCaptor.forClass(Question.class);

        verify(questionRepository).save(questionCaptor.capture());

        assertEquals(
                "What is dependency injection?",
                questionCaptor.getValue().getQuestionText()
        );
    }

}
