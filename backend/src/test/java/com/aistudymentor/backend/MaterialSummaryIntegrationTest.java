
package com.aistudymentor.backend;

import com.aistudymentor.backend.entity.User;
import com.aistudymentor.backend.repository.UserRepository;
import com.aistudymentor.backend.service.OpenAiService;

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

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class MaterialSummaryIntegrationTest {

    private static final String PASSWORD = "TestPassword123!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private OpenAiService openAiService;

    private String studentOneEmail;
    private String studentTwoEmail;

    @BeforeEach
    void setUp() {
        studentOneEmail =
                "summary-student-one-" + UUID.randomUUID()
                        + "@example.com";

        studentTwoEmail =
                "summary-student-two-" + UUID.randomUUID()
                        + "@example.com";

        createUser("Summary Student One", studentOneEmail);
        createUser("Summary Student Two", studentTwoEmail);
    }

    private void createUser(String fullName, String email) {
        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));

        userRepository.save(user);
    }

    private String login(String email) throws Exception {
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
        assertNotNull(cookie);

        return cookie.getValue();
    }

    private String createCourse(String accessToken)
            throws Exception {

        MockHttpServletResponse response = mockMvc.perform(
                        post("/api/courses")
                                .with(csrf())
                                .cookie(new Cookie(
                                        "access_token",
                                        accessToken
                                ))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "title": "AI Summary Course",
                                          "description": "Testing AI summaries"
                                        }
                                        """)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andReturn()
                .getResponse();

        return com.jayway.jsonpath.JsonPath.read(
                response.getContentAsString(),
                "$.id"
        );
    }

    private String createMaterial(
            String accessToken,
            String courseId
    ) throws Exception {

        MockHttpServletResponse response = mockMvc.perform(
                        post(
                                "/api/courses/{courseId}/materials",
                                courseId
                        )
                                .with(csrf())
                                .cookie(new Cookie(
                                        "access_token",
                                        accessToken
                                ))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "title": "Java Fundamentals",
                                          "content": "Java is an object-oriented programming language."
                                        }
                                        """)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andReturn()
                .getResponse();

        return com.jayway.jsonpath.JsonPath.read(
                response.getContentAsString(),
                "$.id"
        );
    }

    @Test
    void studentCanGenerateSummaryForOwnMaterial()
            throws Exception {

        String token = login(studentOneEmail);
        String courseId = createCourse(token);
        String materialId = createMaterial(token, courseId);

        when(openAiService.summarize(
                anyString(),
                anyString()
        )).thenReturn(
                "Java is an object-oriented programming language."
        );

        mockMvc.perform(
                        post(
                                "/api/courses/{courseId}/materials/{materialId}/summarize",
                                courseId,
                                materialId
                        )
                                .with(csrf())
                                .cookie(new Cookie(
                                        "access_token",
                                        token
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.materialId")
                        .value(materialId))
                .andExpect(jsonPath("$.courseId")
                        .value(courseId))
                .andExpect(jsonPath("$.title")
                        .value("Java Fundamentals"))
                .andExpect(jsonPath("$.summary")
                        .value(containsString(
                                "object-oriented programming"
                        )));

        verify(openAiService).summarize(
                "Java Fundamentals",
                "Java is an object-oriented programming language."
        );
    }

    @Test
    void studentCannotSummarizeAnotherStudentsMaterial()
            throws Exception {

        String ownerToken = login(studentOneEmail);
        String otherToken = login(studentTwoEmail);

        String courseId = createCourse(ownerToken);
        String materialId = createMaterial(
                ownerToken,
                courseId
        );

        mockMvc.perform(
                        post(
                                "/api/courses/{courseId}/materials/{materialId}/summarize",
                                courseId,
                                materialId
                        )
                                .with(csrf())
                                .cookie(new Cookie(
                                        "access_token",
                                        otherToken
                                ))
                )
                .andExpect(status().isNotFound());

        verify(openAiService, never()).summarize(
                anyString(),
                anyString()
        );
    }

    @Test
    void unauthenticatedStudentCannotGenerateSummary()
            throws Exception {

        mockMvc.perform(
                        post(
                                "/api/courses/{courseId}/materials/{materialId}/summarize",
                                UUID.randomUUID(),
                                UUID.randomUUID()
                        )
                                .with(csrf())
                )
                .andExpect(status().isUnauthorized());

        verify(openAiService, never()).summarize(
                anyString(),
                anyString()
        );
    }

    @Test
    void summaryRequestWithoutCsrfShouldFail()
            throws Exception {

        String token = login(studentOneEmail);
        String courseId = createCourse(token);
        String materialId = createMaterial(token, courseId);

        mockMvc.perform(
                        post(
                                "/api/courses/{courseId}/materials/{materialId}/summarize",
                                courseId,
                                materialId
                        )
                                .cookie(new Cookie(
                                        "access_token",
                                        token
                                ))
                )
                .andExpect(status().isForbidden());

        verify(openAiService, never()).summarize(
                anyString(),
                anyString()
        );
    }

    @Test
    void nonexistentMaterialShouldReturnNotFound()
            throws Exception {

        String token = login(studentOneEmail);
        String courseId = createCourse(token);

        mockMvc.perform(
                        post(
                                "/api/courses/{courseId}/materials/{materialId}/summarize",
                                courseId,
                                UUID.randomUUID()
                        )
                                .with(csrf())
                                .cookie(new Cookie(
                                        "access_token",
                                        token
                                ))
                )
                .andExpect(status().isNotFound());

        verify(openAiService, never()).summarize(
                anyString(),
                anyString()
        );
    }

    @Test
    void materialFromAnotherCourseShouldReturnNotFound()
            throws Exception {

        String token = login(studentOneEmail);

        String firstCourseId = createCourse(token);
        String secondCourseId = createCourse(token);

        String materialId = createMaterial(
                token,
                firstCourseId
        );

        mockMvc.perform(
                        post(
                                "/api/courses/{courseId}/materials/{materialId}/summarize",
                                secondCourseId,
                                materialId
                        )
                                .with(csrf())
                                .cookie(new Cookie(
                                        "access_token",
                                        token
                                ))
                )
                .andExpect(status().isNotFound());

        verify(openAiService, never()).summarize(
                anyString(),
                anyString()
        );
    }
}
