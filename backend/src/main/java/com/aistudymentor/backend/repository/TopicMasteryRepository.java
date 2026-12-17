
package com.aistudymentor.backend.repository;

import com.aistudymentor.backend.entity.TopicMastery;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TopicMasteryRepository
        extends JpaRepository<TopicMastery, UUID> {

    List<TopicMastery> findByUserIdAndCourseIdOrderByMasteryScoreAsc(
            UUID userId,
            UUID courseId
    );

    Optional<TopicMastery> findByUserIdAndCourseIdAndTopicName(
            UUID userId,
            UUID courseId,
            String topicName
    );
}
