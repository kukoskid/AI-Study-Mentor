package com.aistudymentor.backend.service;

import com.aistudymentor.backend.dto.quiz.QuizHistoryResponse;
import com.aistudymentor.backend.entity.Course;
import com.aistudymentor.backend.entity.QuizAttempt;
import com.aistudymentor.backend.entity.QuizAttemptStatus;
import com.aistudymentor.backend.repository.CourseRepository;
import com.aistudymentor.backend.repository.QuizAttemptRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class QuizHistoryService {

    private final CourseRepository courseRepository;
    private final QuizAttemptRepository attemptRepository;

    public QuizHistoryService(
            CourseRepository courseRepository,
            QuizAttemptRepository attemptRepository
    ) {
        this.courseRepository = courseRepository;
        this.attemptRepository = attemptRepository;
    }

    @Transactional(readOnly = true)
    public List<QuizHistoryResponse> getCourseHistory(
            UUID userId,
            UUID courseId
    ) {
        if (userId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required"
            );
        }

        Course course = courseRepository.findById(courseId)
                .orElseThrow(this::notFound);

        if (!userId.equals(course.getUser().getId())) {
            throw notFound();
        }

        List<QuizAttempt> attempts =
                attemptRepository.findCourseHistory(
                        userId,
                        courseId,
                        QuizAttemptStatus.COMPLETED
                );

        return attempts.stream()
                .map(attempt -> {
                    int score = attempt.getScore();
                    int total = attempt.getTotalQuestions();

                    double percentage = total > 0
                            ? score * 100.0 / total
                            : 0.0;

                    return new QuizHistoryResponse(
                            attempt.getId(),
                            attempt.getQuiz().getId(),
                            attempt.getQuiz().getTitle(),
                            score,
                            total,
                            percentage,
                            attempt.getSubmittedAt()
                    );
                })
                .toList();
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Course not found"
        );
    }
}
