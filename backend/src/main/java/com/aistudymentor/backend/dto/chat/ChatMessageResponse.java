package com.aistudymentor.backend.dto.chat;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ChatMessageResponse(
        UUID id,
        String role,
        String content,
        List<Map<String, Object>> sources,
        OffsetDateTime createdAt
) {
}
