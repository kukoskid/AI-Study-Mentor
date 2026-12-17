package com.aistudymentor.backend.dto.quiz;

import java.util.List;
import java.util.UUID;

public record QuizResultResponse(
        UUID attemptId,
        UUID quizId,
        int score,
        int totalQuestions,
        double percentage,
        List<QuestionResult> questions
) {
    public record QuestionResult(
            UUID questionId,
            String question,
            List<String> options,
            int selectedAnswerIndex,
            int correctAnswerIndex,
            boolean correct,
            String explanation
    ) {
    }
}
