package com.aistudymentor.backend;

import com.aistudymentor.backend.dto.RagTutorResponse;
import com.aistudymentor.backend.entity.Course;
import com.aistudymentor.backend.entity.User;
import com.aistudymentor.backend.repository.ChatMessageRepository;
import com.aistudymentor.backend.repository.ChatSessionRepository;
import com.aistudymentor.backend.repository.CourseRepository;
import com.aistudymentor.backend.repository.UserRepository;
import com.aistudymentor.backend.service.RagTutorService;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ChatHistoryIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private ChatSessionRepository sessionRepository;

    @Autowired
    private ChatMessageRepository messageRepository;

    @MockitoBean
    private RagTutorService ragTutorService;

    private UUID studentOneId;
    private UUID studentTwoId;
    private UUID courseId;

    @BeforeEach
    void setUp() {

        User studentOne = new User();
        studentOne.setFullName("Chat Test Student One");
        studentOne.setEmail(
                "chat-one-" + UUID.randomUUID() + "@example.com"
        );
        studentOne.setPasswordHash("test-password-hash");

        User studentTwo = new User();
        studentTwo.setFullName("Chat Test Student Two");
        studentTwo.setEmail(
                "chat-two-" + UUID.randomUUID() + "@example.com"
        );
        studentTwo.setPasswordHash("test-password-hash");

        studentOne = userRepository.saveAndFlush(studentOne);
        studentTwo = userRepository.saveAndFlush(studentTwo);

        studentOneId = studentOne.getId();
        studentTwoId = studentTwo.getId();

        Course course = new Course();
        course.setUser(studentOne);
        course.setTitle("Chat History Test Course");
        course.setDescription("Integration testing");

        courseId = courseRepository.saveAndFlush(course).getId();
    }

    private String sessionsUrl() {
        return "/api/courses/" + courseId + "/tutor/sessions";
    }

    private UUID createSession() throws Exception {

        String response = mockMvc.perform(
                        post(sessionsUrl())
                                .with(user(studentOneId.toString()))
                                .with(csrf())
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return UUID.fromString(
                objectMapper.readTree(response)
                        .get("id")
                        .asText()
        );
    }

    @Test
    void studentCanCreateAndListSessions() throws Exception {

        UUID sessionId = createSession();

        mockMvc.perform(
                        get(sessionsUrl())
                                .with(user(studentOneId.toString()))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id")
                        .value(sessionId.toString()))
                .andExpect(jsonPath("$[0].title")
                        .value("Нов разговор"));
    }

    @Test
    void studentCanOpenSession() throws Exception {

        UUID sessionId = createSession();

        mockMvc.perform(
                        get(sessionsUrl() + "/" + sessionId)
                                .with(user(studentOneId.toString()))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.session.id")
                        .value(sessionId.toString()))
                .andExpect(jsonPath("$.messages.length()")
                        .value(0));
    }

    @Test
    void studentCanSendMessageAndHistoryIsSaved()
            throws Exception {

        UUID sessionId = createSession();
        UUID documentId = UUID.randomUUID();

        when(ragTutorService.ask(
                eq(studentOneId),
                eq(courseId),
                eq("What is normalization?"),
                anyList()
        )).thenReturn(
                new RagTutorResponse(
                        "Normalization reduces redundancy.",
                        List.of(
                                new RagTutorResponse.Source(
                                        documentId,
                                        "Database Systems.pdf",
                                        12,
                                        0.92
                                )
                        )
                )
        );

        mockMvc.perform(
                        post(
                                sessionsUrl()
                                        + "/"
                                        + sessionId
                                        + "/messages"
                        )
                                .with(user(studentOneId.toString()))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "question": "What is normalization?"
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role")
                        .value("ASSISTANT"))
                .andExpect(jsonPath("$.content")
                        .value("Normalization reduces redundancy."))
                .andExpect(jsonPath("$.sources.length()")
                        .value(1))
                .andExpect(jsonPath("$.sources[0].documentId")
                        .value(documentId.toString()));

        String history = mockMvc.perform(
                        get(sessionsUrl() + "/" + sessionId)
                                .with(user(studentOneId.toString()))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messages.length()")
                        .value(2))
                .andExpect(jsonPath("$.messages[0].role")
                        .value("USER"))
                .andExpect(jsonPath("$.messages[0].content")
                        .value("What is normalization?"))
                .andExpect(jsonPath("$.messages[1].role")
                        .value("ASSISTANT"))
                .andExpect(jsonPath("$.messages[1].content")
                        .value("Normalization reduces redundancy."))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode session = objectMapper.readTree(history)
                .get("session");

        assertEquals(
                "What is normalization?",
                session.get("title").asText()
        );

        verify(ragTutorService).ask(
                eq(studentOneId),
                eq(courseId),
                eq("What is normalization?"),
                anyList()
        );
    }

    @Test
    void studentCanDeleteSession() throws Exception {

        UUID sessionId = createSession();

        mockMvc.perform(
                        delete(sessionsUrl() + "/" + sessionId)
                                .with(user(studentOneId.toString()))
                                .with(csrf())
                )
                .andExpect(status().isNoContent());

        assertFalse(
                sessionRepository.existsById(sessionId)
        );

        mockMvc.perform(
                        get(sessionsUrl() + "/" + sessionId)
                                .with(user(studentOneId.toString()))
                )
                .andExpect(status().isNotFound());
    }

    @Test
    void anotherStudentCannotAccessPrivateSession()
            throws Exception {

        UUID sessionId = createSession();

        mockMvc.perform(
                        get(sessionsUrl() + "/" + sessionId)
                                .with(user(studentTwoId.toString()))
                )
                .andExpect(status().isNotFound());

        mockMvc.perform(
                        delete(sessionsUrl() + "/" + sessionId)
                                .with(user(studentTwoId.toString()))
                                .with(csrf())
                )
                .andExpect(status().isNotFound());

        mockMvc.perform(
                        post(
                                sessionsUrl()
                                        + "/"
                                        + sessionId
                                        + "/messages"
                        )
                                .with(user(studentTwoId.toString()))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "question": "Private question"
                                        }
                                        """)
                )
                .andExpect(status().isNotFound());

        assertTrue(
                sessionRepository.existsById(sessionId)
        );

        verifyNoInteractions(ragTutorService);
    }

    @Test
    void blankQuestionIsRejected() throws Exception {

        UUID sessionId = createSession();

        mockMvc.perform(
                        post(
                                sessionsUrl()
                                        + "/"
                                        + sessionId
                                        + "/messages"
                        )
                                .with(user(studentOneId.toString()))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "question": "   "
                                        }
                                        """)
                )
                .andExpect(status().isBadRequest());

        assertTrue(
                messageRepository
                        .findBySessionIdOrderByCreatedAtAscRoleDescIdAsc(
                                sessionId
                        )
                        .isEmpty()
        );

        verifyNoInteractions(ragTutorService);
    }

    @Test
    void unauthenticatedStudentCannotAccessSessions()
            throws Exception {

        mockMvc.perform(
                        get(sessionsUrl())
                )
                .andExpect(status().isUnauthorized());

        mockMvc.perform(
                        post(sessionsUrl())
                                .with(csrf())
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    void creatingSessionWithoutCsrfIsRejected()
            throws Exception {

        mockMvc.perform(
                        post(sessionsUrl())
                                .with(user(studentOneId.toString()))
                )
                .andExpect(status().isForbidden());
    }
}
