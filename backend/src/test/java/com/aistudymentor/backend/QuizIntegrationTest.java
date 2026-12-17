
package com.aistudymentor.backend;

import com.aistudymentor.backend.dto.quiz.QuizQuestionResponse;
import com.aistudymentor.backend.entity.User;
import com.aistudymentor.backend.repository.UserRepository;
import com.aistudymentor.backend.service.OpenAiQuizService;


import com.aistudymentor.backend.entity.Document;
import com.aistudymentor.backend.entity.DocumentChunk;
import com.aistudymentor.backend.repository.CourseRepository;
import com.aistudymentor.backend.repository.DocumentRepository;
import com.aistudymentor.backend.repository.DocumentChunkRepository;
import com.aistudymentor.backend.repository.QuestionRepository;
import com.aistudymentor.backend.service.QuizService;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class QuizIntegrationTest {

    private static final String PASSWORD = "TestPassword123!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private OpenAiQuizService openAiQuizService;


    @Autowired private CourseRepository courseRepository;
    @Autowired private DocumentRepository documentRepository;
    @Autowired private DocumentChunkRepository documentChunkRepository;
    @Autowired private QuestionRepository questionRepository;
    @Autowired private QuizService quizService;

    private String firstEmail;
    private String secondEmail;

    @BeforeEach
    void setUp() {
        firstEmail = "quiz-one-" + UUID.randomUUID() + "@example.com";
        secondEmail = "quiz-two-" + UUID.randomUUID() + "@example.com";

        createUser("Quiz Student One", firstEmail);
        createUser("Quiz Student Two", secondEmail);
    }

    private void createUser(String name, String email) {
        User user = new User();
        user.setFullName(name);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        userRepository.save(user);
    }

    private Cookie login(String email) throws Exception {
        MockHttpServletResponse response = mockMvc.perform(
                        post("/api/auth/login")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "email": "%s",
                                          "password": "%s"
                                        }
                                        """.formatted(email, PASSWORD))
                )
                .andExpect(status().isOk())
                .andExpect(cookie().exists("access_token"))
                .andReturn()
                .getResponse();

        Cookie cookie = response.getCookie("access_token");

        if (cookie == null) {
            throw new IllegalStateException(
                    "Access token cookie is missing"
            );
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
                                          "title": "Java Course",
                                          "description": "Java fundamentals"
                                        }
                                        """)
                )
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return com.jayway.jsonpath.JsonPath.read(response, "$.id");
    }

    private String createMaterial(
            Cookie cookie,
            String courseId
    ) throws Exception {
        String response = mockMvc.perform(
                        post("/api/courses/{courseId}/materials", courseId)
                                .with(csrf())
                                .cookie(cookie)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "title": "Java Fundamentals",
                                          "content": "Java supports object-oriented programming."
                                        }
                                        """)
                )
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return com.jayway.jsonpath.JsonPath.read(response, "$.id");
    }

    private List<QuizQuestionResponse> sampleQuestions() {
        return List.of(
                new QuizQuestionResponse(
                        "What is Java?",
                        List.of(
                                "A programming language",
                                "A database",
                                "An operating system",
                                "A browser"
                        ),
                        0,
                        "Java is a programming language."
                ),
                new QuizQuestionResponse(
                        "What is encapsulation?",
                        List.of(
                                "Data hiding",
                                "Compilation",
                                "Networking",
                                "Deployment"
                        ),
                        0,
                        "Encapsulation protects internal state."
                ),
                new QuizQuestionResponse(
                        "What is inheritance?",
                        List.of(
                                "Code reuse through class relationships",
                                "Deleting objects",
                                "Creating SQL tables",
                                "Encrypting files"
                        ),
                        0,
                        "Inheritance allows classes to reuse behavior."
                ),
                new QuizQuestionResponse(
                        "What is polymorphism?",
                        List.of(
                                "Multiple forms of behavior",
                                "File compression",
                                "Database indexing",
                                "Memory deletion"
                        ),
                        0,
                        "Polymorphism supports different implementations."
                ),
                new QuizQuestionResponse(
                        "What does JVM stand for?",
                        List.of(
                                "Java Virtual Machine",
                                "Java Visual Model",
                                "Java Variable Manager",
                                "Java Version Module"
                        ),
                        0,
                        "JVM means Java Virtual Machine."
                )
        );
    }

    @Test
    void ownerCanGenerateQuiz() throws Exception {
        Cookie owner = login(firstEmail);
        String courseId = createCourse(owner);
        String materialId = createMaterial(owner, courseId);

        when(openAiQuizService.generateQuiz(
                anyString(),
                anyString()
        )).thenReturn(sampleQuestions());

        mockMvc.perform(
                        post(
                                "/api/courses/{courseId}/materials/{materialId}/quiz",
                                courseId,
                                materialId
                        )
                                .with(csrf())
                                .cookie(owner)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.materialId").value(materialId))
                .andExpect(jsonPath("$.courseId").value(courseId))
                .andExpect(jsonPath("$.title").value("Java Fundamentals"))
                .andExpect(jsonPath("$.questions.length()").value(5))
                .andExpect(jsonPath("$.questions[0].question")
                        .value("What is Java?"))
                .andExpect(jsonPath("$.questions[0].correctAnswerIndex")
                        .doesNotExist());

        verify(openAiQuizService).generateQuiz(
                "Java Fundamentals",
                "Java supports object-oriented programming."
        );
    }

    @Test
    void otherStudentCannotGenerateQuiz() throws Exception {
        Cookie owner = login(firstEmail);
        Cookie otherStudent = login(secondEmail);

        String courseId = createCourse(owner);
        String materialId = createMaterial(owner, courseId);

        mockMvc.perform(
                        post(
                                "/api/courses/{courseId}/materials/{materialId}/quiz",
                                courseId,
                                materialId
                        )
                                .with(csrf())
                                .cookie(otherStudent)
                )
                .andExpect(status().isNotFound());

        verifyNoInteractions(openAiQuizService);
    }

    @Test
    void unauthenticatedRequestReturns401() throws Exception {
        mockMvc.perform(
                        post(
                                "/api/courses/{courseId}/materials/{materialId}/quiz",
                                UUID.randomUUID(),
                                UUID.randomUUID()
                        )
                                .with(csrf())
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(openAiQuizService);
    }

    @Test
    void requestWithoutCsrfReturns403() throws Exception {
        Cookie owner = login(firstEmail);
        String courseId = createCourse(owner);
        String materialId = createMaterial(owner, courseId);

        mockMvc.perform(
                        post(
                                "/api/courses/{courseId}/materials/{materialId}/quiz",
                                courseId,
                                materialId
                        )
                                .cookie(owner)
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(openAiQuizService);
    }

    @Test
    void nonexistentMaterialReturns404() throws Exception {
        Cookie owner = login(firstEmail);
        String courseId = createCourse(owner);

        mockMvc.perform(
                        post(
                                "/api/courses/{courseId}/materials/{materialId}/quiz",
                                courseId,
                                UUID.randomUUID()
                        )
                                .with(csrf())
                                .cookie(owner)
                )
                .andExpect(status().isNotFound());

        verifyNoInteractions(openAiQuizService);
    }

    @Test
    void materialFromDifferentCourseReturns404() throws Exception {
        Cookie owner = login(firstEmail);

        String firstCourse = createCourse(owner);
        String secondCourse = createCourse(owner);
        String materialId = createMaterial(owner, firstCourse);

        mockMvc.perform(
                        post(
                                "/api/courses/{courseId}/materials/{materialId}/quiz",
                                secondCourse,
                                materialId
                        )
                                .with(csrf())
                                .cookie(owner)
                )
                .andExpect(status().isNotFound());

        verifyNoInteractions(openAiQuizService);
    }

    @Test
    void topicQuizPersistsQuestionsInPostgres() throws Exception {
        Cookie owner = login(firstEmail);
        String courseId = createCourse(owner);

        UUID courseUuid = UUID.fromString(courseId);
        var course = courseRepository.findById(courseUuid)
                .orElseThrow();

        Document document = new Document();
        document.setCourse(course);
        document.setTitle("Java OOP");
        document.setOriginalFilename("java-oop.pdf");
        document.setContentType("application/pdf");
        document = documentRepository.save(document);

        DocumentChunk chunk = new DocumentChunk();
        chunk.setDocument(document);
        chunk.setChunkIndex(0);
        chunk.setPageNumber(1);
        chunk.setContent(
                "Наследување во Java овозможува повторна употреба на код."
        );
        documentChunkRepository.save(chunk);

        String topic = "Наследување";

        var generatedQuestions = List.of(
                new QuizQuestionResponse(
                        "Што е наследување?",
                        List.of(
                                "Повторна употреба на код",
                                "Бришење класи",
                                "SQL табела",
                                "Енкрипција"
                        ),
                        0,
                        "Класите можат да наследуваат од други класи.",
                        topic
                )
        );

        when(openAiQuizService.generateTopicQuiz(
                anyString(),
                anyString(),
                eq(topic)
        )).thenReturn(generatedQuestions);

        var response = quizService.generateTopicQuiz(
                course.getUser().getId(),
                courseUuid,
                topic
        );

        org.junit.jupiter.api.Assertions.assertEquals(
                courseUuid,
                response.courseId()
        );

        var savedQuestions = questionRepository
                .findByQuizIdOrderByQuestionIndexAsc(response.quizId());

        org.junit.jupiter.api.Assertions.assertEquals(
                1,
                savedQuestions.size()
        );

        org.junit.jupiter.api.Assertions.assertEquals(
                topic,
                savedQuestions.get(0).getTopicName()
        );

        org.junit.jupiter.api.Assertions.assertEquals(
                "Што е наследување?",
                savedQuestions.get(0).getQuestionText()
        );

        verify(openAiQuizService).generateTopicQuiz(
                anyString(),
                contains(topic),
                eq(topic)
        );
    }


    @Test
    void studentCannotGenerateTopicQuizForAnotherUsersCourse()
            throws Exception {

        Cookie owner = login(firstEmail);
        String courseId = createCourse(owner);

        Cookie otherStudent = login(secondEmail);

        User otherUser = userRepository
                .findByEmail(secondEmail)
                .orElseThrow();

        org.springframework.web.server.ResponseStatusException exception =
                org.junit.jupiter.api.Assertions.assertThrows(
                        org.springframework.web.server.ResponseStatusException.class,
                        () -> quizService.generateTopicQuiz(
                                otherUser.getId(),
                                UUID.fromString(courseId),
                                "Наследување"
                        )
                );

        org.junit.jupiter.api.Assertions.assertEquals(
                org.springframework.http.HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        verify(openAiQuizService, never()).generateTopicQuiz(
                anyString(),
                anyString(),
                anyString()
        );
    }

}
