package com.aistudymentor.backend.controller;

import com.aistudymentor.backend.dto.quiz.QuizMistakeResponse;
import com.aistudymentor.backend.service.QuizMistakeService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/quiz-attempts")
public class QuizMistakeController {

    private final QuizMistakeService mistakeService;

    public QuizMistakeController(QuizMistakeService mistakeService) {
        this.mistakeService = mistakeService;
    }

    @GetMapping("/{attemptId}/mistakes")
    public ResponseEntity<QuizMistakeResponse> getMistakes(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID attemptId
    ) {
        QuizMistakeResponse response =
                mistakeService.getMistakes(userId, attemptId);

        return ResponseEntity.ok(response);
    }
}
