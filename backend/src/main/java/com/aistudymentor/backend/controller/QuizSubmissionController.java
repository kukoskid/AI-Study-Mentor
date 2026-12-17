package com.aistudymentor.backend.controller;

import com.aistudymentor.backend.dto.quiz.QuizResultResponse;
import com.aistudymentor.backend.dto.quiz.QuizSubmitRequest;
import com.aistudymentor.backend.service.QuizSubmissionService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/quizzes")
public class QuizSubmissionController {

    private final QuizSubmissionService submissionService;

    public QuizSubmissionController(
            QuizSubmissionService submissionService
    ) {
        this.submissionService = submissionService;
    }

    @PostMapping("/{quizId}/submit")
    public ResponseEntity<QuizResultResponse> submitQuiz(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID quizId,
            @Valid @RequestBody QuizSubmitRequest request
    ) {
        QuizResultResponse result =
                submissionService.submit(userId, quizId, request);

        return ResponseEntity.ok(result);
    }
}
