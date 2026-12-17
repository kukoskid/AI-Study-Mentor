package com.aistudymentor.backend.dto.course;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCourseRequest(

        @NotBlank(message = "Course title is required")
        @Size(max = 200, message = "Title must not exceed 200 characters")
        String title,

        @jakarta.validation.constraints.Size(max = 2000) String description

) {
}