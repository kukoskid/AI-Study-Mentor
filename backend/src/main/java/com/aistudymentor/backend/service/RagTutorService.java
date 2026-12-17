
package com.aistudymentor.backend.service;

import com.aistudymentor.backend.dto.DocumentSearchResult;
import com.aistudymentor.backend.dto.RagTutorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class RagTutorService {

    private static final Pattern CYRILLIC =
            Pattern.compile("\\p{IsCyrillic}");

    private static final Pattern MACEDONIAN_LATIN =
            Pattern.compile(
                    "\\b(sakam|objasni|sto|shto|kako|zosto|" +
                            "zoshto|kontinuirana|integracija|isporaka|" +
                            "dokument|materijal|lekcija)\\b",
                    Pattern.CASE_INSENSITIVE
            );

    private final DocumentSearchService searchService;
    private final OpenAiRagService openAiRagService;

    public RagTutorService(
            DocumentSearchService searchService,
            OpenAiRagService openAiRagService
    ) {
        this.searchService = searchService;
        this.openAiRagService = openAiRagService;
    }

    public RagTutorResponse ask(
            UUID userId,
            UUID courseId,
            String question
    ) {
        return ask(userId, courseId, question, List.of());
    }

    public RagTutorResponse ask(
            UUID userId,
            UUID courseId,
            String question,
            List<OpenAiRagService.ConversationTurn> history
    ) {
        if (question == null || question.length() > 2000 || question.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Question cannot be empty"
            );
        }

        String cleanQuestion = question.trim();

        String searchQuestion = cleanQuestion;

        // Use the previous student question to improve follow-up retrieval.
        if (history != null && !history.isEmpty()) {
            for (int i = history.size() - 1; i >= 0; i--) {
                OpenAiRagService.ConversationTurn turn = history.get(i);

                if (turn != null
                        && "USER".equalsIgnoreCase(turn.role())
                        && turn.content() != null
                        && !turn.content().isBlank()) {

                    String previousQuestion = turn.content().trim();

                    if (previousQuestion.length() > 300) {
                        previousQuestion =
                                previousQuestion.substring(0, 300);
                    }

                    searchQuestion =
                            previousQuestion + "\n" + cleanQuestion;
                    break;
                }
            }
        }

        List<DocumentSearchResult> chunks =
                searchService.search(
                        userId,
                        courseId,
                        searchQuestion
                );

        if (chunks.isEmpty()) {
            return new RagTutorResponse(
                    noResultsMessage(cleanQuestion),
                    List.of()
            );
        }

        // Remove repeated content from duplicate PDF uploads.
        // Preserve the highest-ranked occurrence.
        Map<String, DocumentSearchResult> uniqueChunks =
                new LinkedHashMap<>();

        for (DocumentSearchResult chunk : chunks) {
            String key = normalizeContent(chunk.content());

            uniqueChunks.putIfAbsent(key, chunk);
        }

        List<DocumentSearchResult> selectedChunks =
                new ArrayList<>(uniqueChunks.values());

        String answer = openAiRagService.generateAnswer(
                cleanQuestion,
                selectedChunks,
                history
        );

        Map<String, RagTutorResponse.Source> uniqueSources =
                new LinkedHashMap<>();

        for (DocumentSearchResult chunk : selectedChunks) {
            String key = chunk.documentId()
                    + ":"
                    + chunk.pageNumber();

            uniqueSources.putIfAbsent(
                    key,
                    new RagTutorResponse.Source(
                            chunk.documentId(),
                            chunk.documentTitle(),
                            chunk.pageNumber(),
                            chunk.similarity()
                    )
            );
        }

        return new RagTutorResponse(
                answer,
                List.copyOf(uniqueSources.values())
        );
    }

    private String normalizeContent(String content) {
        if (content == null) {
            return "";
        }

        return content
                .strip()
                .replaceAll("\\s+", " ");
    }

    private String noResultsMessage(String question) {
        String normalized =
                question.toLowerCase(Locale.ROOT);

        boolean macedonian =
                CYRILLIC.matcher(question).find()
                        || MACEDONIAN_LATIN
                        .matcher(normalized)
                        .find();

        if (macedonian) {
            return "Не најдов доволно релевантни "
                    + "информации во материјалите "
                    + "на овој курс за да одговорам "
                    + "на прашањето.";
        }

        return "I couldn't find enough relevant "
                + "information in this course's "
                + "materials to answer your question.";
    }
}
