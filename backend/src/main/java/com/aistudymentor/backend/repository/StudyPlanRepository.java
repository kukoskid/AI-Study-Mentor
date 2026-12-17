
package com.aistudymentor.backend.repository;

import com.aistudymentor.backend.entity.StudyPlan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StudyPlanRepository
        extends JpaRepository<StudyPlan, UUID> {

    List<StudyPlan> findByUserIdAndCourseIdOrderByCreatedAtDesc(
            UUID userId,
            UUID courseId
    );
}
