
package com.aistudymentor.backend.controller;

import com.aistudymentor.backend.dto.DocumentUploadResponse;
import com.aistudymentor.backend.dto.DocumentListItemResponse;
import com.aistudymentor.backend.repository.DocumentRepository;
import com.aistudymentor.backend.repository.DocumentChunkRepository;
import com.aistudymentor.backend.repository.CourseRepository;
import com.aistudymentor.backend.service.DocumentIndexingService;

import com.aistudymentor.backend.service.DocumentProcessingService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@RestController
@RequestMapping("/api/courses/{courseId}/documents")
public class DocumentController {

    private static final long MAX_PDF_SIZE = 10L * 1024 * 1024;

    private final DocumentProcessingService processingService;
    private final DocumentIndexingService indexingService;
    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository documentChunkRepository;
    private final CourseRepository courseRepository;

    public DocumentController(
            DocumentProcessingService processingService,
            DocumentIndexingService indexingService,
            DocumentRepository documentRepository,
            DocumentChunkRepository documentChunkRepository,
            CourseRepository courseRepository
    ) {
        this.processingService = processingService;
        this.indexingService = indexingService;
        this.documentRepository = documentRepository;
        this.documentChunkRepository = documentChunkRepository;
        this.courseRepository = courseRepository;
    }


    @GetMapping
    public List<DocumentListItemResponse> getDocuments(
            @PathVariable UUID courseId,
            Authentication authentication
    ) {
        if (authentication == null
                || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required"
            );
        }

        UUID userId;

        try {
            userId = UUID.fromString(authentication.getName());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid authenticated user"
            );
        }

        boolean ownsCourse = courseRepository.findById(courseId)
                .map(course -> course.getUser().getId().equals(userId))
                .orElse(false);

        if (!ownsCourse) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Course not found"
            );
        }

        return documentRepository
                .findByCourseIdOrderByCreatedAtDesc(courseId)
                .stream()
                .map(document -> new DocumentListItemResponse(
                        document.getId(),
                        document.getOriginalFilename() != null
                                ? document.getOriginalFilename()
                                : document.getTitle(),
                        document.getProcessingStatus().name(),
                        documentChunkRepository
                                .findByDocumentIdOrderByChunkIndexAsc(
                                        document.getId()
                                )
                                .size()
                ))
                .toList();
    }

    @PostMapping(
            value = "/upload",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<DocumentUploadResponse> upload(
            @PathVariable UUID courseId,
            @RequestParam("file") MultipartFile file,
            Authentication authentication
    ) throws IOException {

        System.out.println(">>> DOCUMENT UPLOAD CONTROLLER REACHED");
        System.out.println(">>> Authentication present: " + (authentication != null));
        System.out.println(">>> Authentication type: " + (authentication == null ? "null" : authentication.getClass().getSimpleName()));

        if (authentication == null
                || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required"
            );
        }

        UUID userId;

        try {
            userId = UUID.fromString(
                    authentication.getName()
            );
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid authenticated user"
            );
        }

        if (file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "PDF file cannot be empty"
            );
        }

        if (file.getSize() > MAX_PDF_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "PDF file must not exceed 10 MB"
            );
        }

        String filename = file.getOriginalFilename();

        if (filename == null
                || !filename.toLowerCase(Locale.ROOT)
                .endsWith(".pdf")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only PDF files are supported"
            );
        }

        String contentType = file.getContentType();

        if (contentType != null
                && !contentType.equalsIgnoreCase(
                MediaType.APPLICATION_PDF_VALUE
        )
                && !contentType.equalsIgnoreCase(
                MediaType.APPLICATION_OCTET_STREAM_VALUE
        )) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid PDF content type"
            );
        }

        byte[] pdfBytes = file.getBytes();

        if (pdfBytes.length < 5
                || pdfBytes[0] != '%'
                || pdfBytes[1] != 'P'
                || pdfBytes[2] != 'D'
                || pdfBytes[3] != 'F'
                || pdfBytes[4] != '-') {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid PDF file signature"
            );
        }

        DocumentIndexingService.IndexingResult result =
                indexingService.indexPdf(
                        userId,
                        courseId,
                        filename,
                        pdfBytes
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new DocumentUploadResponse(
                        result.documentId(),
                        result.embeddedChunks(),
                        "INDEXED"
                ));
    }

    @DeleteMapping("/{documentId}")
    public ResponseEntity<Void> deleteDocument(
            Authentication authentication,
            @PathVariable UUID courseId,
            @PathVariable UUID documentId
    ) {
        UUID userId = UUID.fromString(authentication.getName());

        processingService.deleteDocument(
                userId,
                courseId,
                documentId
        );

        return ResponseEntity.noContent().build();
    }

}
