package com.aistudymentor.backend.dto.quiz;

import java.util.List;
import java.util.UUID;

public record QuizResponse(
        UUID quizId,
        UUID materialId,
        UUID courseId,
        String title,
        List<QuizPublicQuestionResponse> questions
) {
}
