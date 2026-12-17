
package com.aistudymentor.backend.repository;

import com.aistudymentor.backend.entity.StudyTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StudyTaskRepository
        extends JpaRepository<StudyTask, UUID> {

    List<StudyTask> findByStudyPlanIdOrderByDueDateAsc(
            UUID studyPlanId
    );
}
