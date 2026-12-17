package com.aistudymentor.backend;

import com.aistudymentor.backend.dto.quiz.QuizQuestionResponse;
import com.aistudymentor.backend.service.OpenAiQuizService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import java.util.List;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import com.aistudymentor.backend.entity.Document;
import com.aistudymentor.backend.repository.DocumentRepository;
import com.aistudymentor.backend.entity.Quiz;
import com.aistudymentor.backend.entity.QuizAttempt;
import com.aistudymentor.backend.entity.QuizAttemptStatus;
import com.aistudymentor.backend.repository.QuizRepository;
import com.aistudymentor.backend.repository.QuizAttemptRepository;
import com.aistudymentor.backend.repository.CourseRepository;
import com.aistudymentor.backend.entity.User;
import com.aistudymentor.backend.repository.UserRepository;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class QuizHistoryIntegrationTest {

    @MockitoBean
    private OpenAiQuizService openAiQuizService;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private QuizAttemptRepository quizAttemptRepository;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Cookie createAndLoginUser() throws Exception {
        String email = "history-" + UUID.randomUUID() + "@example.com";
        String password = "TestPassword123!";

        User user = new User();
        user.setFullName("History Student");
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        userRepository.save(user);

        MockHttpServletResponse response = mockMvc.perform(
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

        Cookie cookie = response.getCookie("access_token");

        if (cookie == null) {
            throw new IllegalStateException("Access token cookie missing");
        }

        return cookie;
    }

    private String createCourse(Cookie cookie) throws Exception {
        String response = mockMvc.perform(
                post("/api/courses")
                        .with(csrf())
                        .cookie(cookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "History Test Course",
                                  "description": "Quiz history integration test"
                                }
                                """)
        )
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return com.jayway.jsonpath.JsonPath.read(response, "$.id");
    }

    @Test
    void ownerCanViewEmptyQuizHistory() throws Exception {
        Cookie owner = createAndLoginUser();
        String courseId = createCourse(owner);

        mockMvc.perform(
                get("/api/courses/{courseId}/quiz-history", courseId)
                        .cookie(owner)
        )
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void anotherUserCannotViewQuizHistory() throws Exception {
        Cookie owner = createAndLoginUser();
        Cookie anotherUser = createAndLoginUser();

        String courseId = createCourse(owner);

        mockMvc.perform(
                get("/api/courses/{courseId}/quiz-history", courseId)
                        .cookie(anotherUser)
        )
                .andExpect(status().isNotFound());
    }

    @Test
    void completedNoteQuizAppearsInHistory() throws Exception {
        Cookie owner = createAndLoginUser();
        String courseId = createCourse(owner);

        String materialResponse = mockMvc.perform(
                post("/api/courses/{courseId}/materials", courseId)
                        .with(csrf())
                        .cookie(owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Java Notes",
                                  "content": "Java supports object-oriented programming."
                                }
                                """)
        )
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String materialId = com.jayway.jsonpath.JsonPath.read(
                materialResponse, "$.id"
        );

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
                        .cookie(owner)
        )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String quizId = com.jayway.jsonpath.JsonPath.read(
                quizResponse, "$.quizId"
        );

        String questionId = com.jayway.jsonpath.JsonPath.read(
                quizResponse, "$.questions[0].questionId"
        );

        mockMvc.perform(
                post("/api/quizzes/{quizId}/submit", quizId)
                        .with(csrf())
                        .cookie(owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "answers": [
                                    {
                                      "questionId": "%s",
                                      "selectedAnswerIndex": 0
                                    }
                                  ]
                                }
                                """.formatted(questionId))
        )
                .andExpect(status().isOk());

        mockMvc.perform(
                get("/api/courses/{courseId}/quiz-history", courseId)
                        .cookie(owner)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].quizId").value(quizId))
                .andExpect(jsonPath("$[0].score").value(1))
                .andExpect(jsonPath("$[0].totalQuestions").value(1))
                .andExpect(jsonPath("$[0].percentage").value(100.0))
                .andExpect(jsonPath("$[0].submittedAt").exists());
    }


    @Test
    void completedFinalQuizAppearsInHistory() throws Exception {
        Cookie owner = createAndLoginUser();
        String courseId = createCourse(owner);

        var course = courseRepository.findById(
                UUID.fromString(courseId)
        ).orElseThrow();

        Quiz quiz = new Quiz();
        quiz.setCourse(course);
        quiz.setTitle("Финален квиз - Java");
        quiz = quizRepository.save(quiz);

        QuizAttempt attempt = new QuizAttempt();
        attempt.setQuiz(quiz);
        attempt.setUser(course.getUser());
        attempt.setStatus(QuizAttemptStatus.COMPLETED);
        attempt.setScore(4);
        attempt.setTotalQuestions(5);
        attempt.setSubmittedAt(java.time.OffsetDateTime.now());
        quizAttemptRepository.save(attempt);

        mockMvc.perform(
                get("/api/courses/{courseId}/quiz-history", courseId)
                        .cookie(owner)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].quizId")
                        .value(quiz.getId().toString()))
                .andExpect(jsonPath("$[0].quizTitle")
                        .value("Финален квиз - Java"))
                .andExpect(jsonPath("$[0].score").value(4))
                .andExpect(jsonPath("$[0].totalQuestions").value(5))
                .andExpect(jsonPath("$[0].percentage").value(80.0));
    }


    @Test
    void completedPdfQuizAppearsInHistory() throws Exception {
        Cookie owner = createAndLoginUser();
        String courseId = createCourse(owner);

        var course = courseRepository.findById(
                UUID.fromString(courseId)
        ).orElseThrow();

        Document document = new Document();
        document.setCourse(course);
        document.setTitle("Java Basics PDF");
        document.setOriginalFilename("java-basics.pdf");
        document.setContentType("application/pdf");
        document = documentRepository.save(document);

        Quiz quiz = new Quiz();
        quiz.setDocument(document);
        quiz.setTitle("Java Basics PDF Quiz");
        quiz = quizRepository.save(quiz);

        QuizAttempt attempt = new QuizAttempt();
        attempt.setQuiz(quiz);
        attempt.setUser(course.getUser());
        attempt.setStatus(QuizAttemptStatus.COMPLETED);
        attempt.setScore(3);
        attempt.setTotalQuestions(5);
        attempt.setSubmittedAt(java.time.OffsetDateTime.now());
        quizAttemptRepository.save(attempt);

        mockMvc.perform(
                get("/api/courses/{courseId}/quiz-history", courseId)
                        .cookie(owner)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].quizId")
                        .value(quiz.getId().toString()))
                .andExpect(jsonPath("$[0].quizTitle")
                        .value("Java Basics PDF Quiz"))
                .andExpect(jsonPath("$[0].score").value(3))
                .andExpect(jsonPath("$[0].totalQuestions").value(5))
                .andExpect(jsonPath("$[0].percentage").value(60.0))
                .andExpect(jsonPath("$[0].submittedAt").exists());
    }

}
