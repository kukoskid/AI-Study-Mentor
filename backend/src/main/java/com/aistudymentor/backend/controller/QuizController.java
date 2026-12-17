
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
@RequestMapping("/api/courses/{courseId}/materials")
public class QuizController {

    private final QuizService quizService;

    public QuizController(QuizService quizService) {
        this.quizService = quizService;
    }

    @PostMapping("/{materialId}/quiz")
    public ResponseEntity<QuizResponse> generateQuiz(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID courseId,
            @PathVariable UUID materialId
    ) {
        QuizResponse response = quizService.generateQuiz(
                userId,
                courseId,
                materialId
        );

        return ResponseEntity.ok(response);
    }
}
