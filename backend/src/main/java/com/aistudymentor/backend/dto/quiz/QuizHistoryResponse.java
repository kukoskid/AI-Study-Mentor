package com.aistudymentor.backend.dto.quiz;

import java.time.OffsetDateTime;
import java.util.UUID;

public record QuizHistoryResponse(
        UUID attemptId,
        UUID quizId,
        String quizTitle,
        int score,
        int totalQuestions,
        double percentage,
        OffsetDateTime submittedAt
) {
}
