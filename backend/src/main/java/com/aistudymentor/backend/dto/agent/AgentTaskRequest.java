package com.aistudymentor.backend.dto.agent;

import com.aistudymentor.backend.agent.AgentTaskType;

import jakarta.validation.constraints.NotNull;

public record AgentTaskRequest(

        @NotNull
        AgentTaskType taskType,

        String question,

        String topicName
) {

    public AgentTaskRequest(
            AgentTaskType taskType,
            String question
    ) {
        this(taskType, question, null);
    }
}
