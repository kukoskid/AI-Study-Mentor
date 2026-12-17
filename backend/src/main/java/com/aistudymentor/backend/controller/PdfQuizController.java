package com.aistudymentor.backend.controller;

import com.aistudymentor.backend.dto.quiz.QuizResponse;
import com.aistudymentor.backend.service.QuizService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/courses/{courseId}/documents")
public class PdfQuizController {

    private final QuizService quizService;

    public PdfQuizController(QuizService quizService) {
        this.quizService = quizService;
    }

    @PostMapping("/{documentId}/quiz")
    public ResponseEntity<QuizResponse> generatePdfQuiz(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID courseId,
            @PathVariable UUID documentId
    ) {
        QuizResponse response = quizService.generatePdfQuiz(
                userId,
                courseId,
                documentId
        );

        return ResponseEntity.ok(response);
    }
}
