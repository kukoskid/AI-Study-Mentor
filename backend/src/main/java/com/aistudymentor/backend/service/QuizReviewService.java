package com.aistudymentor.backend.service;

import com.aistudymentor.backend.dto.quiz.QuizReviewResponse;
import com.aistudymentor.backend.entity.QuizAnswer;
import com.aistudymentor.backend.entity.QuizAttempt;
import com.aistudymentor.backend.entity.QuizAttemptStatus;
import com.aistudymentor.backend.entity.Question;
import com.aistudymentor.backend.repository.QuizAnswerRepository;
import com.aistudymentor.backend.repository.QuizAttemptRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class QuizReviewService {

    private final QuizAttemptRepository attemptRepository;
    private final QuizAnswerRepository answerRepository;

    public QuizReviewService(
            QuizAttemptRepository attemptRepository,
            QuizAnswerRepository answerRepository
    ) {
        this.attemptRepository = attemptRepository;
        this.answerRepository = answerRepository;
    }

    @Transactional(readOnly = true)
    public QuizReviewResponse getReview(UUID userId, UUID attemptId) {
        if (userId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required"
            );
        }

        QuizAttempt attempt = attemptRepository.findById(attemptId)
                .orElseThrow(this::notFound);

        if (!attempt.getUser().getId().equals(userId)) {
            throw notFound();
        }

        if (attempt.getStatus() != QuizAttemptStatus.COMPLETED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Quiz attempt is not completed"
            );
        }

        List<QuizReviewResponse.ReviewedQuestion> questions =
                answerRepository.findByAttemptId(attemptId)
                        .stream()
                        .map(this::toReviewedQuestion)
                        .sorted(Comparator.comparingInt(
                                QuizReviewResponse.ReviewedQuestion::questionIndex
                        ))
                        .toList();

        return new QuizReviewResponse(
                attempt.getId(),
                attempt.getQuiz().getId(),
                attempt.getQuiz().getTitle(),
                attempt.getScore(),
                attempt.getTotalQuestions(),
                attempt.getSubmittedAt(),
                questions
        );
    }

    private QuizReviewResponse.ReviewedQuestion toReviewedQuestion(
            QuizAnswer answer
    ) {
        Question question = answer.getQuestion();

        return new QuizReviewResponse.ReviewedQuestion(
                question.getId(),
                question.getQuestionIndex(),
                question.getQuestionText(),
                question.getOptions(),
                answer.getSelectedAnswerIndex(),
                question.getCorrectAnswerIndex(),
                Boolean.TRUE.equals(answer.getCorrect()),
                question.getExplanation()
        );
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Quiz attempt not found"
        );
    }
}
