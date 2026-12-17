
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

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CourseIntegrationTest {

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
                "student-one-" + UUID.randomUUID() + "@example.com";

        studentTwoEmail =
                "student-two-" + UUID.randomUUID() + "@example.com";

        createUser("Student One", studentOneEmail);
        createUser("Student Two", studentTwoEmail);
    }

    private void createUser(String fullName, String email) {
        User user = new User();

        user.setFullName(fullName);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));

        userRepository.save(user);
    }

    private String loginAndGetAccessToken(String email)
            throws Exception {

        MockHttpServletResponse response = mockMvc
                .perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "%s"
                                }
                                """.formatted(email, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(cookie().exists("access_token"))
                .andReturn()
                .getResponse();

        Cookie accessCookie = response.getCookie("access_token");

        assertNotNull(
                accessCookie,
                "Access token cookie must exist after login"
        );

        return accessCookie.getValue();
    }

    private void createCourse(
            String accessToken,
            String title,
            String description
    ) throws Exception {

        mockMvc.perform(post("/api/courses")
                        .with(csrf())
                        .cookie(new Cookie(
                                "access_token",
                                accessToken
                        ))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "%s",
                                  "description": "%s"
                                }
                                """.formatted(title, description)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value(title))
                .andExpect(jsonPath("$.description")
                        .value(description));
    }

    @Test
    void authenticatedStudentCanCreateCourse()
            throws Exception {

        String accessToken =
                loginAndGetAccessToken(studentOneEmail);

        String title = "Java Programming " + UUID.randomUUID();

        createCourse(
                accessToken,
                title,
                "Introduction to Java programming"
        );
    }

    @Test
    void authenticatedStudentCanListOwnCourses()
            throws Exception {

        String accessToken =
                loginAndGetAccessToken(studentOneEmail);

        String title = "Spring Boot " + UUID.randomUUID();

        createCourse(
                accessToken,
                title,
                "Backend development course"
        );

        mockMvc.perform(get("/api/courses")
                        .cookie(new Cookie(
                                "access_token",
                                accessToken
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title")
                        .value(org.hamcrest.Matchers.hasItem(title)));
    }

    @Test
    void studentCannotSeeAnotherStudentsCourses()
            throws Exception {

        String studentOneToken =
                loginAndGetAccessToken(studentOneEmail);

        String studentTwoToken =
                loginAndGetAccessToken(studentTwoEmail);

        String privateCourseTitle =
                "Private Course " + UUID.randomUUID();

        createCourse(
                studentOneToken,
                privateCourseTitle,
                "Only student one should see this course"
        );

        // Student One го гледа својот курс.
        mockMvc.perform(get("/api/courses")
                        .cookie(new Cookie(
                                "access_token",
                                studentOneToken
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title")
                        .value(org.hamcrest.Matchers.hasItem(
                                privateCourseTitle
                        )));

        // Student Two НЕ смее да го гледа курсот.
        mockMvc.perform(get("/api/courses")
                        .cookie(new Cookie(
                                "access_token",
                                studentTwoToken
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title")
                        .value(org.hamcrest.Matchers.not(
                                org.hamcrest.Matchers.hasItem(
                                        privateCourseTitle
                                )
                        )));
    }

    @Test
    void unauthenticatedStudentCannotListCourses()
            throws Exception {

        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unauthenticatedStudentCannotCreateCourse()
            throws Exception {

        mockMvc.perform(post("/api/courses")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Unauthorized Course",
                                  "description": "Should not be created"
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void creatingCourseWithoutCsrfShouldFail()
            throws Exception {

        String accessToken =
                loginAndGetAccessToken(studentOneEmail);

        mockMvc.perform(post("/api/courses")
                        .cookie(new Cookie(
                                "access_token",
                                accessToken
                        ))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "No CSRF Course",
                                  "description": "Should be rejected"
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void creatingCourseWithBlankTitleShouldFail()
            throws Exception {

        String accessToken =
                loginAndGetAccessToken(studentOneEmail);

        mockMvc.perform(post("/api/courses")
                        .with(csrf())
                        .cookie(new Cookie(
                                "access_token",
                                accessToken
                        ))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "",
                                  "description": "Invalid course"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Autowired
    private com.aistudymentor.backend.repository.CourseRepository courses;

    @Test
    void cannotEditAnotherStudentsCourseOrBypassCsrf() throws Exception {
        var owner = loginAndGetAccessToken(studentOneEmail);
        createCourse(owner, "Original", "Notes");
        var id = courses.findByUserId(userRepository.findByEmail(studentOneEmail).orElseThrow().getId())
                .getFirst().getId();
        var path = "/api/courses/" + id;
        var body = """
                {"title":"Revised"}
                """;
        var foreign = new Cookie("access_token", loginAndGetAccessToken(studentTwoEmail));
        var mine = new Cookie("access_token", owner);
        mockMvc.perform(put(path).cookie(foreign).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNotFound());
        mockMvc.perform(put(path).cookie(mine).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        assertEquals("Original", courses.findById(id).orElseThrow().getTitle());
        mockMvc.perform(put(path).cookie(mine).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Revised"));
    }

    @Test
    void duplicateRegistrationIsSafeConflict() throws Exception {
        mockMvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"fullName":"Test","email":"%s","password":"%s"}
                        """.formatted(studentOneEmail, PASSWORD)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.stackTrace").doesNotExist());
    }
}
