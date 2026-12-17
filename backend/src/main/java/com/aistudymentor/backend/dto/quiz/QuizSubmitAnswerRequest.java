package com.aistudymentor.backend.dto.quiz;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record QuizSubmitAnswerRequest(
        @NotNull UUID questionId,
        @NotNull @Min(0) @Max(3) Integer selectedAnswerIndex
) {
}
