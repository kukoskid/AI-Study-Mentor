package com.aistudymentor.backend.repository;

import com.aistudymentor.backend.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CourseRepository extends JpaRepository<Course, UUID> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    java.util.Optional<Course> findLockedById(UUID id);

    List<Course> findByUserId(UUID userId);

    boolean existsByIdAndUserId(UUID courseId, UUID userId);
}