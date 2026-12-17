
package com.aistudymentor.backend.service;

import com.aistudymentor.backend.dto.material.CreateStudyMaterialRequest;
import com.aistudymentor.backend.dto.material.StudyMaterialResponse;
import com.aistudymentor.backend.entity.Course;
import com.aistudymentor.backend.entity.StudyMaterial;
import com.aistudymentor.backend.repository.CourseRepository;
import com.aistudymentor.backend.repository.DocumentRepository;
import com.aistudymentor.backend.repository.StudyMaterialRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class StudyMaterialService {

    private final DocumentRepository documentRepository;
    private final StudyMaterialRepository studyMaterialRepository;
    private final CourseRepository courseRepository;
    private final PdfTextExtractionService pdfTextExtractionService;
    private final DocumentIndexingService documentIndexingService;

    public StudyMaterialService(
            StudyMaterialRepository studyMaterialRepository,
            DocumentRepository documentRepository,
            CourseRepository courseRepository,
            PdfTextExtractionService pdfTextExtractionService,
            DocumentIndexingService documentIndexingService
    ) {
        this.studyMaterialRepository = studyMaterialRepository;
        this.documentRepository = documentRepository;
        this.courseRepository = courseRepository;
        this.pdfTextExtractionService = pdfTextExtractionService;
        this.documentIndexingService = documentIndexingService;
    }

    @Transactional
    public StudyMaterialResponse createMaterial(
            UUID userId,
            UUID courseId,
            CreateStudyMaterialRequest request
    ) {
        Course course = findOwnedCourse(userId, courseId);

        String title = request.title().trim();
        String content = request.content().trim();

        // Index the text using the same RAG pipeline as PDFs.
        DocumentIndexingService.IndexingResult indexingResult =
                documentIndexingService.indexText(
                        userId,
                        courseId,
                        title,
                        content
                );

        StudyMaterial material = new StudyMaterial();
        material.setCourse(course);
        material.setTitle(title);
        material.setContent(content);
        material.setDocumentId(indexingResult.documentId());

        return toResponse(
                studyMaterialRepository.saveAndFlush(material)
        );
    }

    @Transactional
    public StudyMaterialResponse uploadPdf(
            UUID userId,
            UUID courseId,
            MultipartFile file
    ) {
        Course course = findOwnedCourse(userId, courseId);

        String extractedText =
                pdfTextExtractionService.extractText(file);

        String filename = file.getOriginalFilename();

        String title = filename == null
                ? "Uploaded PDF"
                : filename.trim();

        if (title.toLowerCase(java.util.Locale.ROOT)
                .endsWith(".pdf")) {
            title = title.substring(0, title.length() - 4);
        }

        if (title.isBlank()) {
            title = "Uploaded PDF";
        }

        if (title.length() > 255) {
            title = title.substring(0, 255);
        }

        StudyMaterial material = new StudyMaterial();
        material.setCourse(course);
        material.setTitle(title);
        material.setContent(extractedText);

        return toResponse(
                studyMaterialRepository.saveAndFlush(material)
        );
    }

    @Transactional(readOnly = true)
    public List<StudyMaterialResponse> getMaterials(
            UUID userId,
            UUID courseId
    ) {
        findOwnedCourse(userId, courseId);

        return studyMaterialRepository
                .findByCourseIdOrderByCreatedAtDesc(courseId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public void deleteMaterial(
            UUID userId,
            UUID courseId,
            UUID materialId
    ) {
        findOwnedCourse(userId, courseId);

        StudyMaterial material = studyMaterialRepository
                .findById(materialId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Material not found"
                ));

        if (!material.getCourse().getId().equals(courseId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Material not found"
            );
        }

        UUID documentId = material.getDocumentId();

        studyMaterialRepository.delete(material);
        studyMaterialRepository.flush();

        if (documentId != null) {
            documentRepository.findById(documentId)
                    .filter(document ->
                            document.getCourse().getId().equals(courseId))
                    .ifPresent(documentRepository::delete);
        }
    }

    private Course findOwnedCourse(
            UUID userId,
            UUID courseId
    ) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Course not found"
                        )
                );

        if (!course.getUser().getId().equals(userId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Course not found"
            );
        }

        return course;
    }

    private StudyMaterialResponse toResponse(
            StudyMaterial material
    ) {
        return new StudyMaterialResponse(
                material.getId(),
                material.getCourse().getId(),
                material.getTitle(),
                material.getContent(),
                material.getCreatedAt(),
                material.getUpdatedAt()
        );
    }
}
