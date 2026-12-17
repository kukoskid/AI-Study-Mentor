package com.aistudymentor.backend;

import com.aistudymentor.backend.dto.quiz.QuizResultResponse;
import com.aistudymentor.backend.dto.quiz.QuizSubmitAnswerRequest;
import com.aistudymentor.backend.dto.quiz.QuizSubmitRequest;
import com.aistudymentor.backend.entity.*;
import com.aistudymentor.backend.repository.*;
import com.aistudymentor.backend.service.QuizSubmissionService;
import com.aistudymentor.backend.service.TopicMasteryService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QuizSubmissionServiceTest {

    @Mock QuizRepository quizRepository;
    @Mock QuestionRepository questionRepository;
    @Mock QuizAttemptRepository attemptRepository;
    @Mock QuizAnswerRepository answerRepository;
    @Mock UserRepository userRepository;
    @Mock TopicMasteryService topicMasteryService;

    QuizSubmissionService service;

    UUID userId;
    UUID quizId;
    Quiz quiz;
    User user;
    List<Question> questions;

    @BeforeEach
    void setUp() {
        service = new QuizSubmissionService(
                quizRepository,
                questionRepository,
                attemptRepository,
                answerRepository,
                userRepository,
                topicMasteryService
        );

        userId = UUID.randomUUID();
        quizId = UUID.randomUUID();

        user = new User();
        ReflectionTestUtils.setField(user, "id", userId);

        Course course = new Course();
        course.setUser(user);

        StudyMaterial material = new StudyMaterial();
        material.setCourse(course);

        quiz = new Quiz();
        ReflectionTestUtils.setField(quiz, "id", quizId);
        quiz.setMaterial(material);

        questions = new ArrayList<>();

        for (int i = 0; i < 5; i++) {
            Question question = new Question();
            ReflectionTestUtils.setField(question, "id", UUID.randomUUID());
            question.setQuiz(quiz);
            question.setQuestionIndex(i);
            question.setQuestionText("Прашање " + (i + 1));
            question.setOptions(List.of("A", "B", "C", "D"));
            question.setCorrectAnswerIndex(1);
            question.setExplanation("Објаснување");
            questions.add(question);
        }

        when(quizRepository.findById(quizId))
                .thenReturn(Optional.of(quiz));
    }

    void prepareValidSubmission() {
        when(questionRepository.findByQuizIdOrderByQuestionIndexAsc(quizId))
                .thenReturn(questions);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(attemptRepository.save(any(QuizAttempt.class)))
                .thenAnswer(invocation -> {
                    QuizAttempt attempt = invocation.getArgument(0);
                    ReflectionTestUtils.setField(attempt, "id", UUID.randomUUID());
                    return attempt;
                });
    }

    QuizSubmitRequest requestWithCorrectCount(int correctCount) {
        List<QuizSubmitAnswerRequest> answers = new ArrayList<>();

        for (int i = 0; i < questions.size(); i++) {
            answers.add(new QuizSubmitAnswerRequest(
                    questions.get(i).getId(),
                    i < correctCount ? 1 : 0
            ));
        }

        return new QuizSubmitRequest(answers);
    }

    @Test
    void allCorrectReturns100Percent() {
        prepareValidSubmission();

        QuizResultResponse result =
                service.submit(userId, quizId, requestWithCorrectCount(5));

        assertEquals(5, result.score());
        assertEquals(5, result.totalQuestions());
        assertEquals(100.0, result.percentage());
        assertEquals(5, result.questions().size());
        assertTrue(result.questions().stream().allMatch(
                QuizResultResponse.QuestionResult::correct
        ));

        verify(attemptRepository).save(any(QuizAttempt.class));
        verify(answerRepository, times(5)).save(any(QuizAnswer.class));
    }

    @Test
    void threeCorrectReturns60Percent() {
        prepareValidSubmission();

        QuizResultResponse result =
                service.submit(userId, quizId, requestWithCorrectCount(3));

        assertEquals(3, result.score());
        assertEquals(5, result.totalQuestions());
        assertEquals(60.0, result.percentage());

        long correctAnswers = result.questions().stream()
                .filter(QuizResultResponse.QuestionResult::correct)
                .count();

        assertEquals(3, correctAnswers);
    }

    @Test
    void anotherUsersQuizIsRejected() {
        UUID anotherUserId = UUID.randomUUID();

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.submit(
                        anotherUserId,
                        quizId,
                        requestWithCorrectCount(5)
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verifyNoInteractions(attemptRepository, answerRepository);
    }

    @Test
    void duplicateAnswersAreRejected() {
        when(questionRepository.findByQuizIdOrderByQuestionIndexAsc(quizId))
                .thenReturn(questions);

        List<QuizSubmitAnswerRequest> answers = new ArrayList<>();

        for (int i = 0; i < 5; i++) {
            answers.add(new QuizSubmitAnswerRequest(
                    questions.get(0).getId(),
                    1
            ));
        }

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.submit(
                        userId,
                        quizId,
                        new QuizSubmitRequest(answers)
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(attemptRepository, answerRepository);
    }

    @Test
    void incompleteSubmissionIsRejected() {
        when(questionRepository.findByQuizIdOrderByQuestionIndexAsc(quizId))
                .thenReturn(questions);

        QuizSubmitRequest request = new QuizSubmitRequest(List.of(
                new QuizSubmitAnswerRequest(questions.get(0).getId(), 1)
        ));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.submit(userId, quizId, request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(attemptRepository, answerRepository);
    }
}
