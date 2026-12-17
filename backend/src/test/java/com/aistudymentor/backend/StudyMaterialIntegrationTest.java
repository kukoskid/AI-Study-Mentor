
package com.aistudymentor.backend;

import com.aistudymentor.backend.entity.User;
import com.aistudymentor.backend.repository.UserRepository;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class StudyMaterialIntegrationTest {

    private static final String PASSWORD = "TestPassword123!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String studentOneEmail;
    private String studentTwoEmail;

    @BeforeEach
    void setUp() {

        studentOneEmail =
                "material-student-one-" + UUID.randomUUID()
                        + "@example.com";

        studentTwoEmail =
                "material-student-two-" + UUID.randomUUID()
                        + "@example.com";

        createUser("Material Student One", studentOneEmail);
        createUser("Material Student Two", studentTwoEmail);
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
                                          "title": "Java Course",
                                          "description": "Java learning materials"
                                        }
                                        """)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andReturn()
                .getResponse();

        return com.jayway.jsonpath.JsonPath
                .read(response.getContentAsString(), "$.id");
    }

    private void createMaterial(
            String accessToken,
            String courseId,
            String title
    ) throws Exception {

        mockMvc.perform(
                        post("/api/courses/{courseId}/materials", courseId)
                                .with(csrf())
                                .cookie(new Cookie(
                                        "access_token",
                                        accessToken
                                ))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "title": "%s",
                                          "content": "Study material content"
                                        }
                                        """.formatted(title))
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value(title))
                .andExpect(jsonPath("$.content")
                        .value("Study material content"));
    }

    @Test
    void studentCanCreateStudyMaterial()
            throws Exception {

        String token = login(studentOneEmail);
        String courseId = createCourse(token);

        createMaterial(
                token,
                courseId,
                "Introduction to Java"
        );
    }

    @Test
    void studentCanListOwnStudyMaterials()
            throws Exception {

        String token = login(studentOneEmail);
        String courseId = createCourse(token);

        String title = "OOP " + UUID.randomUUID();

        createMaterial(token, courseId, title);

        mockMvc.perform(
                        get("/api/courses/{courseId}/materials", courseId)
                                .cookie(new Cookie(
                                        "access_token",
                                        token
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title")
                        .value(hasItem(title)));
    }

    @Test
    void studentCannotReadAnotherStudentsMaterials()
            throws Exception {

        String studentOneToken = login(studentOneEmail);
        String studentTwoToken = login(studentTwoEmail);

        String courseId = createCourse(studentOneToken);

        createMaterial(
                studentOneToken,
                courseId,
                "Private Java Notes"
        );

        mockMvc.perform(
                        get("/api/courses/{courseId}/materials", courseId)
                                .cookie(new Cookie(
                                        "access_token",
                                        studentTwoToken
                                ))
                )
                .andExpect(status().isNotFound());
    }

    @Test
    void studentCannotAddMaterialToAnotherStudentsCourse()
            throws Exception {

        String studentOneToken = login(studentOneEmail);
        String studentTwoToken = login(studentTwoEmail);

        String courseId = createCourse(studentOneToken);

        mockMvc.perform(
                        post("/api/courses/{courseId}/materials", courseId)
                                .with(csrf())
                                .cookie(new Cookie(
                                        "access_token",
                                        studentTwoToken
                                ))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "title": "Unauthorized Material",
                                          "content": "Should not be saved"
                                        }
                                        """)
                )
                .andExpect(status().isNotFound());
    }

    @Test
    void unauthenticatedStudentCannotListMaterials()
            throws Exception {

        mockMvc.perform(
                        get("/api/courses/{courseId}/materials",
                                UUID.randomUUID())
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unauthenticatedStudentCannotCreateMaterial()
            throws Exception {

        mockMvc.perform(
                        post("/api/courses/{courseId}/materials",
                                UUID.randomUUID())
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "title": "Unauthorized",
                                          "content": "Unauthorized content"
                                        }
                                        """)
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    void creatingMaterialWithoutCsrfShouldFail()
            throws Exception {

        String token = login(studentOneEmail);
        String courseId = createCourse(token);

        mockMvc.perform(
                        post("/api/courses/{courseId}/materials", courseId)
                                .cookie(new Cookie(
                                        "access_token",
                                        token
                                ))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "title": "No CSRF",
                                          "content": "Should fail"
                                        }
                                        """)
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void creatingMaterialWithBlankTitleShouldFail()
            throws Exception {

        String token = login(studentOneEmail);
        String courseId = createCourse(token);

        mockMvc.perform(
                        post("/api/courses/{courseId}/materials", courseId)
                                .with(csrf())
                                .cookie(new Cookie(
                                        "access_token",
                                        token
                                ))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "title": "",
                                          "content": "Valid content"
                                        }
                                        """)
                )
                .andExpect(status().isBadRequest());
    }
}
