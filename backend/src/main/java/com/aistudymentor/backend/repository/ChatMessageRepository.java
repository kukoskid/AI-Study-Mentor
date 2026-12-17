package com.aistudymentor.backend.repository;

import com.aistudymentor.backend.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ChatMessageRepository
        extends JpaRepository<ChatMessage, UUID> {
    List<ChatMessage> findTop8BySessionIdOrderByCreatedAtDescRoleAscIdDesc(UUID sessionId);

    List<ChatMessage> findBySessionIdOrderByCreatedAtAscRoleDescIdAsc(
            UUID sessionId
    );
}
