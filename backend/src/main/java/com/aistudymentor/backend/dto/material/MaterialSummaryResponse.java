
package com.aistudymentor.backend.dto.material;

import java.util.UUID;

public record MaterialSummaryResponse(
        UUID materialId,
        UUID courseId,
        String title,
        String summary
) {
}
