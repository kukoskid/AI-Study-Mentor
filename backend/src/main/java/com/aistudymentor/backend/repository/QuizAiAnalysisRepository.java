package com.aistudymentor.backend.repository;

import com.aistudymentor.backend.entity.QuizAiAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface QuizAiAnalysisRepository
        extends JpaRepository<QuizAiAnalysis, UUID> {

    Optional<QuizAiAnalysis> findByAttemptId(UUID attemptId);
}
