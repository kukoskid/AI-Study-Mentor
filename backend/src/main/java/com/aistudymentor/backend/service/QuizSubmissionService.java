package com.aistudymentor.backend.service;

import com.aistudymentor.backend.dto.quiz.QuizResultResponse;
import com.aistudymentor.backend.dto.quiz.QuizSubmitAnswerRequest;
import com.aistudymentor.backend.dto.quiz.QuizSubmitRequest;
import com.aistudymentor.backend.entity.*;
import com.aistudymentor.backend.repository.*;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class QuizSubmissionService {

    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;
    private final QuizAttemptRepository attemptRepository;
    private final QuizAnswerRepository answerRepository;
    private final UserRepository userRepository;
    private final TopicMasteryService topicMasteryService;

    public QuizSubmissionService(
            QuizRepository quizRepository,
            QuestionRepository questionRepository,
            QuizAttemptRepository attemptRepository,
            QuizAnswerRepository answerRepository,
            UserRepository userRepository,
            TopicMasteryService topicMasteryService
    ) {
        this.quizRepository = quizRepository;
        this.questionRepository = questionRepository;
        this.attemptRepository = attemptRepository;
        this.answerRepository = answerRepository;
        this.userRepository = userRepository;
        this.topicMasteryService = topicMasteryService;
    }

    @Transactional
    public QuizResultResponse submit(
            UUID userId,
            UUID quizId,
            QuizSubmitRequest request
    ) {
        if (userId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Authentication required"
            );
        }

        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(this::notFound);

        // Quiz may originate from a note or a PDF.
        UUID ownerId;

        if (quiz.getMaterial() != null) {
            ownerId = quiz.getMaterial()
                    .getCourse().getUser().getId();
        } else if (quiz.getDocument() != null) {
            ownerId = quiz.getDocument()
                    .getCourse().getUser().getId();
        } else if (quiz.getCourse() != null) {
            ownerId = quiz.getCourse().getUser().getId();
        } else {
            throw notFound();
        }

        if (!userId.equals(ownerId)) {
            throw notFound();
        }

        List<Question> questions =
                questionRepository.findByQuizIdOrderByQuestionIndexAsc(quizId);

        if (questions.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Quiz has no questions"
            );
        }

        if (request == null || request.answers() == null
                || request.answers().size() != questions.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "All quiz questions must be answered"
            );
        }

        Map<UUID, Integer> selectedAnswers = new HashMap<>();
        HashSet<UUID> validQuestionIds = new HashSet<>();

        for (Question question : questions) {
            validQuestionIds.add(question.getId());
        }

        for (QuizSubmitAnswerRequest answer : request.answers()) {
            if (answer == null
                    || answer.questionId() == null
                    || answer.selectedAnswerIndex() == null
                    || answer.selectedAnswerIndex() < 0
                    || answer.selectedAnswerIndex() > 3) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Invalid answer"
                );
            }

            if (!validQuestionIds.contains(answer.questionId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Question does not belong to this quiz"
                );
            }

            if (selectedAnswers.putIfAbsent(
                    answer.questionId(),
                    answer.selectedAnswerIndex()
            ) != null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Duplicate answer"
                );
            }
        }

        if (request.submissionKey() != null) {
            // Serialize retries for this owned quiz before inserting a new attempt.
            quizRepository.findLockedById(quizId).orElseThrow(this::notFound);
            var previous = attemptRepository.findByUserIdAndQuizIdAndSubmissionKey(
                    userId, quizId, request.submissionKey());
            if (previous.isPresent()) {
                QuizAttempt prior = previous.get();
                var saved = answerRepository.findByAttemptId(prior.getId());
                if (saved.size() != questions.size() || saved.stream().anyMatch(a ->
                        !a.getSelectedAnswerIndex().equals(selectedAnswers.get(a.getQuestion().getId())))) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Submission key reused");
                }
                return result(prior, quizId, questions, selectedAnswers);
            }
        }

        User user = userRepository.findById(userId)
                .orElseThrow(this::notFound);

        QuizAttempt attempt = new QuizAttempt();
        attempt.setQuiz(quiz);
        attempt.setSubmissionKey(request.submissionKey());
        attempt.setUser(user);
        attempt.setStatus(QuizAttemptStatus.COMPLETED);
        attempt.setTotalQuestions(questions.size());
        attempt.setSubmittedAt(OffsetDateTime.now());

        int score = 0;

        for (Question question : questions) {
            int selected = selectedAnswers.get(question.getId());

            if (selected == question.getCorrectAnswerIndex()) {
                score++;
            }
        }

        attempt.setScore(score);
        attemptRepository.save(attempt);

        for (Question question : questions) {
            int selected = selectedAnswers.get(question.getId());
            boolean correct =
                    selected == question.getCorrectAnswerIndex();

            QuizAnswer savedAnswer = new QuizAnswer();
            savedAnswer.setAttempt(attempt);
            savedAnswer.setQuiz(quiz);
            savedAnswer.setQuestion(question);
            savedAnswer.setSelectedAnswerIndex(selected);
            savedAnswer.setCorrect(correct);

            answerRepository.save(savedAnswer);

        }

        UUID courseId;

        if (quiz.getMaterial() != null) {
            courseId = quiz.getMaterial().getCourse().getId();
        } else if (quiz.getDocument() != null) {
            courseId = quiz.getDocument().getCourse().getId();
        } else {
            courseId = quiz.getCourse().getId();
        }

        // Ensure the new answers are written before recalculating mastery.
        answerRepository.flush();
        topicMasteryService.recalculate(userId, courseId);

        return result(attempt, quizId, questions, selectedAnswers);
    }

    private QuizResultResponse result(QuizAttempt attempt, UUID quizId,
                                      List<Question> questions, Map<UUID, Integer> selectedAnswers) {
        int score = attempt.getScore();
        List<QuizResultResponse.QuestionResult> results =
                new java.util.ArrayList<>();

        for (Question question : questions) {
            int selected = selectedAnswers.get(question.getId());
            boolean correct =
                    selected == question.getCorrectAnswerIndex();

            results.add(new QuizResultResponse.QuestionResult(
                    question.getId(),
                    question.getQuestionText(),
                    List.copyOf(question.getOptions()),
                    selected,
                    question.getCorrectAnswerIndex(),
                    correct,
                    question.getExplanation()
            ));
        }

        double percentage =
                (score * 100.0) / questions.size();

        return new QuizResultResponse(
                attempt.getId(),
                quizId,
                score,
                questions.size(),
                percentage,
                List.copyOf(results)
        );
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Quiz not found"
        );
    }
}
