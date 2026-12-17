
package com.aistudymentor.backend.dto.material;

import java.time.OffsetDateTime;
import java.util.UUID;

public record StudyMaterialResponse(
        UUID id,
        UUID courseId,
        String title,
        String content,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
