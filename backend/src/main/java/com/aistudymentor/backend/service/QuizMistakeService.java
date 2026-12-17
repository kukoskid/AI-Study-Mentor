package com.aistudymentor.backend.service;

import com.aistudymentor.backend.dto.quiz.QuizMistakeResponse;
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

import java.util.List;
import java.util.UUID;

@Service
public class QuizMistakeService {

    private final QuizAttemptRepository attemptRepository;
    private final QuizAnswerRepository answerRepository;

    public QuizMistakeService(
            QuizAttemptRepository attemptRepository,
            QuizAnswerRepository answerRepository
    ) {
        this.attemptRepository = attemptRepository;
        this.answerRepository = answerRepository;
    }

    @Transactional(readOnly = true)
    public QuizMistakeResponse getMistakes(
            UUID userId,
            UUID attemptId
    ) {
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

        List<QuizAnswer> answers =
                answerRepository.findByAttemptId(attemptId);

        List<QuizMistakeResponse.Mistake> mistakes = answers.stream()
                .filter(answer -> !Boolean.TRUE.equals(answer.getCorrect()))
                .map(answer -> {
                    Question question = answer.getQuestion();

                    int selected = answer.getSelectedAnswerIndex();
                    int correct = question.getCorrectAnswerIndex();

                    List<String> options = question.getOptions();

                    return new QuizMistakeResponse.Mistake(
                            question.getId(),
                            question.getQuestionText(),
                            options.get(selected),
                            options.get(correct),
                            question.getExplanation()
                    );
                })
                .toList();

        return new QuizMistakeResponse(
                attempt.getId(),
                attempt.getTotalQuestions(),
                attempt.getScore(),
                mistakes.size(),
                mistakes
        );
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Quiz attempt not found"
        );
    }
}
