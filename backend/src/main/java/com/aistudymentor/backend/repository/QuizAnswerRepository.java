
package com.aistudymentor.backend.repository;

import com.aistudymentor.backend.entity.QuizAnswer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface QuizAnswerRepository
        extends JpaRepository<QuizAnswer, UUID> {
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = "question")

    List<QuizAnswer> findByAttemptId(
            UUID attemptId
    );
}
