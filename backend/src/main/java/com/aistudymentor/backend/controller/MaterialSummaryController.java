
package com.aistudymentor.backend.controller;

import com.aistudymentor.backend.dto.material.MaterialSummaryResponse;
import com.aistudymentor.backend.service.MaterialSummaryService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/courses/{courseId}/materials")
public class MaterialSummaryController {

    private final MaterialSummaryService summaryService;

    public MaterialSummaryController(
            MaterialSummaryService summaryService
    ) {
        this.summaryService = summaryService;
    }

    @PostMapping("/{materialId}/summarize")
    public ResponseEntity<MaterialSummaryResponse> summarize(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID courseId,
            @PathVariable UUID materialId
    ) {
        MaterialSummaryResponse response =
                summaryService.summarize(
                        userId,
                        courseId,
                        materialId
                );

        return ResponseEntity.ok(response);
    }
}
