package com.aistudymentor.backend.dto.coach;

import java.util.List;

public record StudyPlanResponse(
        String title,
        String goal,
        List<StudyTask> tasks
) {
    public record StudyTask(
            int day,
            String topicName,
            String activity,
            int durationMinutes,
            String expectedOutcome
    ) {}
}
