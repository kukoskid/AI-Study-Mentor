package com.aistudymentor.backend.dto.chat;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ChatSessionResponse(
        UUID id,
        String title,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
