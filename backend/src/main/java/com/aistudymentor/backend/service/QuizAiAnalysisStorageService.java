package com.aistudymentor.backend.service;

import com.aistudymentor.backend.dto.quiz.AiMistakeAnalysisResponse;
import com.aistudymentor.backend.entity.QuizAiAnalysis;
import com.aistudymentor.backend.entity.QuizAttempt;
import com.aistudymentor.backend.repository.QuizAiAnalysisRepository;
import com.aistudymentor.backend.repository.QuizAttemptRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class QuizAiAnalysisStorageService {

    private final QuizAiAnalysisRepository analysisRepository;
    private final QuizAttemptRepository attemptRepository;

    public QuizAiAnalysisStorageService(
            QuizAiAnalysisRepository analysisRepository,
            QuizAttemptRepository attemptRepository
    ) {
        this.analysisRepository = analysisRepository;
        this.attemptRepository = attemptRepository;
    }

    @Transactional(readOnly = true)
    public Optional<AiMistakeAnalysisResponse> findByAttemptId(UUID attemptId) {
        return analysisRepository.findByAttemptId(attemptId)
                .map(this::toResponse);
    }

    @Transactional
    public AiMistakeAnalysisResponse save(AiMistakeAnalysisResponse response) {
        UUID attemptId = response.attemptId();

        QuizAttempt attempt = attemptRepository.findLockedById(attemptId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Quiz attempt not found"
                ));

        Optional<QuizAiAnalysis> existing =
                analysisRepository.findByAttemptId(attemptId);

        if (existing.isPresent()) {
            return toResponse(existing.get());
        }

        QuizAiAnalysis analysis = new QuizAiAnalysis();
        analysis.setAttempt(attempt);
        analysis.setSummary(response.summary());

        analysis.setWeakConcepts(
                response.weakConcepts().stream()
                        .map(concept -> new QuizAiAnalysis.WeakConcept(
                                concept.concept(),
                                concept.reason(),
                                concept.priority()
                        ))
                        .toList()
        );

        analysis.setRecommendations(response.recommendations());

        return toResponse(analysisRepository.save(analysis));
    }

    private AiMistakeAnalysisResponse toResponse(QuizAiAnalysis analysis) {
        List<AiMistakeAnalysisResponse.WeakConcept> concepts =
                analysis.getWeakConcepts().stream()
                        .map(concept ->
                                new AiMistakeAnalysisResponse.WeakConcept(
                                        concept.concept(),
                                        concept.reason(),
                                        concept.priority()
                                ))
                        .toList();

        return new AiMistakeAnalysisResponse(
                analysis.getAttempt().getId(),
                analysis.getSummary(),
                concepts,
                analysis.getRecommendations()
        );
    }
}
