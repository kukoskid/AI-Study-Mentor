package com.aistudymentor.backend.repository;

import com.aistudymentor.backend.entity.ChatSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ChatSessionRepository
        extends JpaRepository<ChatSession, UUID> {

    List<ChatSession> findByUserIdAndCourseIdOrderByUpdatedAtDesc(
            UUID userId,
            UUID courseId
    );

    Optional<ChatSession> findByIdAndUserIdAndCourseId(
            UUID id,
            UUID userId,
            UUID courseId
    );
}
