
package com.aistudymentor.backend.repository;

import com.aistudymentor.backend.entity.AgentRun;
import com.aistudymentor.backend.entity.AgentType;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AgentRunRepository
        extends JpaRepository<AgentRun, UUID> {

    List<AgentRun> findByUserIdOrderByCreatedAtDesc(
            UUID userId
    );

    List<AgentRun> findByUserIdAndCourseIdOrderByCreatedAtDesc(
            UUID userId,
            UUID courseId
    );

    List<AgentRun> findByUserIdAndAgentTypeOrderByCreatedAtDesc(
            UUID userId,
            AgentType agentType
    );
}
