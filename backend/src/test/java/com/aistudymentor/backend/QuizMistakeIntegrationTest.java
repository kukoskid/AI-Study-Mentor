package com.aistudymentor.backend;

import com.aistudymentor.backend.dto.quiz.QuizQuestionResponse;
import com.aistudymentor.backend.entity.User;
import com.aistudymentor.backend.repository.UserRepository;
import com.aistudymentor.backend.repository.CourseRepository;
import com.aistudymentor.backend.repository.QuizRepository;
import com.aistudymentor.backend.repository.QuizAttemptRepository;

import com.aistudymentor.backend.service.OpenAiQuizService;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class QuizMistakeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;


    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private QuizAttemptRepository attemptRepository;

    @MockitoBean
    private OpenAiQuizService openAiQuizService;

    @Test
    void ownerCanViewIncorrectAnswer() throws Exception {
        String email = "mistake-" + UUID.randomUUID() + "@example.com";
        String password = "TestPassword123!";

        User user = new User();
        user.setFullName("Mistake Test Student");
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        userRepository.save(user);

        var loginResponse = mockMvc.perform(
                post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "%s"
                                }
                                """.formatted(email, password))
        )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse();

        Cookie cookie = loginResponse.getCookie("access_token");

        if (cookie == null) {
            throw new IllegalStateException("Access token cookie missing");
        }

        String courseResponse = mockMvc.perform(
                post("/api/courses")
                        .with(csrf())
                        .cookie(cookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Java Course",
                                  "description": "Mistake analysis test"
                                }
                                """)
        )
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String courseId = JsonPath.read(courseResponse, "$.id");

        String materialResponse = mockMvc.perform(
                post("/api/courses/{courseId}/materials", courseId)
                        .with(csrf())
                        .cookie(cookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Java Notes",
                                  "content": "Java is a programming language."
                                }
                                """)
        )
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String materialId = JsonPath.read(materialResponse, "$.id");

        when(openAiQuizService.generateQuiz(anyString(), anyString()))
                .thenReturn(List.of(
                        new QuizQuestionResponse(
                                "What is Java?",
                                List.of(
                                        "Programming language",
                                        "Database",
                                        "Browser",
                                        "Operating system"
                                ),
                                0,
                                "Java is a programming language."
                        )
                ));

        String quizResponse = mockMvc.perform(
                post(
                        "/api/courses/{courseId}/materials/{materialId}/quiz",
                        courseId,
                        materialId
                )
                        .with(csrf())
                        .cookie(cookie)
        )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String quizId = JsonPath.read(quizResponse, "$.quizId");
        String questionId = JsonPath.read(
                quizResponse, "$.questions[0].questionId"
        );

        String submissionResponse = mockMvc.perform(
                post("/api/quizzes/{quizId}/submit", quizId)
                        .with(csrf())
                        .cookie(cookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "answers": [
                                    {
                                      "questionId": "%s",
                                      "selectedAnswerIndex": 1
                                    }
                                  ]
                                }
                                """.formatted(questionId))
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(0))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String attemptId = JsonPath.read(
                submissionResponse, "$.attemptId"
        );

        mockMvc.perform(
                get("/api/quiz-attempts/{attemptId}/mistakes", attemptId)
                        .cookie(cookie)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuestions").value(1))
                .andExpect(jsonPath("$.correctAnswers").value(0))
                .andExpect(jsonPath("$.incorrectAnswers").value(1))
                .andExpect(jsonPath("$.mistakes.length()").value(1))
                .andExpect(jsonPath("$.mistakes[0].question")
                        .value("What is Java?"))
                .andExpect(jsonPath("$.mistakes[0].selectedAnswer")
                        .value("Database"))
                .andExpect(jsonPath("$.mistakes[0].correctAnswer")
                        .value("Programming language"))
                .andExpect(jsonPath("$.mistakes[0].explanation")
                        .value("Java is a programming language."));
    }

    @Test
    void anotherUserCannotViewMistakes() throws Exception {
        String password = "TestPassword123!";

        User owner = new User();
        owner.setFullName("Mistake Owner");
        owner.setEmail("mistake-owner-" + UUID.randomUUID() + "@example.com");
        owner.setPasswordHash(passwordEncoder.encode(password));
        owner = userRepository.save(owner);

        User anotherUser = new User();
        anotherUser.setFullName("Another Student");
        anotherUser.setEmail("mistake-other-" + UUID.randomUUID() + "@example.com");
        anotherUser.setPasswordHash(passwordEncoder.encode(password));
        userRepository.save(anotherUser);

        var loginResponse = mockMvc.perform(
                post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "%s"
                                }
                                """.formatted(anotherUser.getEmail(), password))
        )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse();

        Cookie otherCookie = loginResponse.getCookie("access_token");

        if (otherCookie == null) {
            throw new IllegalStateException("Access token cookie missing");
        }

        com.aistudymentor.backend.entity.Course course =
                new com.aistudymentor.backend.entity.Course();
        course.setUser(owner);
        course.setTitle("Private Course");

        course = courseRepository.save(course);

        com.aistudymentor.backend.entity.Quiz quiz =
                new com.aistudymentor.backend.entity.Quiz();
        quiz.setCourse(course);
        quiz.setTitle("Private Quiz");
        quiz = quizRepository.save(quiz);

        com.aistudymentor.backend.entity.QuizAttempt attempt =
                new com.aistudymentor.backend.entity.QuizAttempt();
        attempt.setQuiz(quiz);
        attempt.setUser(owner);
        attempt.setStatus(
                com.aistudymentor.backend.entity.QuizAttemptStatus.COMPLETED
        );
        attempt.setScore(0);
        attempt.setTotalQuestions(1);
        attempt.setSubmittedAt(java.time.OffsetDateTime.now());

        attempt = attemptRepository.save(attempt);

        mockMvc.perform(
                get("/api/quiz-attempts/{attemptId}/mistakes", attempt.getId())
                        .cookie(otherCookie)
        )
                .andExpect(status().isNotFound());
    }


    @Test
    void unauthenticatedUserCannotViewMistakes() throws Exception {
        mockMvc.perform(
                get("/api/quiz-attempts/{attemptId}/mistakes", UUID.randomUUID())
        )
                .andExpect(status().isUnauthorized());
    }


    @Test
    void unfinishedQuizCannotBeAnalyzed() throws Exception {
        String email = "unfinished-" + UUID.randomUUID() + "@example.com";
        String password = "TestPassword123!";

        User owner = new User();
        owner.setFullName("Unfinished Quiz Student");
        owner.setEmail(email);
        owner.setPasswordHash(passwordEncoder.encode(password));
        owner = userRepository.save(owner);

        var loginResponse = mockMvc.perform(
                post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "%s"
                                }
                                """.formatted(email, password))
        )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse();

        Cookie cookie = loginResponse.getCookie("access_token");

        if (cookie == null) {
            throw new IllegalStateException("Access token cookie missing");
        }

        com.aistudymentor.backend.entity.Course course =
                new com.aistudymentor.backend.entity.Course();
        course.setUser(owner);
        course.setTitle("Unfinished Quiz Course");
        course = courseRepository.save(course);

        com.aistudymentor.backend.entity.Quiz quiz =
                new com.aistudymentor.backend.entity.Quiz();
        quiz.setCourse(course);
        quiz.setTitle("Unfinished Quiz");
        quiz = quizRepository.save(quiz);

        com.aistudymentor.backend.entity.QuizAttempt attempt =
                new com.aistudymentor.backend.entity.QuizAttempt();
        attempt.setQuiz(quiz);
        attempt.setUser(owner);
        attempt.setStatus(
                com.aistudymentor.backend.entity.QuizAttemptStatus.IN_PROGRESS
        );
        attempt.setScore(null);
        attempt.setTotalQuestions(null);
        attempt = attemptRepository.save(attempt);

        mockMvc.perform(
                get("/api/quiz-attempts/{attemptId}/mistakes", attempt.getId())
                        .cookie(cookie)
        )
                .andExpect(status().isBadRequest());
    }


    @Test
    void perfectQuizHasNoMistakes() throws Exception {
        String email = "perfect-" + UUID.randomUUID() + "@example.com";
        String password = "TestPassword123!";

        User owner = new User();
        owner.setFullName("Perfect Quiz Student");
        owner.setEmail(email);
        owner.setPasswordHash(passwordEncoder.encode(password));
        owner = userRepository.save(owner);

        var loginResponse = mockMvc.perform(
                post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "%s"
                                }
                                """.formatted(email, password))
        )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse();

        Cookie cookie = loginResponse.getCookie("access_token");

        if (cookie == null) {
            throw new IllegalStateException("Access token cookie missing");
        }

        com.aistudymentor.backend.entity.Course course =
                new com.aistudymentor.backend.entity.Course();
        course.setUser(owner);
        course.setTitle("Perfect Quiz Course");
        course = courseRepository.save(course);

        com.aistudymentor.backend.entity.Quiz quiz =
                new com.aistudymentor.backend.entity.Quiz();
        quiz.setCourse(course);
        quiz.setTitle("Perfect Quiz");
        quiz = quizRepository.save(quiz);

        com.aistudymentor.backend.entity.QuizAttempt attempt =
                new com.aistudymentor.backend.entity.QuizAttempt();
        attempt.setQuiz(quiz);
        attempt.setUser(owner);
        attempt.setStatus(
                com.aistudymentor.backend.entity.QuizAttemptStatus.COMPLETED
        );
        attempt.setScore(1);
        attempt.setTotalQuestions(1);
        attempt.setSubmittedAt(java.time.OffsetDateTime.now());
        attempt = attemptRepository.save(attempt);

        mockMvc.perform(
                get("/api/quiz-attempts/{attemptId}/mistakes", attempt.getId())
                        .cookie(cookie)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuestions").value(1))
                .andExpect(jsonPath("$.correctAnswers").value(1))
                .andExpect(jsonPath("$.incorrectAnswers").value(0))
                .andExpect(jsonPath("$.mistakes").isEmpty());
    }

}
