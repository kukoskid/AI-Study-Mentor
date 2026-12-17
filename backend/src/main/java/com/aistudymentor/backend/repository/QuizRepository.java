
package com.aistudymentor.backend.repository;

import com.aistudymentor.backend.entity.Quiz;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface QuizRepository
        extends JpaRepository<Quiz, UUID> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    java.util.Optional<Quiz> findLockedById(UUID id);


    List<Quiz> findByMaterialIdOrderByCreatedAtDesc(
            UUID materialId
    );
}
