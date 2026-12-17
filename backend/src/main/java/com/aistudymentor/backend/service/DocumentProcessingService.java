
package com.aistudymentor.backend.service;

import com.aistudymentor.backend.entity.Course;
import com.aistudymentor.backend.entity.Document;
import com.aistudymentor.backend.entity.DocumentChunk;
import com.aistudymentor.backend.entity.DocumentProcessingStatus;
import com.aistudymentor.backend.repository.CourseRepository;
import com.aistudymentor.backend.repository.DocumentChunkRepository;
import com.aistudymentor.backend.repository.DocumentRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class DocumentProcessingService {

    private final CourseRepository courseRepository;
    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository chunkRepository;
    private final TextChunkingService chunkingService;
    private final PdfPageTextExtractionService pdfService;

    public DocumentProcessingService(
            CourseRepository courseRepository,
            DocumentRepository documentRepository,
            DocumentChunkRepository chunkRepository,
            TextChunkingService chunkingService,
            PdfPageTextExtractionService pdfService
    ) {
        this.courseRepository = courseRepository;
        this.documentRepository = documentRepository;
        this.chunkRepository = chunkRepository;
        this.chunkingService = chunkingService;
        this.pdfService = pdfService;
    }

    @Transactional
    public UUID processPdf(
            UUID userId,
            UUID courseId,
            String filename,
            byte[] pdfBytes
    ) {

        Course course = courseRepository.findById(courseId)
                .filter(c -> c.getUser().getId().equals(userId))
                .orElseThrow(() -> new ResponseStatusException(
                        NOT_FOUND,
                        "Course not found"
                ));

        List<PdfPageTextExtractionService.PdfPage> pages =
                pdfService.extractPages(pdfBytes);

        Document document = new Document();
        document.setCourse(course);
        document.setTitle(filename);
        document.setOriginalFilename(filename);
        document.setContentType("application/pdf");
        document.setProcessingStatus(
                DocumentProcessingStatus.PROCESSING
        );
        document.setPageCount(pages.size());

        document = documentRepository.saveAndFlush(document);

        int chunkIndex = 0;

        for (PdfPageTextExtractionService.PdfPage page : pages) {

            List<String> chunks =
                    chunkingService.chunk(page.text());

            for (String content : chunks) {

                DocumentChunk chunk = new DocumentChunk();

                chunk.setDocument(document);
                chunk.setChunkIndex(chunkIndex++);
                chunk.setPageNumber(page.pageNumber());
                chunk.setContent(content);

                // Token count will be calculated later,
                // using the selected embedding tokenizer.
                chunk.setTokenCount(null);

                chunkRepository.save(chunk);
            }
        }

        if (chunkIndex == 0) {
            throw new ResponseStatusException(
                    BAD_REQUEST,
                    "PDF contains no extractable text"
            );
        }

        document.setProcessingStatus(
                DocumentProcessingStatus.COMPLETED
        );

        documentRepository.saveAndFlush(document);
        chunkRepository.flush();

        return document.getId();
    }

    @Transactional
    public void deleteDocument(
            UUID userId,
            UUID courseId,
            UUID documentId
    ) {
        courseRepository.findById(courseId)
                .filter(course ->
                        course.getUser().getId().equals(userId))
                .orElseThrow(() -> new ResponseStatusException(
                        NOT_FOUND,
                        "Course not found"
                ));

        Document document = documentRepository.findById(documentId)
                .filter(item ->
                        item.getCourse().getId().equals(courseId))
                .orElseThrow(() -> new ResponseStatusException(
                        NOT_FOUND,
                        "Document not found"
                ));

        if ("text/plain".equals(document.getContentType())) {
            throw new ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT, "Delete the linked note instead");
        }
        documentRepository.delete(document);
        documentRepository.flush();
    }

    @Transactional
    public UUID processText(
            UUID userId,
            UUID courseId,
            String title,
            String text
    ) {
        Course course = courseRepository.findById(courseId)
                .filter(c -> c.getUser().getId().equals(userId))
                .orElseThrow(() -> new ResponseStatusException(
                        NOT_FOUND,
                        "Course not found"
                ));

        if (text == null || text.isBlank()) {
            throw new ResponseStatusException(
                    BAD_REQUEST,
                    "Text must not be empty"
            );
        }

        Document document = new Document();
        document.setCourse(course);
        document.setTitle(title);
        document.setOriginalFilename(title.substring(0, title.offsetByCodePoints(0, Math.min(251, title.codePointCount(0, title.length())))) + ".txt");
        document.setContentType("text/plain");
        document.setProcessingStatus(
                DocumentProcessingStatus.PROCESSING
        );
        document.setPageCount(1);

        document = documentRepository.saveAndFlush(document);

        List<String> chunks = chunkingService.chunk(text);

        int chunkIndex = 0;

        for (String content : chunks) {
            DocumentChunk chunk = new DocumentChunk();

            chunk.setDocument(document);
            chunk.setChunkIndex(chunkIndex++);
            chunk.setPageNumber(1);
            chunk.setContent(content);
            chunk.setTokenCount(null);

            chunkRepository.save(chunk);
        }

        if (chunkIndex == 0) {
            throw new ResponseStatusException(
                    BAD_REQUEST,
                    "Text contains no indexable content"
            );
        }

        document.setProcessingStatus(
                DocumentProcessingStatus.COMPLETED
        );

        documentRepository.saveAndFlush(document);
        chunkRepository.flush();

        return document.getId();
    }

}
