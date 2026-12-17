package com.aistudymentor.backend.service;

import com.aistudymentor.backend.dto.coach.StudyCoachResponse;
import com.aistudymentor.backend.dto.coach.StudyPlanResponse;
import com.aistudymentor.backend.dto.quiz.QuizResponse;
import com.aistudymentor.backend.dto.RagTutorResponse;

import com.aistudymentor.backend.agent.AgentTaskType;
import com.aistudymentor.backend.agent.AgentIntentClassifier;
import com.aistudymentor.backend.dto.agent.AgentTaskResponse;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Service;

import com.aistudymentor.backend.entity.AgentType;
import java.util.UUID;

@Service
public class AgentOrchestratorService {

    private final RagTutorService tutorService;
    private final QuizService quizService;
    private final StudyCoachService coachService;
    private final AgentIntentClassifier intentClassifier;
    private final AgentRunLoggingService agentRunLoggingService;

    public AgentOrchestratorService(
            RagTutorService tutorService,
            QuizService quizService,
            StudyCoachService coachService,
            AgentIntentClassifier intentClassifier,
            AgentRunLoggingService agentRunLoggingService
    ) {
        this.tutorService = tutorService;
        this.quizService = quizService;
        this.coachService = coachService;
        this.intentClassifier = intentClassifier;
        this.agentRunLoggingService = agentRunLoggingService;
    }



    public AgentTaskResponse executeMessage(
            UUID userId,
            UUID courseId,
            String message
    ) {
        AgentTaskType taskType = intentClassifier.classify(message);

        return executeTask(userId, courseId, taskType, message);
    }

    public AgentTaskResponse executeTask(
            UUID userId,
            UUID courseId,
            AgentTaskType taskType,
            String question
    ) {
        if (taskType == null) {
            throw new IllegalArgumentException(
                    "Agent task type cannot be null"
            );
        }

        if (taskType == AgentTaskType.TUTOR_QUESTION
                && (question == null || question.isBlank())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Tutor question cannot be empty"
            );
        }


        AgentType agentType = switch (taskType) {
            case TUTOR_QUESTION -> AgentType.TUTOR;
            case GENERATE_QUIZ -> AgentType.ASSESSMENT;
            case COACH_RECOMMENDATIONS, GENERATE_STUDY_PLAN ->
                    AgentType.STUDY_COACH;
        };

        UUID runId = agentRunLoggingService.startRun(
                userId,
                courseId,
                agentType,
                taskType.name()
        );

        try {
            AgentTaskResponse response = switch (taskType) {
                case TUTOR_QUESTION ->
                        AgentTaskResponse.tutor(
                                askTutor(userId, courseId, question)
                        );

                case GENERATE_QUIZ ->
                        AgentTaskResponse.assessment(
                                generateAssessment(userId, courseId)
                        );

                case COACH_RECOMMENDATIONS ->
                        AgentTaskResponse.recommendations(
                                getCoachRecommendations(userId, courseId)
                        );

                case GENERATE_STUDY_PLAN ->
                        AgentTaskResponse.studyPlan(
                                generateStudyPlan(userId, courseId)
                        );
            };

            agentRunLoggingService.completeRun(
                    runId,
                    "Task completed: " + taskType.name()
            );

            return response;

        } catch (RuntimeException exception) {
            try {
                agentRunLoggingService.failRun(
                        runId,
                        "Task failed: " + taskType.name()
                );
            } catch (RuntimeException loggingException) {
                exception.addSuppressed(loggingException);
            }

            throw exception;
        }

    }

    public RagTutorResponse explainRecommendedTopic(
            UUID userId,
            UUID courseId,
            String topicName
    ) {
        if (topicName == null || topicName.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Topic name cannot be empty"
            );
        }

        String question = StudyLanguage.english()
                ? "Explain the topic '" + topicName.trim() + "' from the course materials with a practical example."
                : "Објасни ја детално темата '"
                + topicName.trim()
                + "' врз основа на материјалите од предметот. "
                + "Вклучи ги главните концепти и практичен пример.";

        UUID runId = agentRunLoggingService.startRun(
                userId,
                courseId,
                AgentType.TUTOR,
                "EXPLAIN_RECOMMENDED_TOPIC"
        );

        try {
            RagTutorResponse response =
                    tutorService.ask(userId, courseId, question);

            agentRunLoggingService.completeRun(
                    runId,
                    "Task completed: EXPLAIN_RECOMMENDED_TOPIC"
            );

            return response;

        } catch (RuntimeException exception) {
            try {
                agentRunLoggingService.failRun(
                        runId,
                        "Task failed: EXPLAIN_RECOMMENDED_TOPIC"
                );
            } catch (RuntimeException loggingException) {
                exception.addSuppressed(loggingException);
            }

            throw exception;
        }
    }

    public RagTutorResponse askTutor(
            UUID userId,
            UUID courseId,
            String question
    ) {
        return tutorService.ask(userId, courseId, question);
    }

    public QuizResponse generateTopicAssessment(
            UUID userId,
            UUID courseId,
            String topicName
    ) {
        UUID runId = agentRunLoggingService.startRun(
                userId,
                courseId,
                AgentType.ASSESSMENT,
                "GENERATE_TOPIC_ASSESSMENT"
        );

        try {
            QuizResponse response = quizService.generateTopicQuiz(
                    userId,
                    courseId,
                    topicName
            );

            agentRunLoggingService.completeRun(
                    runId,
                    "Task completed: GENERATE_TOPIC_ASSESSMENT"
            );

            return response;

        } catch (RuntimeException exception) {
            try {
                agentRunLoggingService.failRun(
                        runId,
                        "Task failed: GENERATE_TOPIC_ASSESSMENT"
                );
            } catch (RuntimeException loggingException) {
                exception.addSuppressed(loggingException);
            }

            throw exception;
        }
    }

    public QuizResponse generateAssessment(
            UUID userId,
            UUID courseId
    ) {
        return quizService.generateCourseQuiz(userId, courseId);
    }

    public StudyCoachResponse getCoachRecommendations(
            UUID userId,
            UUID courseId
    ) {
        return coachService.getRecommendations(userId, courseId);
    }

    public StudyPlanResponse generateStudyPlan(
            UUID userId,
            UUID courseId
    ) {
        return coachService.generateStudyPlan(userId, courseId);
    }
}
