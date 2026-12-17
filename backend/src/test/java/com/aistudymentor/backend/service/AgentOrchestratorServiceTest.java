package com.aistudymentor.backend.service;

import org.mockito.Answers;

import org.mockito.Mock;

import com.aistudymentor.backend.agent.AgentTaskType;
import com.aistudymentor.backend.agent.AgentIntentClassifier;
import com.aistudymentor.backend.dto.agent.AgentTaskResponse;

import com.aistudymentor.backend.dto.quiz.QuizResponse;
import com.aistudymentor.backend.dto.coach.StudyCoachResponse;
import com.aistudymentor.backend.dto.coach.StudyPlanResponse;

import com.aistudymentor.backend.dto.RagTutorResponse;
import static org.junit.jupiter.api.Assertions.*;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.mockito.Mockito.*;

class AgentOrchestratorServiceTest {

    @Mock(answer = Answers.RETURNS_DEFAULTS)
    private AgentRunLoggingService loggingService;


    private AgentIntentClassifier intentClassifier;

    private RagTutorService tutorService;
    private QuizService quizService;
    private StudyCoachService coachService;
    private AgentOrchestratorService orchestrator;

    private UUID userId;
    private UUID courseId;

    @BeforeEach
    void setUp() {
        tutorService = mock(RagTutorService.class);
        quizService = mock(QuizService.class);
        coachService = mock(StudyCoachService.class);

        intentClassifier = mock(AgentIntentClassifier.class);

        loggingService = org.mockito.Mockito.mock(AgentRunLoggingService.class);
        orchestrator = new AgentOrchestratorService(
                tutorService,
                quizService,
                coachService,
                intentClassifier,
                loggingService
        );

        userId = UUID.randomUUID();
        courseId = UUID.randomUUID();
    }

    @Test
    void routesTutorRequest() {
        orchestrator.askTutor(userId, courseId, "Што е наследување?");

        verify(tutorService).ask(
                userId,
                courseId,
                "Што е наследување?"
        );

        verifyNoInteractions(quizService, coachService);
    }

    @Test
    void routesAssessmentRequest() {
        orchestrator.generateAssessment(userId, courseId);

        verify(quizService).generateCourseQuiz(userId, courseId);

        verifyNoInteractions(tutorService, coachService);
    }

    @Test
    void routesCoachRecommendationsRequest() {
        orchestrator.getCoachRecommendations(userId, courseId);

        verify(coachService).getRecommendations(userId, courseId);

        verifyNoInteractions(tutorService, quizService);
    }

    @Test
    void routesStudyPlanRequest() {
        orchestrator.generateStudyPlan(userId, courseId);

        verify(coachService).generateStudyPlan(userId, courseId);

        verifyNoInteractions(tutorService, quizService);
    }

    @Test
    void executeTaskRoutesTutorQuestion() {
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

        verifyNoInteractions(quizService, coachService);
    }

    @Test
    void executeTaskRoutesQuizGeneration() {
        orchestrator.executeTask(
                userId,
                courseId,
                AgentTaskType.GENERATE_QUIZ,
                null
        );

        verify(quizService).generateCourseQuiz(userId, courseId);
        verifyNoInteractions(tutorService, coachService);
    }

    @Test
    void executeTaskRoutesCoachRecommendations() {
        orchestrator.executeTask(
                userId,
                courseId,
                AgentTaskType.COACH_RECOMMENDATIONS,
                null
        );

        verify(coachService).getRecommendations(userId, courseId);
        verifyNoInteractions(tutorService, quizService);
    }

    @Test
    void executeTaskRoutesStudyPlan() {
        orchestrator.executeTask(
                userId,
                courseId,
                AgentTaskType.GENERATE_STUDY_PLAN,
                null
        );

        verify(coachService).generateStudyPlan(userId, courseId);
        verifyNoInteractions(tutorService, quizService);
    }

    @Test
    void executeTaskRejectsNullTaskType() {
        assertThrows(
                IllegalArgumentException.class,
                () -> orchestrator.executeTask(
                        userId,
                        courseId,
                        null,
                        null
                )
        );

        verifyNoInteractions(
                tutorService,
                quizService,
                coachService
        );
    }


    @Test
    void executeTaskReturnsTypedTutorResponse() {
        RagTutorResponse expected = mock(RagTutorResponse.class);

        when(tutorService.ask(
                userId,
                courseId,
                "Објасни наследување"
        )).thenReturn(expected);

        AgentTaskResponse result = orchestrator.executeTask(
                userId,
                courseId,
                AgentTaskType.TUTOR_QUESTION,
                "Објасни наследување"
        );

        assertEquals(
                AgentTaskType.TUTOR_QUESTION,
                result.taskType()
        );

        assertEquals("TUTOR", result.agentName());

        assertSame(expected, result.tutorResponse());

        assertNull(result.quizResponse());
        assertNull(result.coachResponse());
        assertNull(result.studyPlanResponse());

        verifyNoInteractions(quizService, coachService);
    }


    @Test
    void executeTaskReturnsTypedQuizResponse() {
        QuizResponse expected = mock(QuizResponse.class);

        when(quizService.generateCourseQuiz(userId, courseId))
                .thenReturn(expected);

        AgentTaskResponse result = orchestrator.executeTask(
                userId, courseId, AgentTaskType.GENERATE_QUIZ, null
        );

        assertEquals(AgentTaskType.GENERATE_QUIZ, result.taskType());
        assertEquals("ASSESSMENT", result.agentName());
        assertSame(expected, result.quizResponse());

        assertNull(result.tutorResponse());
        assertNull(result.coachResponse());
        assertNull(result.studyPlanResponse());

        verifyNoInteractions(tutorService, coachService);
    }

    @Test
    void executeTaskReturnsTypedCoachResponse() {
        StudyCoachResponse expected = mock(StudyCoachResponse.class);

        when(coachService.getRecommendations(userId, courseId))
                .thenReturn(expected);

        AgentTaskResponse result = orchestrator.executeTask(
                userId, courseId,
                AgentTaskType.COACH_RECOMMENDATIONS, null
        );

        assertEquals(
                AgentTaskType.COACH_RECOMMENDATIONS,
                result.taskType()
        );
        assertEquals("STUDY_COACH", result.agentName());
        assertSame(expected, result.coachResponse());

        assertNull(result.tutorResponse());
        assertNull(result.quizResponse());
        assertNull(result.studyPlanResponse());

        verifyNoInteractions(tutorService, quizService);
    }

    @Test
    void executeTaskReturnsTypedStudyPlanResponse() {
        StudyPlanResponse expected = mock(StudyPlanResponse.class);

        when(coachService.generateStudyPlan(userId, courseId))
                .thenReturn(expected);

        AgentTaskResponse result = orchestrator.executeTask(
                userId, courseId,
                AgentTaskType.GENERATE_STUDY_PLAN, null
        );

        assertEquals(
                AgentTaskType.GENERATE_STUDY_PLAN,
                result.taskType()
        );
        assertEquals("STUDY_COACH", result.agentName());
        assertSame(expected, result.studyPlanResponse());

        assertNull(result.tutorResponse());
        assertNull(result.quizResponse());
        assertNull(result.coachResponse());

        verifyNoInteractions(tutorService, quizService);
    }


    @Test
    void rejectsNullTutorQuestion() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> orchestrator.executeTask(
                        userId,
                        courseId,
                        AgentTaskType.TUTOR_QUESTION,
                        null
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verifyNoInteractions(
                tutorService,
                quizService,
                coachService
        );
    }

    @Test
    void rejectsBlankTutorQuestion() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> orchestrator.executeTask(
                        userId,
                        courseId,
                        AgentTaskType.TUTOR_QUESTION,
                        "   "
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verifyNoInteractions(
                tutorService,
                quizService,
                coachService
        );
    }

    @Test
    void allowsQuizGenerationWithoutQuestion() {
        orchestrator.executeTask(
                userId,
                courseId,
                AgentTaskType.GENERATE_QUIZ,
                null
        );

        verify(quizService).generateCourseQuiz(userId, courseId);

        verifyNoInteractions(tutorService, coachService);
    }


    @Test
    void executeMessageRoutesToTutor() {
        String message = "Објасни ми наследување";

        when(intentClassifier.classify(message))
                .thenReturn(AgentTaskType.TUTOR_QUESTION);

        orchestrator.executeMessage(userId, courseId, message);

        verify(intentClassifier).classify(message);
        verify(tutorService).ask(userId, courseId, message);
        verifyNoInteractions(quizService, coachService);
    }

    @Test
    void executeMessageRoutesToAssessment() {
        String message = "Генерирај квиз";

        when(intentClassifier.classify(message))
                .thenReturn(AgentTaskType.GENERATE_QUIZ);

        orchestrator.executeMessage(userId, courseId, message);

        verify(intentClassifier).classify(message);
        verify(quizService).generateCourseQuiz(userId, courseId);
        verifyNoInteractions(tutorService, coachService);
    }

    @Test
    void executeMessageRoutesToCoachRecommendations() {
        String message = "Што треба да повторам?";

        when(intentClassifier.classify(message))
                .thenReturn(AgentTaskType.COACH_RECOMMENDATIONS);

        orchestrator.executeMessage(userId, courseId, message);

        verify(intentClassifier).classify(message);
        verify(coachService).getRecommendations(userId, courseId);
        verifyNoInteractions(tutorService, quizService);
    }

    @Test
    void executeMessageRoutesToStudyPlan() {
        String message = "Направи ми план за учење";

        when(intentClassifier.classify(message))
                .thenReturn(AgentTaskType.GENERATE_STUDY_PLAN);

        orchestrator.executeMessage(userId, courseId, message);

        verify(intentClassifier).classify(message);
        verify(coachService).generateStudyPlan(userId, courseId);
        verifyNoInteractions(tutorService, quizService);
    }


    @Test
    void generateTopicAssessmentDelegatesToQuizService() {
        java.util.UUID userId = java.util.UUID.randomUUID();
        java.util.UUID courseId = java.util.UUID.randomUUID();
        String topicName = "Наследување";

        org.mockito.Mockito.when(
                quizService.generateTopicQuiz(
                        userId,
                        courseId,
                        topicName
                )
        ).thenReturn(null);

        org.junit.jupiter.api.Assertions.assertNull(
                orchestrator.generateTopicAssessment(
                        userId,
                        courseId,
                        topicName
                )
        );

        org.mockito.Mockito.verify(quizService).generateTopicQuiz(
                userId,
                courseId,
                topicName
        );
    }


    @Test
    void explainRecommendedTopicDelegatesToTutor() {
        java.util.UUID userId = java.util.UUID.randomUUID();
        java.util.UUID courseId = java.util.UUID.randomUUID();

        orchestrator.explainRecommendedTopic(
                userId,
                courseId,
                "  Наследување  "
        );

        org.mockito.ArgumentCaptor<String> questionCaptor =
                org.mockito.ArgumentCaptor.forClass(String.class);

        org.mockito.Mockito.verify(tutorService).ask(
                org.mockito.Mockito.eq(userId),
                org.mockito.Mockito.eq(courseId),
                questionCaptor.capture()
        );

        String question = questionCaptor.getValue();

        org.junit.jupiter.api.Assertions.assertTrue(
                question.contains("Наследување")
        );

        org.junit.jupiter.api.Assertions.assertTrue(
                question.contains("материјалите од предметот")
        );

        org.junit.jupiter.api.Assertions.assertFalse(
                question.contains("  Наследување  ")
        );
    }


    @org.junit.jupiter.api.Test
    void successfulTutorTaskIsLogged() {
        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID runId = UUID.randomUUID();

        org.mockito.Mockito.when(
                loggingService.startRun(
                        userId,
                        courseId,
                        com.aistudymentor.backend.entity.AgentType.TUTOR,
                        "TUTOR_QUESTION"
                )
        ).thenReturn(runId);

        orchestrator.executeTask(
                userId,
                courseId,
                AgentTaskType.TUTOR_QUESTION,
                "Објасни наследување"
        );

        org.mockito.Mockito.verify(loggingService).startRun(
                userId,
                courseId,
                com.aistudymentor.backend.entity.AgentType.TUTOR,
                "TUTOR_QUESTION"
        );

        org.mockito.Mockito.verify(loggingService).completeRun(
                runId,
                "Task completed: TUTOR_QUESTION"
        );

        org.mockito.Mockito.verify(
                loggingService,
                org.mockito.Mockito.never()
        ).failRun(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.anyString()
        );
    }


    @org.junit.jupiter.api.Test
    void failedTutorTaskIsLogged() {
        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID runId = UUID.randomUUID();

        org.mockito.Mockito.when(
                loggingService.startRun(
                        userId,
                        courseId,
                        com.aistudymentor.backend.entity.AgentType.TUTOR,
                        "TUTOR_QUESTION"
                )
        ).thenReturn(runId);

        RuntimeException tutorError =
                new RuntimeException("Ollama unavailable");

        org.mockito.Mockito.when(
                tutorService.ask(
                        userId,
                        courseId,
                        "Објасни наследување"
                )
        ).thenThrow(tutorError);

        RuntimeException thrown =
                org.junit.jupiter.api.Assertions.assertThrows(
                        RuntimeException.class,
                        () -> orchestrator.executeTask(
                                userId,
                                courseId,
                                AgentTaskType.TUTOR_QUESTION,
                                "Објасни наследување"
                        )
                );

        org.junit.jupiter.api.Assertions.assertSame(
                tutorError,
                thrown
        );

        org.mockito.Mockito.verify(loggingService).startRun(
                userId,
                courseId,
                com.aistudymentor.backend.entity.AgentType.TUTOR,
                "TUTOR_QUESTION"
        );

        org.mockito.Mockito.verify(loggingService).failRun(
                runId,
                "Task failed: TUTOR_QUESTION"
        );

        org.mockito.Mockito.verify(
                loggingService,
                org.mockito.Mockito.never()
        ).completeRun(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.anyString()
        );
    }


    @org.junit.jupiter.api.Test
    void successfulRecommendedTopicExplanationIsLogged() {
        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID runId = UUID.randomUUID();

        org.mockito.Mockito.when(
                loggingService.startRun(
                        userId,
                        courseId,
                        com.aistudymentor.backend.entity.AgentType.TUTOR,
                        "EXPLAIN_RECOMMENDED_TOPIC"
                )
        ).thenReturn(runId);

        orchestrator.explainRecommendedTopic(
                userId,
                courseId,
                "Наследување"
        );

        org.mockito.Mockito.verify(tutorService).ask(
                org.mockito.ArgumentMatchers.eq(userId),
                org.mockito.ArgumentMatchers.eq(courseId),
                org.mockito.ArgumentMatchers.contains("Наследување")
        );

        org.mockito.Mockito.verify(loggingService).startRun(
                userId,
                courseId,
                com.aistudymentor.backend.entity.AgentType.TUTOR,
                "EXPLAIN_RECOMMENDED_TOPIC"
        );

        org.mockito.Mockito.verify(loggingService).completeRun(
                runId,
                "Task completed: EXPLAIN_RECOMMENDED_TOPIC"
        );

        org.mockito.Mockito.verify(
                loggingService,
                org.mockito.Mockito.never()
        ).failRun(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.anyString()
        );
    }

}
