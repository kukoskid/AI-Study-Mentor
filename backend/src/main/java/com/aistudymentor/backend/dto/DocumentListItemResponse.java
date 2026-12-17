package com.aistudymentor.backend.dto;

import java.util.UUID;

public record DocumentListItemResponse(
        UUID id,
        String title,
        String processingStatus,
        long chunkCount
) {
}
