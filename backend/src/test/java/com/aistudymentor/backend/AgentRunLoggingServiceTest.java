package com.aistudymentor.backend;

import com.aistudymentor.backend.entity.*;
import com.aistudymentor.backend.repository.*;
import com.aistudymentor.backend.service.AgentRunLoggingService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

@ExtendWith(MockitoExtension.class)
class AgentRunLoggingServiceTest {

    @Mock
    private AgentRunRepository agentRunRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CourseRepository courseRepository;

    @InjectMocks
    private AgentRunLoggingService loggingService;

    private UUID userId;
    private UUID courseId;
    private User user;
    private Course course;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        courseId = UUID.randomUUID();

        user = mock(User.class);
        course = mock(Course.class);
    }

    @Test
    void startRunCreatesRunningAgentExecution() {
        UUID runId = UUID.randomUUID();

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(courseRepository.findById(courseId))
                .thenReturn(Optional.of(course));

        when(course.getUser()).thenReturn(user);
        when(user.getId()).thenReturn(userId);

        when(agentRunRepository.save(any(AgentRun.class)))
                .thenAnswer(invocation -> {
                    AgentRun run = invocation.getArgument(0);

                    assertEquals(
                            AgentRunStatus.RUNNING,
                            run.getStatus()
                    );

                    assertEquals(
                            AgentType.TUTOR,
                            run.getAgentType()
                    );

                    assertEquals(
                            "Објасни наследување",
                            run.getInputText()
                    );

                    assertNotNull(run.getStartedAt());
                    assertNull(run.getCompletedAt());

                    AgentRun saved = mock(AgentRun.class);
                    when(saved.getId()).thenReturn(runId);

                    return saved;
                });

        UUID result = loggingService.startRun(
                userId,
                courseId,
                AgentType.TUTOR,
                "Објасни наследување"
        );

        assertEquals(runId, result);

        verify(agentRunRepository).save(any(AgentRun.class));
    }

    @Test
    void completeRunMarksExecutionAsCompleted() {
        UUID runId = UUID.randomUUID();

        AgentRun run = new AgentRun();
        run.setStatus(AgentRunStatus.RUNNING);

        when(agentRunRepository.findById(runId))
                .thenReturn(Optional.of(run));

        when(agentRunRepository.save(run))
                .thenReturn(run);

        loggingService.completeRun(
                runId,
                "Наследувањето овозможува повторна употреба на код."
        );

        assertEquals(
                AgentRunStatus.COMPLETED,
                run.getStatus()
        );

        assertEquals(
                "Наследувањето овозможува повторна употреба на код.",
                run.getOutputText()
        );

        assertNotNull(run.getCompletedAt());
        assertNull(run.getErrorMessage());

        verify(agentRunRepository).save(run);
    }

    @Test
    void failRunMarksExecutionAsFailed() {
        UUID runId = UUID.randomUUID();

        AgentRun run = new AgentRun();
        run.setStatus(AgentRunStatus.RUNNING);

        when(agentRunRepository.findById(runId))
                .thenReturn(Optional.of(run));

        when(agentRunRepository.save(run))
                .thenReturn(run);

        loggingService.failRun(
                runId,
                "Ollama connection failed"
        );

        assertEquals(
                AgentRunStatus.FAILED,
                run.getStatus()
        );

        assertEquals(
                "Ollama connection failed",
                run.getErrorMessage()
        );

        assertNotNull(run.getCompletedAt());
        assertNull(run.getOutputText());

        verify(agentRunRepository).save(run);
    }

}
