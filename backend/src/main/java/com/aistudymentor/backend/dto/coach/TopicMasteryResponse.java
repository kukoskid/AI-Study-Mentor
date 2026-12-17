package com.aistudymentor.backend.dto.coach;

import java.math.BigDecimal;

public record TopicMasteryResponse(
        String topicName,
        BigDecimal masteryScore,
        int assessmentCount
) {
}
