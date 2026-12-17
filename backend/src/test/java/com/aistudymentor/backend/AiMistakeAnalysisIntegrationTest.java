package com.aistudymentor.backend;

import com.aistudymentor.backend.dto.quiz.AiMistakeAnalysisResponse;
import com.aistudymentor.backend.dto.quiz.QuizMistakeResponse;
import com.aistudymentor.backend.entity.Course;
import com.aistudymentor.backend.entity.Quiz;
import com.aistudymentor.backend.entity.QuizAttempt;
import com.aistudymentor.backend.entity.QuizAttemptStatus;
import com.aistudymentor.backend.entity.User;
import com.aistudymentor.backend.repository.CourseRepository;
import com.aistudymentor.backend.repository.QuizAiAnalysisRepository;
import com.aistudymentor.backend.repository.QuizAttemptRepository;
import com.aistudymentor.backend.repository.QuizRepository;
import com.aistudymentor.backend.repository.UserRepository;
import com.aistudymentor.backend.service.AiMistakeAnalysisService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AiMistakeAnalysisIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private QuizAttemptRepository attemptRepository;

    @Autowired
    private QuizAiAnalysisRepository analysisRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private AiMistakeAnalysisService aiMistakeAnalysisService;

    private User createUser() {
        User user = new User();
        user.setFullName("AI Analysis Student");
        user.setEmail("analysis-" + UUID.randomUUID() + "@example.com");
        user.setPasswordHash(
                passwordEncoder.encode("TestPassword123!")
        );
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

    private QuizAttempt createAttempt(
            User owner,
            QuizAttemptStatus status,
            Integer score
    ) {
        Course course = new Course();
        course.setUser(owner);
        course.setTitle("AI Analysis Course");
        course = courseRepository.save(course);

        Quiz quiz = new Quiz();
        quiz.setCourse(course);
        quiz.setTitle("AI Analysis Quiz");
        quiz = quizRepository.save(quiz);

        QuizAttempt attempt = new QuizAttempt();
        attempt.setQuiz(quiz);
        attempt.setUser(owner);
        attempt.setStatus(status);

        if (status == QuizAttemptStatus.COMPLETED) {
            attempt.setScore(score);
            attempt.setTotalQuestions(1);
            attempt.setSubmittedAt(OffsetDateTime.now());
        } else {
            attempt.setScore(null);
            attempt.setTotalQuestions(null);
        }

        return attemptRepository.save(attempt);
    }

    @Test
    void ownerCanRequestAnalysis() throws Exception {
        User owner = createUser();
        Cookie cookie = login(owner);
        QuizAttempt attempt = createAttempt(
                owner, QuizAttemptStatus.COMPLETED, 0
        );

        when(aiMistakeAnalysisService.analyze(any(QuizMistakeResponse.class)))
                .thenAnswer(invocation -> {
                    QuizMistakeResponse mistakes =
                            invocation.getArgument(0);

                    return new AiMistakeAnalysisResponse(
                            mistakes.attemptId(),
                            "Review Java fundamentals.",
                            List.of(
                                    new AiMistakeAnalysisResponse.WeakConcept(
                                            "Java fundamentals",
                                            "The student needs more practice.",
                                            "HIGH"
                                    )
                            ),
                            List.of("Review Java basics.")
                    );
                });

        mockMvc.perform(
                post("/api/quiz-attempts/{attemptId}/analysis",
                        attempt.getId())
                        .with(csrf())
                        .cookie(cookie)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attemptId")
                        .value(attempt.getId().toString()))
                .andExpect(jsonPath("$.summary")
                        .value("Review Java fundamentals."))
                .andExpect(jsonPath("$.weakConcepts[0].priority")
                        .value("HIGH"))
                .andExpect(jsonPath("$.recommendations[0]")
                        .value("Review Java basics."));

        verify(aiMistakeAnalysisService)
                .analyze(any(QuizMistakeResponse.class));
    }

    @Test
    void anotherUserCannotAnalyzePrivateQuiz() throws Exception {
        User owner = createUser();
        User other = createUser();
        QuizAttempt attempt = createAttempt(
                owner, QuizAttemptStatus.COMPLETED, 0
        );

        mockMvc.perform(
                post("/api/quiz-attempts/{attemptId}/analysis",
                        attempt.getId())
                        .with(csrf())
                        .cookie(login(other))
        )
                .andExpect(status().isNotFound());

        verify(aiMistakeAnalysisService, never())
                .analyze(any(QuizMistakeResponse.class));
    }

    @Test
    void unauthenticatedUserCannotRequestAnalysis()
            throws Exception {

        mockMvc.perform(
                post("/api/quiz-attempts/{attemptId}/analysis",
                        UUID.randomUUID())
                        .with(csrf())
        )
                .andExpect(status().isUnauthorized());

        verify(aiMistakeAnalysisService, never())
                .analyze(any(QuizMistakeResponse.class));
    }

    @Test
    void unfinishedQuizCannotBeAnalyzed() throws Exception {
        User owner = createUser();
        QuizAttempt attempt = createAttempt(
                owner, QuizAttemptStatus.IN_PROGRESS, null
        );

        mockMvc.perform(
                post("/api/quiz-attempts/{attemptId}/analysis",
                        attempt.getId())
                        .with(csrf())
                        .cookie(login(owner))
        )
                .andExpect(status().isBadRequest());

        verify(aiMistakeAnalysisService, never())
                .analyze(any(QuizMistakeResponse.class));
    }

    @Test
    void perfectQuizCanRequestAnalysis() throws Exception {
        User owner = createUser();
        QuizAttempt attempt = createAttempt(
                owner, QuizAttemptStatus.COMPLETED, 1
        );

        when(aiMistakeAnalysisService.analyze(any(QuizMistakeResponse.class)))
                .thenAnswer(invocation -> {
                    QuizMistakeResponse mistakes =
                            invocation.getArgument(0);

                    return new AiMistakeAnalysisResponse(
                            mistakes.attemptId(),
                            "No incorrect answers were found.",
                            List.of(),
                            List.of()
                    );
                });

        mockMvc.perform(
                post("/api/quiz-attempts/{attemptId}/analysis",
                        attempt.getId())
                        .with(csrf())
                        .cookie(login(owner))
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weakConcepts").isEmpty())
                .andExpect(jsonPath("$.recommendations").isEmpty());
    }

    @Test
    void savedAnalysisIsReusedWithoutCallingAiAgain() throws Exception {
        User owner = createUser();
        Cookie cookie = login(owner);

        QuizAttempt attempt = createAttempt(
                owner, QuizAttemptStatus.COMPLETED, 0
        );

        when(aiMistakeAnalysisService.analyze(any(QuizMistakeResponse.class)))
                .thenReturn(new AiMistakeAnalysisResponse(
                        attempt.getId(),
                        "Saved study analysis.",
                        List.of(
                                new AiMistakeAnalysisResponse.WeakConcept(
                                        "Java",
                                        "More practice is needed.",
                                        "HIGH"
                                )
                        ),
                        List.of("Review Java concepts.")
                ));

        for (int i = 0; i < 2; i++) {
            mockMvc.perform(
                    post("/api/quiz-attempts/{attemptId}/analysis",
                            attempt.getId())
                            .with(csrf())
                            .cookie(cookie)
            )
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.summary")
                            .value("Saved study analysis."))
                    .andExpect(jsonPath("$.weakConcepts[0].concept")
                            .value("Java"))
                    .andExpect(jsonPath("$.recommendations[0]")
                            .value("Review Java concepts."));
        }

        org.junit.jupiter.api.Assertions.assertTrue(
                analysisRepository.findByAttemptId(attempt.getId())
                        .isPresent()
        );

        verify(aiMistakeAnalysisService, times(1))
                .analyze(any(QuizMistakeResponse.class));
    }

}
