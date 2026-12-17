package com.aistudymentor.backend;

import com.aistudymentor.backend.entity.*;
import com.aistudymentor.backend.repository.*;
import com.aistudymentor.backend.service.TopicMasteryService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TopicMasteryServiceTest {

    @Mock QuizAttemptRepository attemptRepository;
    @Mock QuizAnswerRepository answerRepository;
    @Mock TopicMasteryRepository masteryRepository;
    @Mock UserRepository userRepository;
    @Mock CourseRepository courseRepository;

    @Test
    void threeCorrectAnswersOutOfFiveProduceSixtyPercentMastery() {

        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID attemptId = UUID.randomUUID();

        User user = new User();
        Course course = new Course();

        QuizAttempt attempt = new QuizAttempt();
        org.springframework.test.util.ReflectionTestUtils.setField(
                attempt, "id", attemptId
        );

        List<QuizAnswer> answers = new ArrayList<>();

        for (int i = 0; i < 5; i++) {
            Question question = new Question();
            question.setTopicName("Наследување");

            QuizAnswer answer = new QuizAnswer();
            answer.setQuestion(question);
            answer.setCorrect(i < 3);

            answers.add(answer);
        }

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(courseRepository.findLockedById(courseId))
                .thenReturn(Optional.of(course));

        when(attemptRepository.findCourseHistory(
                userId, courseId, QuizAttemptStatus.COMPLETED
        )).thenReturn(List.of(attempt));

        when(answerRepository.findByAttemptId(attemptId))
                .thenReturn(answers);

        when(masteryRepository.findByUserIdAndCourseIdAndTopicName(
                userId, courseId, "Наследување"
        )).thenReturn(Optional.empty());

        TopicMasteryService service = new TopicMasteryService(
                attemptRepository,
                answerRepository,
                masteryRepository,
                userRepository,
                courseRepository
        );

        service.recalculate(userId, courseId);

        ArgumentCaptor<TopicMastery> captor =
                ArgumentCaptor.forClass(TopicMastery.class);

        verify(masteryRepository).save(captor.capture());

        TopicMastery saved = captor.getValue();

        assertEquals("Наследување", saved.getTopicName());
        assertEquals(0, new BigDecimal("60.00")
                .compareTo(saved.getMasteryScore()));
        assertEquals(5, saved.getAssessmentCount());
        assertNotNull(saved.getLastAssessedAt());
    }

    @Test
    void recalculationDoesNotDuplicateAssessmentCount() {

        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID attemptId = UUID.randomUUID();

        User user = new User();
        Course course = new Course();

        QuizAttempt attempt = new QuizAttempt();
        org.springframework.test.util.ReflectionTestUtils.setField(
                attempt, "id", attemptId
        );

        List<QuizAnswer> answers = new ArrayList<>();

        for (int i = 0; i < 5; i++) {
            Question question = new Question();
            question.setTopicName("Полиморфизам");

            QuizAnswer answer = new QuizAnswer();
            answer.setQuestion(question);
            answer.setCorrect(i < 3);
            answers.add(answer);
        }

        TopicMastery existingMastery = new TopicMastery();
        existingMastery.setUser(user);
        existingMastery.setCourse(course);
        existingMastery.setTopicName("Полиморфизам");

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(courseRepository.findLockedById(courseId))
                .thenReturn(Optional.of(course));

        when(attemptRepository.findCourseHistory(
                userId, courseId, QuizAttemptStatus.COMPLETED
        )).thenReturn(List.of(attempt));

        when(answerRepository.findByAttemptId(attemptId))
                .thenReturn(answers);

        when(masteryRepository.findByUserIdAndCourseIdAndTopicName(
                userId, courseId, "Полиморфизам"
        )).thenReturn(Optional.of(existingMastery));

        TopicMasteryService service = new TopicMasteryService(
                attemptRepository,
                answerRepository,
                masteryRepository,
                userRepository,
                courseRepository
        );

        service.recalculate(userId, courseId);
        service.recalculate(userId, courseId);

        assertEquals(5, existingMastery.getAssessmentCount());
        assertEquals(
                0,
                new BigDecimal("60.00")
                        .compareTo(existingMastery.getMasteryScore())
        );

        verify(masteryRepository, times(2)).save(existingMastery);
    }


    @Test
    void questionsWithoutTopicAreSkipped() {

        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID attemptId = UUID.randomUUID();

        User user = new User();
        Course course = new Course();

        QuizAttempt attempt = new QuizAttempt();
        org.springframework.test.util.ReflectionTestUtils.setField(
                attempt, "id", attemptId
        );

        Question questionWithoutTopic = new Question();

        QuizAnswer answer = new QuizAnswer();
        answer.setQuestion(questionWithoutTopic);
        answer.setCorrect(true);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(courseRepository.findLockedById(courseId))
                .thenReturn(Optional.of(course));

        when(attemptRepository.findCourseHistory(
                userId, courseId, QuizAttemptStatus.COMPLETED
        )).thenReturn(List.of(attempt));

        when(answerRepository.findByAttemptId(attemptId))
                .thenReturn(List.of(answer));

        TopicMasteryService service = new TopicMasteryService(
                attemptRepository,
                answerRepository,
                masteryRepository,
                userRepository,
                courseRepository
        );

        service.recalculate(userId, courseId);

        verifyNoInteractions(masteryRepository);
    }


    @Test
    void masteryCalculationUsesOnlyRequestedCourseHistory() {

        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID otherCourseId = UUID.randomUUID();
        UUID attemptId = UUID.randomUUID();

        User user = new User();
        Course course = new Course();

        QuizAttempt attempt = new QuizAttempt();
        org.springframework.test.util.ReflectionTestUtils.setField(
                attempt, "id", attemptId
        );

        Question question = new Question();
        question.setTopicName("Алгоритми");

        QuizAnswer answer = new QuizAnswer();
        answer.setQuestion(question);
        answer.setCorrect(true);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(courseRepository.findLockedById(courseId))
                .thenReturn(Optional.of(course));

        when(attemptRepository.findCourseHistory(
                userId, courseId, QuizAttemptStatus.COMPLETED
        )).thenReturn(List.of(attempt));

        when(answerRepository.findByAttemptId(attemptId))
                .thenReturn(List.of(answer));

        when(masteryRepository.findByUserIdAndCourseIdAndTopicName(
                userId, courseId, "Алгоритми"
        )).thenReturn(Optional.empty());

        TopicMasteryService service = new TopicMasteryService(
                attemptRepository,
                answerRepository,
                masteryRepository,
                userRepository,
                courseRepository
        );

        service.recalculate(userId, courseId);

        ArgumentCaptor<TopicMastery> captor =
                ArgumentCaptor.forClass(TopicMastery.class);

        verify(masteryRepository).save(captor.capture());

        TopicMastery saved = captor.getValue();

        assertEquals(100, saved.getMasteryScore().intValue());
        assertEquals(1, saved.getAssessmentCount());

        verify(attemptRepository).findCourseHistory(
                userId, courseId, QuizAttemptStatus.COMPLETED
        );

        verify(attemptRepository, never()).findCourseHistory(
                userId, otherCourseId, QuizAttemptStatus.COMPLETED
        );

        verify(masteryRepository, never())
                .findByUserIdAndCourseIdAndTopicName(
                        userId, otherCourseId, "Алгоритми"
                );
    }

}
