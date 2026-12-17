package com.aistudymentor.backend.dto;

import java.util.UUID;

public record DocumentSearchResult(
        UUID chunkId,
        UUID documentId,
        String documentTitle,
        int pageNumber,
        String content,
        double similarity
) {
}