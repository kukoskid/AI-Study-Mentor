package com.aistudymentor.backend.service;

import com.aistudymentor.backend.dto.coach.TopicMasteryResponse;
import com.aistudymentor.backend.dto.coach.StudyCoachResponse;
import com.aistudymentor.backend.dto.coach.StudyPlanResponse;
import com.aistudymentor.backend.entity.TopicMastery;
import com.aistudymentor.backend.repository.TopicMasteryRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class StudyCoachService {

    private final TopicMasteryRepository masteryRepository;
    private final StudyCoachAiService aiService;

    public StudyCoachService(
            TopicMasteryRepository masteryRepository,
            StudyCoachAiService aiService
    ) {
        this.masteryRepository = masteryRepository;
        this.aiService = aiService;
    }

    @Transactional(readOnly = true)
    public List<TopicMasteryResponse> getTopicMastery(
            UUID userId,
            UUID courseId
    ) {
        List<TopicMastery> topics = masteryRepository
                .findByUserIdAndCourseIdOrderByMasteryScoreAsc(
                        userId,
                        courseId
                );

        return topics.stream()
                .map(topic -> new TopicMasteryResponse(
                        topic.getTopicName(),
                        topic.getMasteryScore(),
                        topic.getAssessmentCount()
                ))
                .toList();
    }

    public StudyCoachResponse getRecommendations(
            UUID userId,
            UUID courseId
    ) {
        List<TopicMasteryResponse> topics =
                getTopicMastery(userId, courseId);

        return aiService.analyze(topics);
    }


    public StudyPlanResponse generateStudyPlan(
            UUID userId,
            UUID courseId
    ) {
        List<TopicMasteryResponse> topics =
                getTopicMastery(userId, courseId);

        return aiService.generateStudyPlan(topics);
    }

}
