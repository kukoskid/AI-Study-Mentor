
package com.aistudymentor.backend;

import com.aistudymentor.backend.service.PdfPageTextExtractionService;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PdfPageTextExtractionServiceTest {

    private final PdfPageTextExtractionService service =
            new PdfPageTextExtractionService();

    @Test
    void extractsTextWithCorrectPageNumbers()
            throws IOException {

        byte[] pdf = createTwoPagePdf();

        List<PdfPageTextExtractionService.PdfPage> pages =
                service.extractPages(pdf);

        assertEquals(2, pages.size());

        assertEquals(1, pages.get(0).pageNumber());
        assertTrue(pages.get(0).text().contains("Java Basics"));

        assertEquals(2, pages.get(1).pageNumber());
        assertTrue(pages.get(1).text().contains("Spring Boot"));
    }

    @Test
    void rejectsEmptyPdf() {
        assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> service.extractPages(new byte[0])
        );
    }

    @Test
    void rejectsInvalidPdf() {
        assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> service.extractPages(
                        "not a pdf".getBytes()
                )
        );
    }

    private byte[] createTwoPagePdf() throws IOException {

        try (PDDocument document = new PDDocument()) {

            addPage(document, "Java Basics");
            addPage(document, "Spring Boot");

            ByteArrayOutputStream output =
                    new ByteArrayOutputStream();

            document.save(output);

            return output.toByteArray();
        }
    }

    private void addPage(
            PDDocument document,
            String text
    ) throws IOException {

        PDPage page = new PDPage();
        document.addPage(page);

        try (PDPageContentStream stream =
                     new PDPageContentStream(document, page)) {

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
