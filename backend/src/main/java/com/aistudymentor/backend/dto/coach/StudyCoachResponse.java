package com.aistudymentor.backend.dto.coach;

import java.util.List;

public record StudyCoachResponse(
        String summary,
        List<Recommendation> recommendations
) {
    public record Recommendation(
            String topicName,
            String priority,
            String reason,
            String suggestedAction
    ) {
    }
}
