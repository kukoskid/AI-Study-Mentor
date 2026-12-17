
package com.aistudymentor.backend.repository;

import com.aistudymentor.backend.entity.AgentMessage;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AgentMessageRepository
        extends JpaRepository<AgentMessage, UUID> {

    List<AgentMessage> findByAgentRunIdOrderByMessageIndexAsc(
            UUID agentRunId
    );
}
