package com.aistudymentor.backend.controller;

import com.aistudymentor.backend.dto.quiz.AiMistakeAnalysisResponse;
import com.aistudymentor.backend.dto.quiz.QuizMistakeResponse;
import com.aistudymentor.backend.service.AiMistakeAnalysisService;
import com.aistudymentor.backend.service.QuizAiAnalysisStorageService;
import com.aistudymentor.backend.service.QuizMistakeService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/quiz-attempts")
public class AiMistakeAnalysisController {

    private final QuizMistakeService quizMistakeService;
    private final AiMistakeAnalysisService aiMistakeAnalysisService;
    private final QuizAiAnalysisStorageService storageService;

    public AiMistakeAnalysisController(
            QuizMistakeService quizMistakeService,
            AiMistakeAnalysisService aiMistakeAnalysisService,
            QuizAiAnalysisStorageService storageService
    ) {
        this.quizMistakeService = quizMistakeService;
        this.aiMistakeAnalysisService = aiMistakeAnalysisService;
        this.storageService = storageService;
    }

    @PostMapping("/{attemptId}/analysis")
    public ResponseEntity<AiMistakeAnalysisResponse> analyze(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID attemptId
    ) {
        // Verify ownership and completed status before accessing saved data.
        QuizMistakeResponse mistakes =
                quizMistakeService.getMistakes(userId, attemptId);

        // Reuse an existing analysis without calling Ollama again.
        AiMistakeAnalysisResponse saved =
                storageService.findByAttemptId(attemptId).orElse(null);

        if (saved != null) {
            return ResponseEntity.ok(saved);
        }

        // Generate and persist a new analysis.
        AiMistakeAnalysisResponse generated =
                aiMistakeAnalysisService.analyze(mistakes);

        AiMistakeAnalysisResponse persisted =
                storageService.save(generated);

        return ResponseEntity.ok(persisted);
    }
}
