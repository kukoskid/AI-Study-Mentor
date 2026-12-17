
package com.aistudymentor.backend.service;

import com.aistudymentor.backend.dto.DocumentSearchResult;
import com.aistudymentor.backend.repository.CourseRepository;
import com.aistudymentor.backend.repository.DocumentEmbeddingRepository;

import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class DocumentSearchService {

    private static final double MIN_SIMILARITY = 0.40;

    private final CourseRepository courseRepository;
    private final DocumentEmbeddingRepository embeddingRepository;
    private final OpenAiEmbeddingService embeddingService;

    public DocumentSearchService(
            CourseRepository courseRepository,
            DocumentEmbeddingRepository embeddingRepository,
            OpenAiEmbeddingService embeddingService
    ) {
        this.courseRepository = courseRepository;
        this.embeddingRepository = embeddingRepository;
        this.embeddingService = embeddingService;
    }

    public List<DocumentSearchResult> search(
            UUID userId,
            UUID courseId,
            String question
    ) {

        if (question == null || question.isBlank()) {
            throw new ResponseStatusException(
                    BAD_REQUEST,
                    "Question cannot be empty"
            );
        }

        boolean ownsCourse = courseRepository
                .findById(courseId)
                .map(course ->
                        course.getUser()
                                .getId()
                                .equals(userId)
                )
                .orElse(false);

        if (!ownsCourse) {
            throw new ResponseStatusException(
                    NOT_FOUND,
                    "Course not found"
            );
        }

        float[] queryEmbedding = embeddingService.embed(
                question.trim()
        );

        List<DocumentSearchResult> results =
                embeddingRepository.searchSimilarChunks(
                        userId,
                        courseId,
                        queryEmbedding,
                        5
                );

        // TEMPORARY DEBUG: inspect similarity scores.
        // Remove these logs after testing.
        System.out.println("=== RAG SEARCH DEBUG ===");
        System.out.println("Question: " + question);
        System.out.println("Candidates: " + results.size());

        for (DocumentSearchResult result : results) {
            System.out.println(
                    "Page: " + result.pageNumber()
                            + " | Similarity: "
                            + result.similarity()
            );
        }

        List<DocumentSearchResult> filteredResults =
                results.stream()
                        .filter(result ->
                                result.similarity() >= MIN_SIMILARITY
                        )
                        .toList();

        System.out.println(
                "Results after threshold: "
                        + filteredResults.size()
        );
        System.out.println("========================");

        return filteredResults;
    }
}
