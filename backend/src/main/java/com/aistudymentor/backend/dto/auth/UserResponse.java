package com.aistudymentor.backend.dto.auth;

import java.time.OffsetDateTime;
import java.util.UUID;

public record UserResponse(

        UUID id,

        String fullName,

        String email,

        OffsetDateTime createdAt

) {
}