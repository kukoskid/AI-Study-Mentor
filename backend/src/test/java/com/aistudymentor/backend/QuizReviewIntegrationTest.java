package com.aistudymentor.backend;

import com.aistudymentor.backend.entity.*;
import com.aistudymentor.backend.repository.*;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class QuizReviewIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private CourseRepository courseRepository;
    @Autowired private QuizRepository quizRepository;
    @Autowired private QuizAttemptRepository attemptRepository;
    @Autowired private QuizAnswerRepository answerRepository;
    @Autowired private QuestionRepository questionRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private User createUser() {
        User user = new User();
        user.setFullName("Review Student");
        user.setEmail("review-" + UUID.randomUUID() + "@example.com");
        user.setPasswordHash(passwordEncoder.encode("TestPassword123!"));
        return userRepository.save(user);
    }

    private Cookie login(User user) throws Exception {
        var response = mockMvc.perform(
                post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "TestPassword123!"
                                }
                                """.formatted(user.getEmail()))
        ).andExpect(status().isOk())
         .andReturn()
         .getResponse();

        Cookie cookie = response.getCookie("access_token");

        if (cookie == null) {
            throw new IllegalStateException("Access token cookie missing");
        }

        return cookie;
    }

    private QuizAttempt createAttempt(
            User owner,
            QuizAttemptStatus status
    ) {
        Course course = new Course();
        course.setUser(owner);
        course.setTitle("Review Course");
        course = courseRepository.save(course);

        Quiz quiz = new Quiz();
        quiz.setCourse(course);
        quiz.setTitle("Review Quiz");
        quiz = quizRepository.save(quiz);

        QuizAttempt attempt = new QuizAttempt();
        attempt.setQuiz(quiz);
        attempt.setUser(owner);
        attempt.setStatus(status);

        if (status == QuizAttemptStatus.COMPLETED) {
            attempt.setScore(0);
            attempt.setTotalQuestions(1);
            attempt.setSubmittedAt(OffsetDateTime.now());
        }

        return attemptRepository.save(attempt);
    }

    @Test
    void ownerCanReviewCompletedQuiz() throws Exception {
        User owner = createUser();
        QuizAttempt attempt = createAttempt(
                owner, QuizAttemptStatus.COMPLETED
        );

        Question question = new Question();
        question.setQuiz(attempt.getQuiz());
        question.setQuestionIndex(0);
        question.setQuestionText("What is Java?");
        question.setOptions(List.of(
                "Programming language",
                "Database",
                "Operating system",
                "Web browser"
        ));
        question.setCorrectAnswerIndex(0);
        question.setExplanation("Java is a programming language.");
        question = questionRepository.save(question);

        QuizAnswer answer = new QuizAnswer();
        answer.setAttempt(attempt);
        answer.setQuiz(attempt.getQuiz());
        answer.setQuestion(question);
        answer.setSelectedAnswerIndex(1);
        answer.setCorrect(false);
        answerRepository.save(answer);

        mockMvc.perform(
                get("/api/quiz-attempts/{attemptId}/review",
                        attempt.getId())
                        .cookie(login(owner))
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quizTitle")
                        .value("Review Quiz"))
                .andExpect(jsonPath("$.questions[0].question")
                        .value("What is Java?"))
                .andExpect(jsonPath("$.questions[0].selectedAnswerIndex")
                        .value(1))
                .andExpect(jsonPath("$.questions[0].correctAnswerIndex")
                        .value(0))
                .andExpect(jsonPath("$.questions[0].correct")
                        .value(false))
                .andExpect(jsonPath("$.questions[0].explanation")
                        .value("Java is a programming language."));
    }

    @Test
    void anotherUserCannotReviewPrivateQuiz() throws Exception {
        User owner = createUser();
        User other = createUser();

        QuizAttempt attempt = createAttempt(
                owner, QuizAttemptStatus.COMPLETED
        );

        mockMvc.perform(
                get("/api/quiz-attempts/{attemptId}/review",
                        attempt.getId())
                        .cookie(login(other))
        )
                .andExpect(status().isNotFound());
    }

    @Test
    void unfinishedQuizCannotBeReviewed() throws Exception {
        User owner = createUser();

        QuizAttempt attempt = createAttempt(
                owner, QuizAttemptStatus.IN_PROGRESS
        );

        mockMvc.perform(
                get("/api/quiz-attempts/{attemptId}/review",
                        attempt.getId())
                        .cookie(login(owner))
        )
                .andExpect(status().isBadRequest());
    }

    @Test
    void unauthenticatedUserCannotReviewQuiz() throws Exception {
        mockMvc.perform(
                get("/api/quiz-attempts/{attemptId}/review",
                        UUID.randomUUID())
        )
                .andExpect(status().isUnauthorized());
    }
}
