package com.aistudymentor.backend.dto.quiz;

import java.util.List;
import java.util.UUID;

public record QuizMistakeResponse(
        UUID attemptId,
        int totalQuestions,
        int correctAnswers,
        int incorrectAnswers,
        List<Mistake> mistakes
) {
    public record Mistake(
            UUID questionId,
            String question,
            String selectedAnswer,
            String correctAnswer,
            String explanation
    ) {
    }
}
