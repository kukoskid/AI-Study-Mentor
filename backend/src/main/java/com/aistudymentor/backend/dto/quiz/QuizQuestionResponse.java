package com.aistudymentor.backend.dto.quiz;

import java.util.List;

public record QuizQuestionResponse(
        String question,
        List<String> options,
        int correctAnswerIndex,
        String explanation,
        String topicName
) {
    public QuizQuestionResponse(
            String question,
            List<String> options,
            int correctAnswerIndex,
            String explanation
    ) {
        this(
                question,
                options,
                correctAnswerIndex,
                explanation,
                null
        );
    }
}
