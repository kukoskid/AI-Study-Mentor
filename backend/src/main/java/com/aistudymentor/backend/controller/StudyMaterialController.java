
package com.aistudymentor.backend.controller;

import com.aistudymentor.backend.dto.material.CreateStudyMaterialRequest;
import com.aistudymentor.backend.dto.material.StudyMaterialResponse;
import com.aistudymentor.backend.service.StudyMaterialService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/courses/{courseId}/materials")
public class StudyMaterialController {

    private final StudyMaterialService studyMaterialService;

    public StudyMaterialController(
            StudyMaterialService studyMaterialService
    ) {
        this.studyMaterialService = studyMaterialService;
    }

    @PostMapping
    public ResponseEntity<StudyMaterialResponse> createMaterial(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID courseId,
            @Valid @RequestBody CreateStudyMaterialRequest request
    ) {
        StudyMaterialResponse response =
                studyMaterialService.createMaterial(
                        userId,
                        courseId,
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping(
            value = "/upload",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<StudyMaterialResponse> uploadPdf(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID courseId,
            @RequestPart("file") MultipartFile file
    ) {
        StudyMaterialResponse response =
                studyMaterialService.uploadPdf(
                        userId,
                        courseId,
                        file
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @DeleteMapping("/{materialId}")
    public ResponseEntity<Void> deleteMaterial(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID courseId,
            @PathVariable UUID materialId
    ) {
        studyMaterialService.deleteMaterial(
                userId,
                courseId,
                materialId
        );

        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<List<StudyMaterialResponse>> getMaterials(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID courseId
    ) {
        return ResponseEntity.ok(
                studyMaterialService.getMaterials(
                        userId,
                        courseId
                )
        );
    }
}
