package com.aistudymentor.backend.dto.course;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CourseResponse(

        UUID id,

        String title,

        String description,

        OffsetDateTime createdAt

) {
}