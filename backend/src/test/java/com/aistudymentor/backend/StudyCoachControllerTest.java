package com.aistudymentor.backend;

import com.aistudymentor.backend.controller.StudyCoachController;
import com.aistudymentor.backend.dto.coach.TopicMasteryResponse;
import com.aistudymentor.backend.dto.coach.StudyCoachResponse;
import com.aistudymentor.backend.dto.coach.StudyPlanResponse;
import com.aistudymentor.backend.repository.CourseRepository;
import com.aistudymentor.backend.service.StudyCoachService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudyCoachControllerTest {

    private StudyCoachService studyCoachService;
    private CourseRepository courseRepository;
    private StudyCoachController controller;

    @BeforeEach
    void setUp() {
        studyCoachService = mock(StudyCoachService.class);
        courseRepository = mock(CourseRepository.class);

        controller = new StudyCoachController(
                studyCoachService,
                courseRepository
        );
    }

    @Test
    void ownerCanReadTopicMastery() {
        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();

        List<TopicMasteryResponse> expected = List.of(
                new TopicMasteryResponse(
                        "Наследување",
                        new BigDecimal("40.00"),
                        5
                )
        );

        when(courseRepository.existsByIdAndUserId(
                courseId, userId
        )).thenReturn(true);

        when(studyCoachService.getTopicMastery(
                userId, courseId
        )).thenReturn(expected);

        List<TopicMasteryResponse> result =
                controller.getTopicMastery(userId, courseId);

        assertEquals(expected, result);

        verify(studyCoachService)
                .getTopicMastery(userId, courseId);
    }

    @Test
    void nonOwnerCannotReadTopicMastery() {
        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();

        when(courseRepository.existsByIdAndUserId(
                courseId, userId
        )).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.getTopicMastery(userId, courseId)
        );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        verifyNoInteractions(studyCoachService);
    }

    @Test
    void nonOwnerCannotRequestAiRecommendations() {
        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();

        when(courseRepository.existsByIdAndUserId(
                courseId, userId
        )).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.getRecommendations(userId, courseId)
        );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        verifyNoInteractions(studyCoachService);
    }

    @Test
    void ownerCanRequestAiRecommendations() {
        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();

        StudyCoachResponse expected = new StudyCoachResponse(
                "Потребно е дополнително вежбање.",
                List.of(
                        new StudyCoachResponse.Recommendation(
                                "Наследување",
                                "HIGH",
                                "Ниска совладаност на темата.",
                                "Повтори ја теоријата и реши нов квиз."
                        )
                )
        );

        when(courseRepository.existsByIdAndUserId(
                courseId, userId
        )).thenReturn(true);

        when(studyCoachService.getRecommendations(
                userId, courseId
        )).thenReturn(expected);

        StudyCoachResponse result =
                controller.getRecommendations(userId, courseId);

        assertEquals(expected, result);
        assertEquals(1, result.recommendations().size());
        assertEquals(
                "Наследување",
                result.recommendations().get(0).topicName()
        );
        assertEquals(
                "HIGH",
                result.recommendations().get(0).priority()
        );

        verify(courseRepository)
                .existsByIdAndUserId(courseId, userId);

        verify(studyCoachService)
                .getRecommendations(userId, courseId);
    }


    @Test
    void ownerCanRequestStudyPlan() {
        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();

        StudyPlanResponse expected = new StudyPlanResponse(
                "План за наследување",
                "Подобрување на знаењето.",
                List.of(new StudyPlanResponse.StudyTask(
                        1,
                        "Наследување",
                        "Повтори ја теоријата.",
                        30,
                        "Подобро разбирање на темата."
                ))
        );

        when(courseRepository.existsByIdAndUserId(
                courseId, userId
        )).thenReturn(true);

        when(studyCoachService.generateStudyPlan(
                userId, courseId
        )).thenReturn(expected);

        StudyPlanResponse result =
                controller.getStudyPlan(userId, courseId);

        assertEquals(expected, result);
        assertEquals(1, result.tasks().size());
        assertEquals(30, result.tasks().get(0).durationMinutes());

        verify(courseRepository)
                .existsByIdAndUserId(courseId, userId);

        verify(studyCoachService)
                .generateStudyPlan(userId, courseId);
    }

    @Test
    void nonOwnerCannotRequestStudyPlan() {
        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();

        when(courseRepository.existsByIdAndUserId(
                courseId, userId
        )).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.getStudyPlan(userId, courseId)
        );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        verifyNoInteractions(studyCoachService);
    }

}
