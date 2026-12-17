package com.aistudymentor.backend.controller;

import com.aistudymentor.backend.dto.quiz.QuizReviewResponse;
import com.aistudymentor.backend.service.QuizReviewService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/quiz-attempts")
public class QuizReviewController {

    private final QuizReviewService quizReviewService;

    public QuizReviewController(QuizReviewService quizReviewService) {
        this.quizReviewService = quizReviewService;
    }

    @GetMapping("/{attemptId}/review")
    public ResponseEntity<QuizReviewResponse> getReview(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID attemptId
    ) {
        return ResponseEntity.ok(
                quizReviewService.getReview(userId, attemptId)
        );
    }
}
