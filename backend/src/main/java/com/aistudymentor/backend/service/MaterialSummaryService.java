
package com.aistudymentor.backend.service;

import com.aistudymentor.backend.dto.material.MaterialSummaryResponse;
import com.aistudymentor.backend.entity.Course;
import com.aistudymentor.backend.entity.StudyMaterial;
import com.aistudymentor.backend.repository.CourseRepository;
import com.aistudymentor.backend.repository.StudyMaterialRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class MaterialSummaryService {

    private final CourseRepository courseRepository;
    private final StudyMaterialRepository materialRepository;
    private final OpenAiService openAiService;

    public MaterialSummaryService(
            CourseRepository courseRepository,
            StudyMaterialRepository materialRepository,
            OpenAiService openAiService
    ) {
        this.courseRepository = courseRepository;
        this.materialRepository = materialRepository;
        this.openAiService = openAiService;
    }

    public MaterialSummaryResponse summarize(
            UUID userId,
            UUID courseId,
            UUID materialId
    ) {
        MaterialData material =
                loadAuthorizedMaterial(
                        userId,
                        courseId,
                        materialId
                );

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

    @Transactional(readOnly = true)
    protected MaterialData loadAuthorizedMaterial(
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
