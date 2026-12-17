package com.aistudymentor.backend.dto.quiz;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record QuizSubmitRequest(
        @NotEmpty List<@NotNull @Valid QuizSubmitAnswerRequest> answers,
        java.util.UUID submissionKey
) {
    public QuizSubmitRequest(List<QuizSubmitAnswerRequest> answers) {
        this(answers, null);
    }
}
