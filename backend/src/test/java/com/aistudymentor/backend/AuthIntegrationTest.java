
package com.aistudymentor.backend;

import com.aistudymentor.backend.entity.User;
import com.aistudymentor.backend.repository.UserRepository;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String email;

    @BeforeEach
    void setUp() {
        email = "test-" + UUID.randomUUID() + "@example.com";

        User user = new User();
        user.setFullName("Test Student");
        user.setEmail(email);
        user.setPasswordHash(
                passwordEncoder.encode("TestPassword123!")
        );

        userRepository.save(user);
    }

    private MockHttpServletResponse login() throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "TestPassword123!"
                                }
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse();
    }

    private String cookieValue(
            MockHttpServletResponse response,
            String name
    ) {
        Cookie cookie = response.getCookie(name);

        if (cookie == null) {
            throw new AssertionError("Missing cookie: " + name);
        }

        return cookie.getValue();
    }

    @Test
    void loginWithCorrectPasswordShouldSucceed() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "TestPassword123!"
                                }
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andExpect(cookie().exists("access_token"))
                .andExpect(cookie().exists("refresh_token"));
    }

    @Test
    void loginWithWrongPasswordShouldFail() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "email": "%s",
                              "password": "WrongPassword!"
                            }
                            """.formatted(email)))
                .andDo(org.springframework.test.web.servlet.result.MockMvcResultHandlers.print())
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meWithoutAuthenticationShouldFail() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void meWithValidAccessTokenShouldSucceed() throws Exception {
        MockHttpServletResponse response = login();

        String accessToken = cookieValue(
                response,
                "access_token"
        );

        mockMvc.perform(get("/api/auth/me")
                        .cookie(new Cookie("access_token", accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));
    }

    @Test
    void refreshShouldRotateTokens() throws Exception {
        MockHttpServletResponse loginResponse = login();

        String oldRefreshToken = cookieValue(
                loginResponse,
                "refresh_token"
        );

        MockHttpServletResponse refreshResponse = mockMvc
                .perform(post("/api/auth/refresh")
                        .with(csrf())
                        .cookie(new Cookie(
                                "refresh_token",
                                oldRefreshToken
                        )))
                .andExpect(status().isOk())
                .andExpect(cookie().exists("access_token"))
                .andExpect(cookie().exists("refresh_token"))
                .andReturn()
                .getResponse();

        String newRefreshToken = cookieValue(
                refreshResponse,
                "refresh_token"
        );

        org.junit.jupiter.api.Assertions.assertNotEquals(
                oldRefreshToken,
                newRefreshToken
        );

        // Стариот refresh token не смее повторно да се искористи.
        mockMvc.perform(post("/api/auth/refresh")
                        .with(csrf())
                        .cookie(new Cookie(
                                "refresh_token",
                                oldRefreshToken
                        )))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutShouldRevokeRefreshToken() throws Exception {
        MockHttpServletResponse loginResponse = login();

        String refreshToken = cookieValue(
                loginResponse,
                "refresh_token"
        );

        mockMvc.perform(post("/api/auth/logout")
                        .with(csrf())
                        .cookie(new Cookie(
                                "refresh_token",
                                refreshToken
                        )))
                .andExpect(status().isOk())
                .andExpect(cookie().maxAge("access_token", 0))
                .andExpect(cookie().maxAge("refresh_token", 0));

        // По logout, стариот refresh token мора да биде одбиен.
        mockMvc.perform(post("/api/auth/refresh")
                        .with(csrf())
                        .cookie(new Cookie(
                                "refresh_token",
                                refreshToken
                        )))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void postWithoutCsrfShouldFail() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "TestPassword123!"
                                }
                                """.formatted(email)))
                .andExpect(status().isForbidden());
    }
}
