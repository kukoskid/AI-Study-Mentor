
package com.aistudymentor.backend;

import com.aistudymentor.backend.entity.User;
import com.aistudymentor.backend.repository.UserRepository;

import jakarta.servlet.http.Cookie;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PdfUploadIntegrationTest {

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
                "pdf-student-one-" + UUID.randomUUID() + "@example.com";

        studentTwoEmail =
                "pdf-student-two-" + UUID.randomUUID() + "@example.com";

        createUser("PDF Student One", studentOneEmail);
        createUser("PDF Student Two", studentTwoEmail);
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

        Cookie accessCookie = response.getCookie("access_token");

        assertNotNull(accessCookie);

        return accessCookie.getValue();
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
                                          "title": "PDF Testing Course",
                                          "description": "PDF integration tests"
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

    private byte[] createValidPdf(String text)
            throws IOException {

        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output =
                     new ByteArrayOutputStream()) {

            PDPage page = new PDPage();
            document.addPage(page);

            try (PDPageContentStream contentStream =
                         new PDPageContentStream(document, page)) {

                contentStream.beginText();

                contentStream.setFont(
                        new PDType1Font(
                                Standard14Fonts.FontName.HELVETICA
                        ),
                        12
                );

                contentStream.newLineAtOffset(50, 700);
                contentStream.showText(text);
                contentStream.endText();
            }

            document.save(output);

            return output.toByteArray();
        }
    }

    private MockMultipartFile validPdf()
            throws IOException {

        return new MockMultipartFile(
                "file",
                "java-notes.pdf",
                "application/pdf",
                createValidPdf("Java programming fundamentals")
        );
    }

    @Test
    void studentCanUploadValidPdf()
            throws Exception {

        String token = login(studentOneEmail);
        String courseId = createCourse(token);

        mockMvc.perform(
                        multipart(
                                "/api/courses/{courseId}/materials/upload",
                                courseId
                        )
                                .file(validPdf())
                                .with(csrf())
                                .cookie(new Cookie(
                                        "access_token",
                                        token
                                ))
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title")
                        .value("java-notes"))
                .andExpect(jsonPath("$.content")
                        .value(
                                org.hamcrest.Matchers.containsString(
                                        "Java programming fundamentals"
                                )
                        ));
    }

    @Test
    void uploadedPdfAppearsInMaterialsList()
            throws Exception {

        String token = login(studentOneEmail);
        String courseId = createCourse(token);

        mockMvc.perform(
                        multipart(
                                "/api/courses/{courseId}/materials/upload",
                                courseId
                        )
                                .file(validPdf())
                                .with(csrf())
                                .cookie(new Cookie(
                                        "access_token",
                                        token
                                ))
                )
                .andExpect(status().isCreated());

        mockMvc.perform(
                        get("/api/courses/{courseId}/materials", courseId)
                                .cookie(new Cookie(
                                        "access_token",
                                        token
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title")
                        .value(
                                org.hamcrest.Matchers.hasItem(
                                        "java-notes"
                                )
                        ));
    }

    @Test
    void invalidPdfShouldBeRejected()
            throws Exception {

        String token = login(studentOneEmail);
        String courseId = createCourse(token);

        MockMultipartFile invalidFile =
                new MockMultipartFile(
                        "file",
                        "invalid.pdf",
                        "application/pdf",
                        "This is not a real PDF".getBytes()
                );

        mockMvc.perform(
                        multipart(
                                "/api/courses/{courseId}/materials/upload",
                                courseId
                        )
                                .file(invalidFile)
                                .with(csrf())
                                .cookie(new Cookie(
                                        "access_token",
                                        token
                                ))
                )
                .andExpect(status().isBadRequest());
    }

    @Test
    void nonPdfExtensionShouldBeRejected()
            throws Exception {

        String token = login(studentOneEmail);
        String courseId = createCourse(token);

        MockMultipartFile textFile =
                new MockMultipartFile(
                        "file",
                        "notes.txt",
                        "text/plain",
                        "Plain text content".getBytes()
                );

        mockMvc.perform(
                        multipart(
                                "/api/courses/{courseId}/materials/upload",
                                courseId
                        )
                                .file(textFile)
                                .with(csrf())
                                .cookie(new Cookie(
                                        "access_token",
                                        token
                                ))
                )
                .andExpect(status().isBadRequest());
    }

    @Test
    void emptyPdfShouldBeRejected()
            throws Exception {

        String token = login(studentOneEmail);
        String courseId = createCourse(token);

        MockMultipartFile emptyFile =
                new MockMultipartFile(
                        "file",
                        "empty.pdf",
                        "application/pdf",
                        new byte[0]
                );

        mockMvc.perform(
                        multipart(
                                "/api/courses/{courseId}/materials/upload",
                                courseId
                        )
                                .file(emptyFile)
                                .with(csrf())
                                .cookie(new Cookie(
                                        "access_token",
                                        token
                                ))
                )
                .andExpect(status().isBadRequest());
    }

    @Test
    void studentCannotUploadPdfToAnotherStudentsCourse()
            throws Exception {

        String studentOneToken = login(studentOneEmail);
        String studentTwoToken = login(studentTwoEmail);

        String courseId = createCourse(studentOneToken);

        mockMvc.perform(
                        multipart(
                                "/api/courses/{courseId}/materials/upload",
                                courseId
                        )
                                .file(validPdf())
                                .with(csrf())
                                .cookie(new Cookie(
                                        "access_token",
                                        studentTwoToken
                                ))
                )
                .andExpect(status().isNotFound());
    }

    @Test
    void unauthenticatedStudentCannotUploadPdf()
            throws Exception {

        mockMvc.perform(
                        multipart(
                                "/api/courses/{courseId}/materials/upload",
                                UUID.randomUUID()
                        )
                                .file(validPdf())
                                .with(csrf())
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    void uploadWithoutCsrfShouldFail()
            throws Exception {

        String token = login(studentOneEmail);
        String courseId = createCourse(token);

        mockMvc.perform(
                        multipart(
                                "/api/courses/{courseId}/materials/upload",
                                courseId
                        )
                                .file(validPdf())
                                .cookie(new Cookie(
                                        "access_token",
                                        token
                                ))
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void pdfWithoutExtractableTextShouldBeRejected()
            throws Exception {

        String token = login(studentOneEmail);
        String courseId = createCourse(token);

        byte[] emptyTextPdf;

        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output =
                     new ByteArrayOutputStream()) {

            document.addPage(new PDPage());
            document.save(output);
            emptyTextPdf = output.toByteArray();
        }

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "blank.pdf",
                "application/pdf",
                emptyTextPdf
        );

        mockMvc.perform(
                        multipart(
                                "/api/courses/{courseId}/materials/upload",
                                courseId
                        )
                                .file(file)
                                .with(csrf())
                                .cookie(new Cookie(
                                        "access_token",
                                        token
                                ))
                )
                .andExpect(status().isBadRequest());
    }
}
