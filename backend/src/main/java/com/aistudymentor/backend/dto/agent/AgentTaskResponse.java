package com.aistudymentor.backend.dto.agent;

import com.aistudymentor.backend.agent.AgentTaskType;
import com.aistudymentor.backend.dto.RagTutorResponse;
import com.aistudymentor.backend.dto.quiz.QuizResponse;
import com.aistudymentor.backend.dto.coach.StudyCoachResponse;
import com.aistudymentor.backend.dto.coach.StudyPlanResponse;

public record AgentTaskResponse(
        AgentTaskType taskType,
        String agentName,
        RagTutorResponse tutorResponse,
        QuizResponse quizResponse,
        StudyCoachResponse coachResponse,
        StudyPlanResponse studyPlanResponse
) {

    public static AgentTaskResponse tutor(
            RagTutorResponse response
    ) {
        return new AgentTaskResponse(
                AgentTaskType.TUTOR_QUESTION,
                "TUTOR",
                response,
                null,
                null,
                null
        );
    }

    public static AgentTaskResponse assessment(
            QuizResponse response
    ) {
        return new AgentTaskResponse(
                AgentTaskType.GENERATE_QUIZ,
                "ASSESSMENT",
                null,
                response,
                null,
                null
        );
    }

    public static AgentTaskResponse recommendations(
            StudyCoachResponse response
    ) {
        return new AgentTaskResponse(
                AgentTaskType.COACH_RECOMMENDATIONS,
                "STUDY_COACH",
                null,
                null,
                response,
                null
        );
    }

    public static AgentTaskResponse studyPlan(
            StudyPlanResponse response
    ) {
        return new AgentTaskResponse(
                AgentTaskType.GENERATE_STUDY_PLAN,
                "STUDY_COACH",
                null,
                null,
                null,
                response
        );
    }
}
