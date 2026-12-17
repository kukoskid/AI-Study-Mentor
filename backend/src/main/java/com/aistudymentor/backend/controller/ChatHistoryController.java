package com.aistudymentor.backend.controller;

import com.aistudymentor.backend.dto.chat.ChatMessageResponse;
import com.aistudymentor.backend.dto.chat.ChatSessionDetailResponse;
import com.aistudymentor.backend.dto.chat.ChatSessionResponse;
import com.aistudymentor.backend.dto.chat.SendChatMessageRequest;
import com.aistudymentor.backend.service.ChatHistoryService;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/courses/{courseId}/tutor/sessions")
public class ChatHistoryController {

    private final ChatHistoryService chatHistoryService;

    public ChatHistoryController(
            ChatHistoryService chatHistoryService
    ) {
        this.chatHistoryService = chatHistoryService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ChatSessionResponse create(
            @PathVariable UUID courseId,
            Authentication authentication
    ) {
        return chatHistoryService.createSession(
                getUserId(authentication),
                courseId
        );
    }

    @GetMapping
    public List<ChatSessionResponse> list(
            @PathVariable UUID courseId,
            Authentication authentication
    ) {
        return chatHistoryService.listSessions(
                getUserId(authentication),
                courseId
        );
    }

    @GetMapping("/{sessionId}")
    public ChatSessionDetailResponse get(
            @PathVariable UUID courseId,
            @PathVariable UUID sessionId,
            Authentication authentication
    ) {
        return chatHistoryService.getSession(
                getUserId(authentication),
                courseId,
                sessionId
        );
    }

    @DeleteMapping("/{sessionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable UUID courseId,
            @PathVariable UUID sessionId,
            Authentication authentication
    ) {
        chatHistoryService.deleteSession(
                getUserId(authentication),
                courseId,
                sessionId
        );
    }

    @PostMapping("/{sessionId}/messages")
    public ChatMessageResponse sendMessage(
            @PathVariable UUID courseId,
            @PathVariable UUID sessionId,
            @RequestBody SendChatMessageRequest request,
            Authentication authentication
    ) {
        return chatHistoryService.sendMessage(
                getUserId(authentication),
                courseId,
                sessionId,
                request == null ? null : request.question()
        );
    }

    private UUID getUserId(Authentication authentication) {
        if (authentication == null ||
                !authentication.isAuthenticated()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required"
            );
        }

        try {
            return UUID.fromString(authentication.getName());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid authenticated user"
            );
        }
    }
}
