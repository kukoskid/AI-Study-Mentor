package com.aistudymentor.backend.dto.agent;

import com.aistudymentor.backend.agent.AgentTaskType;

import jakarta.validation.constraints.NotNull;

public record AgentTaskRequest(

        @NotNull
        AgentTaskType taskType,

        @jakarta.validation.constraints.Size(max = 2000) String question,

        @jakarta.validation.constraints.Size(max = 255) String topicName
) {

    public AgentTaskRequest(
            AgentTaskType taskType,
            @jakarta.validation.constraints.Size(max = 2000) String question
    ) {
        this(taskType, question, null);
    }
}
