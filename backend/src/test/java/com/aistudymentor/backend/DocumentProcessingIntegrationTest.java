
package com.aistudymentor.backend;

import com.aistudymentor.backend.entity.Course;
import com.aistudymentor.backend.entity.Document;
import com.aistudymentor.backend.entity.DocumentChunk;
import com.aistudymentor.backend.entity.DocumentProcessingStatus;
import com.aistudymentor.backend.entity.User;
import com.aistudymentor.backend.repository.CourseRepository;
import com.aistudymentor.backend.repository.DocumentChunkRepository;
import com.aistudymentor.backend.repository.DocumentRepository;
import com.aistudymentor.backend.repository.UserRepository;
import com.aistudymentor.backend.service.DocumentProcessingService;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class DocumentProcessingIntegrationTest {

    @Autowired
    private DocumentProcessingService processingService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private DocumentChunkRepository chunkRepository;

    @Test
    void processesPdfAndSavesChunksWithPageNumbers()
            throws IOException {

        User user = createUser();
        Course course = createCourse(user);

        byte[] pdf = createPdf(
                "Java inheritance and polymorphism",
                "Spring Boot dependency injection"
        );

        UUID documentId = processingService.processPdf(
                user.getId(),
                course.getId(),
                "java-notes.pdf",
                pdf
        );

        Document document = documentRepository
                .findById(documentId)
                .orElseThrow();

        assertEquals(
                DocumentProcessingStatus.COMPLETED,
                document.getProcessingStatus()
        );

        assertEquals(2, document.getPageCount());

        List<DocumentChunk> chunks =
                chunkRepository.findByDocumentIdOrderByChunkIndexAsc(
                        documentId
                );

        assertEquals(2, chunks.size());

        assertTrue(chunks.stream().anyMatch(
                chunk -> chunk.getPageNumber() == 1
                        && chunk.getContent().contains("Java")
        ));

        assertTrue(chunks.stream().anyMatch(
                chunk -> chunk.getPageNumber() == 2
                        && chunk.getContent().contains("Spring Boot")
        ));
    }

    @Test
    void rejectsAccessToAnotherUsersCourse()
            throws IOException {

        User owner = createUser();
        User otherUser = createUser();

        Course course = createCourse(owner);

        byte[] pdf = createPdf("Private study material");

        assertThrows(
                ResponseStatusException.class,
                () -> processingService.processPdf(
                        otherUser.getId(),
                        course.getId(),
                        "private.pdf",
                        pdf
                )
        );
    }

    @Test
    void rejectsPdfWithoutExtractableText()
            throws IOException {

        User user = createUser();
        Course course = createCourse(user);

        byte[] pdf = createPdf("");

        assertThrows(
                ResponseStatusException.class,
                () -> processingService.processPdf(
                        user.getId(),
                        course.getId(),
                        "empty.pdf",
                        pdf
                )
        );
    }

    private User createUser() {
        User user = new User();

        user.setFullName("Document Test User");
        user.setEmail(
                "document-" + UUID.randomUUID() + "@example.com"
        );
        user.setPasswordHash("test-password-hash");

        return userRepository.saveAndFlush(user);
    }

    private Course createCourse(User user) {
        Course course = new Course();

        course.setTitle("Java Programming");
        course.setDescription("Integration test course");
        course.setUser(user);

        return courseRepository.saveAndFlush(course);
    }

    private byte[] createPdf(String... pageTexts)
            throws IOException {

        try (PDDocument document = new PDDocument()) {

            for (String text : pageTexts) {
                PDPage page = new PDPage();
                document.addPage(page);

                if (!text.isBlank()) {
                    try (PDPageContentStream stream =
                                 new PDPageContentStream(
                                         document,
                                         page
                                 )) {

                        stream.beginText();

                        stream.setFont(
                                new PDType1Font(
                                        Standard14Fonts.FontName.HELVETICA
                                ),
                                12
                        );

                        stream.newLineAtOffset(50, 700);
                        stream.showText(text);
                        stream.endText();
                    }
                }
            }

            ByteArrayOutputStream output =
                    new ByteArrayOutputStream();

            document.save(output);

            return output.toByteArray();
        }
    }
}
