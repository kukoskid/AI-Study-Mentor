package com.aistudymentor.backend;

import com.aistudymentor.backend.agent.AgentTaskType;
import com.aistudymentor.backend.entity.*;
import com.aistudymentor.backend.repository.*;
import com.aistudymentor.backend.service.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringBootTest
class AgentOrchestrationLoggingIntegrationTest {

    @Autowired
    private AgentOrchestratorService orchestrator;

    @Autowired
    private AgentRunRepository agentRunRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CourseRepository courseRepository;

    @MockitoBean
    private RagTutorService tutorService;

    @MockitoBean
    private QuizService quizService;

    @MockitoBean
    private StudyCoachService coachService;

    private UUID userId;
    private UUID courseId;

    @BeforeEach
    void setUp() {
        User user = new User();
        user.setFullName("Orchestration Integration Student");
        user.setEmail(
                "orchestration-" + UUID.randomUUID() + "@example.com"
        );
        user.setPasswordHash("integration-test-hash");

        user = userRepository.saveAndFlush(user);

        Course course = new Course();
        course.setUser(user);
        course.setTitle("Интеграциски тест предмет");

        course = courseRepository.saveAndFlush(course);

        userId = user.getId();
        courseId = course.getId();
    }

    private AgentRun latestRun() {
        List<AgentRun> runs =
                agentRunRepository
                        .findByUserIdAndCourseIdOrderByCreatedAtDesc(
                                userId,
                                courseId
                        );

        assertEquals(1, runs.size());

        return runs.get(0);
    }

    private void assertCompleted(AgentType type, String taskName) {
        AgentRun run = latestRun();

        assertEquals(type, run.getAgentType());
        assertEquals(AgentRunStatus.COMPLETED, run.getStatus());
        assertEquals(taskName, run.getInputText());
        assertNotNull(run.getStartedAt());
        assertNotNull(run.getCompletedAt());
        assertNull(run.getErrorMessage());
    }

    @Test
    void tutorExecutionIsPersistedAsCompleted() {
        orchestrator.executeTask(
                userId,
                courseId,
                AgentTaskType.TUTOR_QUESTION,
                "Објасни наследување"
        );

        verify(tutorService).ask(
                userId,
                courseId,
                "Објасни наследување"
        );

        assertCompleted(AgentType.TUTOR, "TUTOR_QUESTION");
    }

    @Test
    void assessmentExecutionIsPersistedAsCompleted() {
        orchestrator.executeTask(
                userId,
                courseId,
                AgentTaskType.GENERATE_QUIZ,
                null
        );

        verify(quizService).generateCourseQuiz(userId, courseId);

        assertCompleted(AgentType.ASSESSMENT, "GENERATE_QUIZ");
    }

    @Test
    void coachRecommendationsArePersistedAsCompleted() {
        orchestrator.executeTask(
                userId,
                courseId,
                AgentTaskType.COACH_RECOMMENDATIONS,
                null
        );

        verify(coachService).getRecommendations(userId, courseId);

        assertCompleted(
                AgentType.STUDY_COACH,
                "COACH_RECOMMENDATIONS"
        );
    }

    @Test
    void studyPlanExecutionIsPersistedAsCompleted() {
        orchestrator.executeTask(
                userId,
                courseId,
                AgentTaskType.GENERATE_STUDY_PLAN,
                null
        );

        verify(coachService).generateStudyPlan(userId, courseId);

        assertCompleted(
                AgentType.STUDY_COACH,
                "GENERATE_STUDY_PLAN"
        );
    }

    @Test
    void failedTutorExecutionIsPersistedAsFailed() {
        when(tutorService.ask(
                eq(userId),
                eq(courseId),
                anyString()
        )).thenThrow(new RuntimeException("Ollama unavailable"));

        assertThrows(
                RuntimeException.class,
                () -> orchestrator.executeTask(
                        userId,
                        courseId,
                        AgentTaskType.TUTOR_QUESTION,
                        "Објасни наследување"
                )
        );

        AgentRun run = latestRun();

        assertEquals(AgentType.TUTOR, run.getAgentType());
        assertEquals(AgentRunStatus.FAILED, run.getStatus());
        assertEquals(
                "Task failed: TUTOR_QUESTION",
                run.getErrorMessage()
        );
        assertNotNull(run.getCompletedAt());
        assertNull(run.getOutputText());
    }

    @Test
    void topicTutorExecutionIsPersistedAsCompleted() {
        orchestrator.explainRecommendedTopic(
                userId,
                courseId,
                "Наследување"
        );

        verify(tutorService).ask(
                eq(userId),
                eq(courseId),
                contains("Наследување")
        );

        assertCompleted(
                AgentType.TUTOR,
                "EXPLAIN_RECOMMENDED_TOPIC"
        );
    }

    @Test
    void topicAssessmentExecutionIsPersistedAsCompleted() {
        orchestrator.generateTopicAssessment(
                userId,
                courseId,
                "Наследување"
        );

        verify(quizService).generateTopicQuiz(
                userId,
                courseId,
                "Наследување"
        );

        assertCompleted(
                AgentType.ASSESSMENT,
                "GENERATE_TOPIC_ASSESSMENT"
        );
    }

    @Test
    void failedTopicAssessmentIsPersistedAsFailed() {
        when(quizService.generateTopicQuiz(
                userId,
                courseId,
                "Наследување"
        )).thenThrow(new RuntimeException("Quiz generation failed"));

        assertThrows(
                RuntimeException.class,
                () -> orchestrator.generateTopicAssessment(
                        userId,
                        courseId,
                        "Наследување"
                )
        );

        AgentRun run = latestRun();

        assertEquals(
                AgentRunStatus.FAILED,
                run.getStatus()
        );
        assertEquals(
                AgentType.ASSESSMENT,
                run.getAgentType()
        );
        assertEquals(
                "Task failed: GENERATE_TOPIC_ASSESSMENT",
                run.getErrorMessage()
        );
        assertNotNull(run.getCompletedAt());
    }

    @Test
    void failedTopicTutorIsPersistedAsFailed() {
        when(tutorService.ask(
                eq(userId),
                eq(courseId),
                anyString()
        )).thenThrow(new RuntimeException("Tutor unavailable"));

        assertThrows(
                RuntimeException.class,
                () -> orchestrator.explainRecommendedTopic(
                        userId,
                        courseId,
                        "Наследување"
                )
        );

        AgentRun run = latestRun();

        assertEquals(
                AgentRunStatus.FAILED,
                run.getStatus()
        );
        assertEquals(
                AgentType.TUTOR,
                run.getAgentType()
        );
        assertEquals(
                "Task failed: EXPLAIN_RECOMMENDED_TOPIC",
                run.getErrorMessage()
        );
    }

    @Test
    void blankTutorQuestionDoesNotCreateAgentRun() {
        assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> orchestrator.executeTask(
                        userId,
                        courseId,
                        AgentTaskType.TUTOR_QUESTION,
                        " "
                )
        );

        assertTrue(
                agentRunRepository
                        .findByUserIdAndCourseIdOrderByCreatedAtDesc(
                                userId,
                                courseId
                        )
                        .isEmpty()
        );

        verifyNoInteractions(tutorService);
    }

}
