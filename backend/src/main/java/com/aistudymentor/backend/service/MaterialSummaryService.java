
package com.aistudymentor.backend.service;

import com.aistudymentor.backend.dto.material.MaterialSummaryResponse;
import com.aistudymentor.backend.entity.Course;
import com.aistudymentor.backend.entity.StudyMaterial;
import com.aistudymentor.backend.repository.CourseRepository;
import com.aistudymentor.backend.repository.StudyMaterialRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class MaterialSummaryService {

    private final CourseRepository courseRepository;
    private final StudyMaterialRepository materialRepository;
    private final OpenAiService openAiService;

    private final TransactionTemplate read;

    public MaterialSummaryService(
            CourseRepository courseRepository,
            StudyMaterialRepository materialRepository,
            OpenAiService openAiService,
            PlatformTransactionManager manager
    ) {
        this.courseRepository = courseRepository;
        this.materialRepository = materialRepository;
        this.openAiService = openAiService;
        this.read = new TransactionTemplate(manager);
        this.read.setReadOnly(true);
    }

    public MaterialSummaryResponse summarize(
            UUID userId,
            UUID courseId,
            UUID materialId
    ) {
        MaterialData material =
                read.execute(status -> loadAuthorizedMaterial(
                        userId,
                        courseId,
                        materialId
                ));

        String summary = openAiService.summarize(
                material.title(),
                material.content()
        );

        return new MaterialSummaryResponse(
                materialId,
                courseId,
                material.title(),
                summary
        );
    }

    private MaterialData loadAuthorizedMaterial(
            UUID userId,
            UUID courseId,
            UUID materialId
    ) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> notFound());

        if (!course.getUser().getId().equals(userId)) {
            throw notFound();
        }

        StudyMaterial material =
                materialRepository.findById(materialId)
                        .orElseThrow(() -> notFound());

        if (!material.getCourse().getId().equals(courseId)) {
            throw notFound();
        }

        return new MaterialData(
                material.getTitle(),
                material.getContent()
        );
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Material not found"
        );
    }

    private record MaterialData(
            String title,
            String content
    ) {
    }
}
