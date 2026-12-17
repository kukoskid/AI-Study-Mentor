package com.aistudymentor.backend.controller;

import com.aistudymentor.backend.agent.AgentTaskType;
import com.aistudymentor.backend.dto.agent.AgentTaskRequest;
import com.aistudymentor.backend.dto.agent.AgentMessageRequest;
import com.aistudymentor.backend.dto.agent.AgentTaskResponse;
import com.aistudymentor.backend.repository.CourseRepository;
import com.aistudymentor.backend.service.AgentOrchestratorService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AgentOrchestratorControllerTest {

    private AgentOrchestratorService orchestratorService;
    private CourseRepository courseRepository;
    private AgentOrchestratorController controller;

    private UUID userId;
    private UUID courseId;

    @BeforeEach
    void setUp() {
        orchestratorService = mock(AgentOrchestratorService.class);
        courseRepository = mock(CourseRepository.class);

        controller = new AgentOrchestratorController(
                orchestratorService,
                courseRepository
        );

        userId = UUID.randomUUID();
        courseId = UUID.randomUUID();
    }

    @Test
    void ownerCanExecuteAgentTask() {
        AgentTaskRequest request = new AgentTaskRequest(
                AgentTaskType.TUTOR_QUESTION,
                "Објасни наследување"
        );

        AgentTaskResponse expected = mock(AgentTaskResponse.class);

        when(courseRepository.existsByIdAndUserId(
                courseId, userId
        )).thenReturn(true);

        when(orchestratorService.executeTask(
                userId,
                courseId,
                AgentTaskType.TUTOR_QUESTION,
                "Објасни наследување"
        )).thenReturn(expected);

        AgentTaskResponse result = controller.executeTask(
                userId,
                courseId,
                request
        );

        assertSame(expected, result);

        verify(courseRepository)
                .existsByIdAndUserId(courseId, userId);

        verify(orchestratorService).executeTask(
                userId,
                courseId,
                AgentTaskType.TUTOR_QUESTION,
                "Објасни наследување"
        );
    }

    @Test
    void nonOwnerCannotExecuteAgentTask() {
        AgentTaskRequest request = new AgentTaskRequest(
                AgentTaskType.GENERATE_QUIZ,
                null
        );

        when(courseRepository.existsByIdAndUserId(
                courseId, userId
        )).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.executeTask(
                        userId,
                        courseId,
                        request
                )
        );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        verifyNoInteractions(orchestratorService);
    }

    @Test
    void unauthenticatedUserCannotExecuteAgentTask() {
        AgentTaskRequest request = new AgentTaskRequest(
                AgentTaskType.GENERATE_STUDY_PLAN,
                null
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.executeTask(
                        null,
                        courseId,
                        request
                )
        );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        verifyNoInteractions(
                courseRepository,
                orchestratorService
        );
    }

    @Test
    void ownerCanExecuteMessage() {
        AgentMessageRequest request = new AgentMessageRequest(
                "Направи ми план за учење"
        );

        AgentTaskResponse expected = mock(AgentTaskResponse.class);

        when(courseRepository.existsByIdAndUserId(courseId, userId))
                .thenReturn(true);

        when(orchestratorService.executeMessage(
                userId, courseId, request.message()
        )).thenReturn(expected);

        AgentTaskResponse result = controller.executeMessage(
                userId, courseId, request
        );

        assertSame(expected, result);

        verify(orchestratorService).executeMessage(
                userId, courseId, request.message()
        );
    }

    @Test
    void nonOwnerCannotExecuteMessage() {
        AgentMessageRequest request = new AgentMessageRequest(
                "Генерирај квиз"
        );

        when(courseRepository.existsByIdAndUserId(courseId, userId))
                .thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.executeMessage(
                        userId, courseId, request
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verifyNoInteractions(orchestratorService);
    }

    @Test
    void unauthenticatedUserCannotExecuteMessage() {
        AgentMessageRequest request = new AgentMessageRequest(
                "Објасни ми наследување"
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.executeMessage(
                        null, courseId, request
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verifyNoInteractions(
                courseRepository,
                orchestratorService
        );
    }


    @Test
    void ownerCanGenerateTopicAssessment() {
        AgentTaskRequest request = new AgentTaskRequest(
                AgentTaskType.GENERATE_QUIZ,
                null,
                "Наследување"
        );

        when(courseRepository.existsByIdAndUserId(
                courseId, userId
        )).thenReturn(true);

        AgentTaskResponse result = controller.executeTask(
                userId,
                courseId,
                request
        );

        assertEquals(
                AgentTaskType.GENERATE_QUIZ,
                result.taskType()
        );

        assertEquals("ASSESSMENT", result.agentName());

        verify(orchestratorService).generateTopicAssessment(
                userId,
                courseId,
                "Наследување"
        );

        verify(orchestratorService, never()).executeTask(
                any(),
                any(),
                any(),
                any()
        );
    }


    @Test
    void ownerCanRequestRecommendedTopicExplanation() {
        AgentTaskRequest request = new AgentTaskRequest(
                AgentTaskType.TUTOR_QUESTION,
                null,
                "Наследување"
        );

        when(courseRepository.existsByIdAndUserId(
                courseId, userId
        )).thenReturn(true);

        AgentTaskResponse result = controller.executeTask(
                userId,
                courseId,
                request
        );

        assertEquals(
                AgentTaskType.TUTOR_QUESTION,
                result.taskType()
        );

        assertEquals("TUTOR", result.agentName());

        verify(orchestratorService).explainRecommendedTopic(
                userId,
                courseId,
                "Наследување"
        );

        verify(orchestratorService, never()).executeTask(
                any(),
                any(),
                any(),
                any()
        );

        verify(orchestratorService, never())
                .generateTopicAssessment(
                        any(),
                        any(),
                        any()
                );
    }

}
