package com.aistudymentor.backend;

import com.aistudymentor.backend.entity.*;
import com.aistudymentor.backend.repository.*;
import com.aistudymentor.backend.service.AgentRunLoggingService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class AgentRunLoggingIntegrationTest {

    @Autowired
    private AgentRunLoggingService loggingService;

    @Autowired
    private AgentRunRepository agentRunRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Test
    void startRunPersistsRunningStatusInPostgres() {
        User user = new User();
        user.setFullName("Agent Integration Student");
        user.setEmail(
                "agent-test-" + UUID.randomUUID() + "@example.com"
        );
        user.setPasswordHash("integration-test-password-hash");
        user = userRepository.saveAndFlush(user);

        Course course = new Course();
        course.setUser(user);
        course.setTitle("Објектно ориентирано програмирање");
        course = courseRepository.saveAndFlush(course);

        UUID runId = loggingService.startRun(
                user.getId(),
                course.getId(),
                AgentType.TUTOR,
                "TUTOR_QUESTION"
        );

        AgentRun saved = agentRunRepository.findById(runId)
                .orElseThrow();

        assertEquals(AgentRunStatus.RUNNING, saved.getStatus());
        assertEquals(AgentType.TUTOR, saved.getAgentType());
        assertEquals("TUTOR_QUESTION", saved.getInputText());
        assertEquals(user.getId(), saved.getUser().getId());
        assertEquals(course.getId(), saved.getCourse().getId());

        assertNotNull(saved.getStartedAt());
        assertNull(saved.getCompletedAt());
        assertNull(saved.getErrorMessage());
    }

    private User createTestUser() {
        User user = new User();
        user.setFullName("Agent Integration Student");
        user.setEmail(
                "agent-test-" + UUID.randomUUID() + "@example.com"
        );
        user.setPasswordHash("integration-test-password-hash");

        return userRepository.saveAndFlush(user);
    }

    private Course createTestCourse(User user) {
        Course course = new Course();
        course.setUser(user);
        course.setTitle("Тест предмет");

        return courseRepository.saveAndFlush(course);
    }

    private UUID createRunningAgent() {
        User user = createTestUser();
        Course course = createTestCourse(user);

        return loggingService.startRun(
                user.getId(),
                course.getId(),
                AgentType.TUTOR,
                "TUTOR_QUESTION"
        );
    }

    @Test
    void completeRunPersistsCompletedStatus() {
        UUID runId = createRunningAgent();

        loggingService.completeRun(
                runId,
                "Успешно генериран одговор"
        );

        AgentRun saved = agentRunRepository.findById(runId)
                .orElseThrow();

        assertEquals(
                AgentRunStatus.COMPLETED,
                saved.getStatus()
        );
        assertEquals(
                "Успешно генериран одговор",
                saved.getOutputText()
        );
        assertNotNull(saved.getStartedAt());
        assertNotNull(saved.getCompletedAt());
        assertFalse(
                saved.getCompletedAt().isBefore(saved.getStartedAt())
        );
        assertNull(saved.getErrorMessage());
    }

    @Test
    void failRunPersistsFailedStatus() {
        UUID runId = createRunningAgent();

        loggingService.failRun(
                runId,
                "Ollama connection failed"
        );

        AgentRun saved = agentRunRepository.findById(runId)
                .orElseThrow();

        assertEquals(
                AgentRunStatus.FAILED,
                saved.getStatus()
        );
        assertEquals(
                "Ollama connection failed",
                saved.getErrorMessage()
        );
        assertNotNull(saved.getCompletedAt());
        assertNull(saved.getOutputText());
    }

    @Test
    void failRunUsesDefaultMessageWhenErrorIsBlank() {
        UUID runId = createRunningAgent();

        loggingService.failRun(runId, " ");

        AgentRun saved = agentRunRepository.findById(runId)
                .orElseThrow();

        assertEquals(
                AgentRunStatus.FAILED,
                saved.getStatus()
        );
        assertEquals(
                "Agent execution failed",
                saved.getErrorMessage()
        );
    }

    @Test
    void completedRunCannotBeCompletedAgain() {
        UUID runId = createRunningAgent();

        loggingService.completeRun(runId, "Прв одговор");

        assertThrows(
                IllegalStateException.class,
                () -> loggingService.completeRun(
                        runId,
                        "Втор одговор"
                )
        );

        AgentRun saved = agentRunRepository.findById(runId)
                .orElseThrow();

        assertEquals(
                AgentRunStatus.COMPLETED,
                saved.getStatus()
        );
        assertEquals(
                "Прв одговор",
                saved.getOutputText()
        );
    }

    @Test
    void failedRunCannotBeCompleted() {
        UUID runId = createRunningAgent();

        loggingService.failRun(runId, "AI service unavailable");

        assertThrows(
                IllegalStateException.class,
                () -> loggingService.completeRun(
                        runId,
                        "Одговор"
                )
        );

        AgentRun saved = agentRunRepository.findById(runId)
                .orElseThrow();

        assertEquals(
                AgentRunStatus.FAILED,
                saved.getStatus()
        );
        assertEquals(
                "AI service unavailable",
                saved.getErrorMessage()
        );
    }

    @Test
    void studentCannotStartAgentForAnotherUsersCourse() {
        User owner = createTestUser();
        User otherStudent = createTestUser();

        Course course = createTestCourse(owner);

        assertThrows(
                IllegalArgumentException.class,
                () -> loggingService.startRun(
                        otherStudent.getId(),
                        course.getId(),
                        AgentType.TUTOR,
                        "TUTOR_QUESTION"
                )
        );

        assertTrue(
                agentRunRepository
                        .findByUserIdAndCourseIdOrderByCreatedAtDesc(
                                otherStudent.getId(),
                                course.getId()
                        )
                        .isEmpty()
        );
    }

}
