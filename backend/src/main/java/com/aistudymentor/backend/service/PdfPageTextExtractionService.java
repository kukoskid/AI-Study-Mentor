
package com.aistudymentor.backend.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
public class PdfPageTextExtractionService {

    public record PdfPage(int pageNumber, String text) {
    }

    public List<PdfPage> extractPages(byte[] pdfBytes) {

        if (pdfBytes == null || pdfBytes.length == 0) {
            throw new ResponseStatusException(
                    BAD_REQUEST,
                    "PDF file is empty"
            );
        }

        try (PDDocument document = Loader.loadPDF(pdfBytes)) {

            if (document.isEncrypted()) {
                throw new ResponseStatusException(
                        BAD_REQUEST,
                        "Encrypted PDF files are not supported"
                );
            }

            int pageCount = document.getNumberOfPages();

            if (pageCount == 0 || pageCount > 200) {
                throw new ResponseStatusException(
                        BAD_REQUEST,
                        "PDF must contain between 1 and 200 pages"
                );
            }

            PDFTextStripper stripper = new PDFTextStripper();
            List<PdfPage> pages = new ArrayList<>();

            int characters = 0;
            for (int page = 1; page <= pageCount; page++) {

                stripper.setStartPage(page);
                stripper.setEndPage(page);

                String text = stripper.getText(document);

                characters += text == null ? 0 : text.length();
                if (characters > 250_000) {
                    throw new ResponseStatusException(
                            org.springframework.http.HttpStatus.PAYLOAD_TOO_LARGE, "Too much extracted text");
                }
                pages.add(new PdfPage(
                        page,
                        text == null ? "" : text.trim()
                ));
            }

            return pages;

        } catch (IOException e) {
            throw new ResponseStatusException(
                    BAD_REQUEST,
                    "Invalid or unreadable PDF",
                    e
            );
        }
    }
}
