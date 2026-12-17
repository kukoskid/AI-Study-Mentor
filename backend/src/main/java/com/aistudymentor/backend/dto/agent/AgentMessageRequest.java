package com.aistudymentor.backend.dto.agent;

import jakarta.validation.constraints.NotBlank;

public record AgentMessageRequest(
        @NotBlank @jakarta.validation.constraints.Size(max = 2000) String message
) {
}
