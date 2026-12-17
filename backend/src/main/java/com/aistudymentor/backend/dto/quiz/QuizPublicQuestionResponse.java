package com.aistudymentor.backend.dto.quiz;

import java.util.List;
import java.util.UUID;

public record QuizPublicQuestionResponse(
        UUID questionId,
        String question,
        List<String> options
) {
}
