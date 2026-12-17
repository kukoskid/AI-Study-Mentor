package com.aistudymentor.backend.dto.agent;

import jakarta.validation.constraints.NotBlank;

public record AgentMessageRequest(
        @NotBlank String message
) {
}
