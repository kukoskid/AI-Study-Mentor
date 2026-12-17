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
@RequestMapping("/api/courses/{courseId}")
public class CourseQuizController {

    private final QuizService quizService;

    public CourseQuizController(QuizService quizService) {
        this.quizService = quizService;
    }

    @PostMapping("/final-quiz")
    public ResponseEntity<QuizResponse> generateFinalQuiz(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID courseId
    ) {
        QuizResponse response = quizService.generateCourseQuiz(
                userId,
                courseId
        );

        return ResponseEntity.ok(response);
    }
}
