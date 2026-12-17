package com.aistudymentor.backend.controller;

import com.aistudymentor.backend.dto.RagTutorRequest;
import com.aistudymentor.backend.dto.RagTutorResponse;
import com.aistudymentor.backend.service.RagTutorService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RestController
@RequestMapping("/api/courses/{courseId}/tutor")
public class RagTutorController {

    private final RagTutorService ragTutorService;

    public RagTutorController(RagTutorService ragTutorService) {
        this.ragTutorService = ragTutorService;
    }

    @PostMapping("/ask")
    public ResponseEntity<RagTutorResponse> ask(
            @PathVariable UUID courseId,
            @RequestBody RagTutorRequest request,
            Authentication authentication
    ) {

        if (authentication == null
                || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required"
            );
        }

        UUID userId;

        try {
            userId = UUID.fromString(authentication.getName());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid authenticated user"
            );
        }

        if (request == null
                || request.question() == null
                || request.question().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Question cannot be empty"
            );
        }

        RagTutorResponse response = ragTutorService.ask(
                userId,
                courseId,
                request.question().trim()
        );

        return ResponseEntity.ok(response);
    }
}