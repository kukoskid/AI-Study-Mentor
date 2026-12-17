
package com.aistudymentor.backend.dto;

import java.util.UUID;

public record DocumentUploadResponse(
        UUID documentId,
        int embeddedChunks,
        String status
) {
}
