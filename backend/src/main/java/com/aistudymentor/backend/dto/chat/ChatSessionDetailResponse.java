package com.aistudymentor.backend.dto.chat;

import java.util.List;

public record ChatSessionDetailResponse(
        ChatSessionResponse session,
        List<ChatMessageResponse> messages
) {
}
