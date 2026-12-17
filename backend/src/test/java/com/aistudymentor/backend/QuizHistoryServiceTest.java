package com.aistudymentor.backend;

import com.aistudymentor.backend.dto.quiz.QuizHistoryResponse;
import com.aistudymentor.backend.entity.*;
import com.aistudymentor.backend.repository.CourseRepository;
import com.aistudymentor.backend.repository.QuizAttemptRepository;
import com.aistudymentor.backend.service.QuizHistoryService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class QuizHistoryServiceTest {

    private CourseRepository courseRepository;
    private QuizAttemptRepository attemptRepository;
    private QuizHistoryService service;

    private UUID userId;
    private UUID courseId;

    @BeforeEach
    void setUp() {
        courseRepository = mock(CourseRepository.class);
        attemptRepository = mock(QuizAttemptRepository.class);

        service = new QuizHistoryService(
                courseRepository,
                attemptRepository
        );

        userId = UUID.randomUUID();
        courseId = UUID.randomUUID();
    }

    @Test
    void rejectsHistoryForAnotherUsersCourse() {
        User owner = mock(User.class);
        when(owner.getId()).thenReturn(UUID.randomUUID());

        Course course = mock(Course.class);
        when(course.getUser()).thenReturn(owner);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getCourseHistory(userId, courseId)
        );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        verifyNoInteractions(attemptRepository);
    }

    @Test
    void returnsCompletedQuizHistoryWithCorrectPercentage() {
        User owner = mock(User.class);
        when(owner.getId()).thenReturn(userId);

        Course course = mock(Course.class);
        when(course.getUser()).thenReturn(owner);

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        UUID quizId = UUID.randomUUID();
        UUID attemptId = UUID.randomUUID();
        OffsetDateTime submittedAt = OffsetDateTime.now();

        Quiz quiz = mock(Quiz.class);
        when(quiz.getId()).thenReturn(quizId);
        when(quiz.getTitle()).thenReturn("Финален квиз - Java");

        QuizAttempt attempt = mock(QuizAttempt.class);
        when(attempt.getId()).thenReturn(attemptId);
        when(attempt.getQuiz()).thenReturn(quiz);
        when(attempt.getScore()).thenReturn(4);
        when(attempt.getTotalQuestions()).thenReturn(5);
        when(attempt.getSubmittedAt()).thenReturn(submittedAt);

        when(attemptRepository.findCourseHistory(
                userId,
                courseId,
                QuizAttemptStatus.COMPLETED
        )).thenReturn(List.of(attempt));

        List<QuizHistoryResponse> history =
                service.getCourseHistory(userId, courseId);

        assertEquals(1, history.size());

        QuizHistoryResponse result = history.get(0);

        assertEquals(attemptId, result.attemptId());
        assertEquals(quizId, result.quizId());
        assertEquals("Финален квиз - Java", result.quizTitle());
        assertEquals(4, result.score());
        assertEquals(5, result.totalQuestions());
        assertEquals(80.0, result.percentage());
        assertEquals(submittedAt, result.submittedAt());
    }
}
