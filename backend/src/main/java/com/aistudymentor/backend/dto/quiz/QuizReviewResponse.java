package com.aistudymentor.backend.dto.quiz;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record QuizReviewResponse(
        UUID attemptId,
        UUID quizId,
        String quizTitle,
        int score,
        int totalQuestions,
        OffsetDateTime submittedAt,
        List<ReviewedQuestion> questions
) {
    public record ReviewedQuestion(
            UUID questionId,
            int questionIndex,
            String question,
            List<String> options,
            int selectedAnswerIndex,
            int correctAnswerIndex,
            boolean correct,
            String explanation
    ) {}
}
