package com.aistudymentor.backend.dto.quiz;

import java.util.List;
import java.util.UUID;

public record AiMistakeAnalysisResponse(
        UUID attemptId,
        String summary,
        List<WeakConcept> weakConcepts,
        List<String> recommendations
) {
    public record WeakConcept(
            String concept,
            String reason,
            String priority
    ) {}
}
