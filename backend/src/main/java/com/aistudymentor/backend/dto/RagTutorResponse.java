
package com.aistudymentor.backend.dto;

import java.util.List;
import java.util.UUID;

public record RagTutorResponse(
        String answer,
        List<Source> sources
) {

    public record Source(
            UUID documentId,
            String documentTitle,
            int pageNumber,
            double similarity
    ) {
    }
}
