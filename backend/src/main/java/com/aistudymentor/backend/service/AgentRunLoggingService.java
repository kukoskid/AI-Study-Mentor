package com.aistudymentor.backend.service;

import com.aistudymentor.backend.entity.AgentRun;
import com.aistudymentor.backend.entity.AgentRunStatus;
import com.aistudymentor.backend.entity.AgentType;
import com.aistudymentor.backend.repository.AgentRunRepository;
import com.aistudymentor.backend.repository.CourseRepository;
import com.aistudymentor.backend.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
public class AgentRunLoggingService {

    private final AgentRunRepository agentRunRepository;
    private final UserRepository userRepository;
    private final CourseRepository courseRepository;

    public AgentRunLoggingService(
            AgentRunRepository agentRunRepository,
            UserRepository userRepository,
            CourseRepository courseRepository
    ) {
        this.agentRunRepository = agentRunRepository;
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public UUID startRun(
            UUID userId,
            UUID courseId,
            AgentType agentType,
            String inputText
    ) {
        if (userId == null || courseId == null || agentType == null) {
            throw new IllegalArgumentException(
                    "User, course and agent type are required"
            );
        }

        var user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "User not found"
                ));

        var course = courseRepository.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Course not found"
                ));

        if (!course.getUser().getId().equals(userId)) {
            throw new IllegalArgumentException(
                    "Course does not belong to user"
            );
        }

        AgentRun run = new AgentRun();
        run.setUser(user);
        run.setCourse(course);
        run.setAgentType(agentType);
        run.setStatus(AgentRunStatus.RUNNING);
        run.setInputText(inputText);
        run.setStartedAt(OffsetDateTime.now());

        return agentRunRepository.save(run).getId();
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void completeRun(UUID runId, String outputText) {
        if (runId == null) {
            throw new IllegalArgumentException("Run ID is required");
        }

        AgentRun run = agentRunRepository.findById(runId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Agent run not found"
                ));

        if (run.getStatus() != AgentRunStatus.RUNNING) {
            throw new IllegalStateException(
                    "Only running agent executions can be completed"
            );
        }

        run.setStatus(AgentRunStatus.COMPLETED);
        run.setOutputText(outputText);
        run.setCompletedAt(OffsetDateTime.now());

        agentRunRepository.save(run);
    }


    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void failRun(UUID runId, String errorMessage) {
        if (runId == null) {
            throw new IllegalArgumentException("Run ID is required");
        }

        AgentRun run = agentRunRepository.findById(runId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Agent run not found"
                ));

        if (run.getStatus() != AgentRunStatus.RUNNING) {
            throw new IllegalStateException(
                    "Only running agent executions can be marked as failed"
            );
        }

        run.setStatus(AgentRunStatus.FAILED);
        run.setErrorMessage(
                errorMessage == null || errorMessage.isBlank()
                        ? "Agent execution failed"
                        : errorMessage
        );
        run.setCompletedAt(OffsetDateTime.now());

        agentRunRepository.save(run);
    }

}
