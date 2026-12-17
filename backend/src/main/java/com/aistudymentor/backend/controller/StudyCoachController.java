package com.aistudymentor.backend.controller;

import com.aistudymentor.backend.dto.coach.StudyCoachResponse;
import com.aistudymentor.backend.dto.coach.StudyPlanResponse;
import com.aistudymentor.backend.dto.coach.TopicMasteryResponse;
import com.aistudymentor.backend.repository.CourseRepository;
import com.aistudymentor.backend.service.StudyCoachService;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/courses/{courseId}/coach")
public class StudyCoachController {

    private final StudyCoachService studyCoachService;
    private final CourseRepository courseRepository;

    public StudyCoachController(
            StudyCoachService studyCoachService,
            CourseRepository courseRepository
    ) {
        this.studyCoachService = studyCoachService;
        this.courseRepository = courseRepository;
    }

    @GetMapping("/mastery")
    public List<TopicMasteryResponse> getTopicMastery(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID courseId
    ) {
        verifyCourseOwnership(userId, courseId);

        return studyCoachService.getTopicMastery(userId, courseId);
    }

    @GetMapping("/recommendations")
    public StudyCoachResponse getRecommendations(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID courseId
    ) {
        verifyCourseOwnership(userId, courseId);

        return studyCoachService.getRecommendations(userId, courseId);
    }


    @GetMapping("/study-plan")
    public StudyPlanResponse getStudyPlan(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID courseId
    ) {
        verifyCourseOwnership(userId, courseId);

        return studyCoachService.generateStudyPlan(userId, courseId);
    }

    private void verifyCourseOwnership(
            UUID userId,
            UUID courseId
    ) {
        if (userId == null ||
                !courseRepository.existsByIdAndUserId(
                        courseId, userId
                )) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Course not found"
            );
        }
    }
}
