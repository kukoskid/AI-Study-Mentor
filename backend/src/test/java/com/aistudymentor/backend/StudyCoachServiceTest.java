package com.aistudymentor.backend;

import com.aistudymentor.backend.dto.coach.TopicMasteryResponse;
import com.aistudymentor.backend.dto.coach.StudyCoachResponse;
import com.aistudymentor.backend.dto.coach.StudyPlanResponse;
import com.aistudymentor.backend.entity.TopicMastery;
import com.aistudymentor.backend.repository.TopicMasteryRepository;
import com.aistudymentor.backend.service.StudyCoachService;
import com.aistudymentor.backend.service.StudyCoachAiService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudyCoachServiceTest {

    @Mock
    TopicMasteryRepository masteryRepository;

    @Mock
    StudyCoachAiService aiService;

    @Test
    void returnsTopicMasteryForRequestedUserAndCourse() {

        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();

        TopicMastery weakTopic = new TopicMastery();
        weakTopic.setTopicName("Наследување");
        weakTopic.setMasteryScore(new BigDecimal("40.00"));
        weakTopic.setAssessmentCount(5);

        TopicMastery strongTopic = new TopicMastery();
        strongTopic.setTopicName("Енкапсулација");
        strongTopic.setMasteryScore(new BigDecimal("80.00"));
        strongTopic.setAssessmentCount(10);

        when(masteryRepository
                .findByUserIdAndCourseIdOrderByMasteryScoreAsc(
                        userId, courseId
                ))
                .thenReturn(List.of(weakTopic, strongTopic));

        StudyCoachService service =
                new StudyCoachService(masteryRepository, aiService);

        List<TopicMasteryResponse> result =
                service.getTopicMastery(userId, courseId);

        assertEquals(2, result.size());

        assertEquals("Наследување", result.get(0).topicName());
        assertEquals(
                0,
                new BigDecimal("40.00")
                        .compareTo(result.get(0).masteryScore())
        );
        assertEquals(5, result.get(0).assessmentCount());

        assertEquals("Енкапсулација", result.get(1).topicName());
        assertEquals(10, result.get(1).assessmentCount());

        verify(masteryRepository)
                .findByUserIdAndCourseIdOrderByMasteryScoreAsc(
                        userId, courseId
                );
    }

    @Test
    void getRecommendationsPassesTopicMasteryToAiService() {

        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();

        TopicMastery weakTopic = new TopicMastery();
        weakTopic.setTopicName("Наследување");
        weakTopic.setMasteryScore(new BigDecimal("40.00"));
        weakTopic.setAssessmentCount(5);

        when(masteryRepository
                .findByUserIdAndCourseIdOrderByMasteryScoreAsc(
                        userId, courseId
                ))
                .thenReturn(List.of(weakTopic));

        StudyCoachResponse expected = new StudyCoachResponse(
                "Потребно е повторување.",
                List.of(new StudyCoachResponse.Recommendation(
                        "Наследување",
                        "HIGH",
                        "Ниска совладаност на темата.",
                        "Повтори ја темата и реши нов квиз."
                ))
        );

        when(aiService.analyze(List.of(
                new TopicMasteryResponse(
                        "Наследување",
                        new BigDecimal("40.00"),
                        5
                )
        ))).thenReturn(expected);

        StudyCoachService service =
                new StudyCoachService(masteryRepository, aiService);

        StudyCoachResponse result =
                service.getRecommendations(userId, courseId);

        assertEquals(expected, result);
        assertEquals(1, result.recommendations().size());
        assertEquals(
                "HIGH",
                result.recommendations().get(0).priority()
        );

        verify(masteryRepository)
                .findByUserIdAndCourseIdOrderByMasteryScoreAsc(
                        userId, courseId
                );

        verify(aiService).analyze(List.of(
                new TopicMasteryResponse(
                        "Наследување",
                        new BigDecimal("40.00"),
                        5
                )
        ));
    }


    @Test
    void generateStudyPlanPassesTopicMasteryToAiService() {
        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();

        TopicMastery topic = new TopicMastery();
        topic.setTopicName("Наследување");
        topic.setMasteryScore(new BigDecimal("40.00"));
        topic.setAssessmentCount(5);

        when(masteryRepository
                .findByUserIdAndCourseIdOrderByMasteryScoreAsc(
                        userId, courseId
                ))
                .thenReturn(List.of(topic));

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

        List<TopicMasteryResponse> masteryData = List.of(
                new TopicMasteryResponse(
                        "Наследување",
                        new BigDecimal("40.00"),
                        5
                )
        );

        when(aiService.generateStudyPlan(masteryData))
                .thenReturn(expected);

        StudyCoachService service = new StudyCoachService(
                masteryRepository,
                aiService
        );

        StudyPlanResponse result =
                service.generateStudyPlan(userId, courseId);

        assertEquals(expected, result);
        assertEquals(1, result.tasks().size());
        assertEquals(30, result.tasks().get(0).durationMinutes());

        verify(masteryRepository)
                .findByUserIdAndCourseIdOrderByMasteryScoreAsc(
                        userId, courseId
                );

        verify(aiService).generateStudyPlan(masteryData);
    }

}
