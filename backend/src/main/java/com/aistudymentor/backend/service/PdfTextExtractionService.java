
package com.aistudymentor.backend.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Locale;

@Service
public class PdfTextExtractionService {

    private static final long MAX_FILE_SIZE =
            10L * 1024 * 1024;

    private static final int MAX_PAGES = 200;

    public String extractText(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "PDF file is required"
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "PDF must not exceed 10 MB"
            );
        }

        String filename = file.getOriginalFilename();

        if (filename == null ||
                !filename.toLowerCase(Locale.ROOT)
                        .endsWith(".pdf")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only PDF files are supported"
            );
        }

        try {
            byte[] bytes = file.getBytes();

            if (bytes.length < 5 ||
                    bytes[0] != '%' ||
                    bytes[1] != 'P' ||
                    bytes[2] != 'D' ||
                    bytes[3] != 'F' ||
                    bytes[4] != '-') {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid PDF file"
                );
            }

            try (PDDocument document =
                         Loader.loadPDF(bytes)) {

                if (document.isEncrypted()) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Encrypted PDFs are not supported"
                    );
                }

                if (document.getNumberOfPages() > MAX_PAGES) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "PDF must not exceed 200 pages"
                    );
                }

                PDFTextStripper stripper =
                        new PDFTextStripper();

                String text = stripper.getText(document);

                if (text == null || text.isBlank()) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "PDF contains no extractable text"
                    );
                }

                if (text.length() > 250_000) {
                    throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Too much extracted text");
                }
                return text.trim();
            }

        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unable to read PDF file",
                    e
            );
        }
    }
}
