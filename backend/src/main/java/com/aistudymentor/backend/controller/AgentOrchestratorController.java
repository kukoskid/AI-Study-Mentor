package com.aistudymentor.backend.controller;

import com.aistudymentor.backend.agent.AgentTaskType;
import com.aistudymentor.backend.dto.agent.AgentTaskRequest;
import com.aistudymentor.backend.dto.agent.AgentMessageRequest;
import com.aistudymentor.backend.dto.agent.AgentTaskResponse;
import com.aistudymentor.backend.repository.CourseRepository;
import com.aistudymentor.backend.service.AgentOrchestratorService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RestController
@RequestMapping("/api/courses/{courseId}/agent")
public class AgentOrchestratorController {

    private final AgentOrchestratorService orchestratorService;
    private final CourseRepository courseRepository;

    public AgentOrchestratorController(
            AgentOrchestratorService orchestratorService,
            CourseRepository courseRepository
    ) {
        this.orchestratorService = orchestratorService;
        this.courseRepository = courseRepository;
    }

    @PostMapping("/tasks")
    public AgentTaskResponse executeTask(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID courseId,
            @Valid @RequestBody AgentTaskRequest request
    ) {
        if (userId == null ||
                !courseRepository.existsByIdAndUserId(courseId, userId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Course not found"
            );
        }

        if (request.taskType() == AgentTaskType.TUTOR_QUESTION
                && request.topicName() != null) {

            return AgentTaskResponse.tutor(
                    orchestratorService.explainRecommendedTopic(
                            userId,
                            courseId,
                            request.topicName()
                    )
            );
        }

        if (request.taskType() == AgentTaskType.GENERATE_QUIZ
                && request.topicName() != null) {

            return AgentTaskResponse.assessment(
                    orchestratorService.generateTopicAssessment(
                            userId,
                            courseId,
                            request.topicName()
                    )
            );
        }

        return orchestratorService.executeTask(
                userId,
                courseId,
                request.taskType(),
                request.question()
        );
    }

    @PostMapping("/message")
    public AgentTaskResponse executeMessage(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID courseId,
            @Valid @RequestBody AgentMessageRequest request
    ) {
        if (userId == null ||
                !courseRepository.existsByIdAndUserId(courseId, userId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Course not found"
            );
        }

        return orchestratorService.executeMessage(
                userId,
                courseId,
                request.message()
        );
    }

}
