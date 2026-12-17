package com.aistudymentor.backend.controller;

import com.aistudymentor.backend.dto.quiz.QuizHistoryResponse;
import com.aistudymentor.backend.service.QuizHistoryService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/courses")
public class QuizHistoryController {

    private final QuizHistoryService quizHistoryService;

    public QuizHistoryController(
            QuizHistoryService quizHistoryService
    ) {
        this.quizHistoryService = quizHistoryService;
    }

    @GetMapping("/{courseId}/quiz-history")
    public ResponseEntity<List<QuizHistoryResponse>> getQuizHistory(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID courseId
    ) {
        List<QuizHistoryResponse> history =
                quizHistoryService.getCourseHistory(userId, courseId);

        return ResponseEntity.ok(history);
    }
}
