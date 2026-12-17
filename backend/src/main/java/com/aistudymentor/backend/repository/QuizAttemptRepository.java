package com.aistudymentor.backend.repository;

import com.aistudymentor.backend.entity.QuizAttempt;
import com.aistudymentor.backend.entity.QuizAttemptStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface QuizAttemptRepository
        extends JpaRepository<QuizAttempt, UUID> {
    java.util.Optional<QuizAttempt> findByUserIdAndQuizIdAndSubmissionKey(
            UUID userId, UUID quizId, UUID submissionKey);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    java.util.Optional<QuizAttempt> findLockedById(UUID id);

    List<QuizAttempt> findByUserIdOrderByStartedAtDesc(
            UUID userId
    );

    @Query("""
        SELECT a
        FROM QuizAttempt a
        JOIN FETCH a.quiz q
        LEFT JOIN q.document d
        LEFT JOIN q.material m
        WHERE a.user.id = :userId
          AND a.status = :status
          AND (
              q.course.id = :courseId
              OR d.course.id = :courseId
              OR m.course.id = :courseId
          )
        ORDER BY a.submittedAt DESC
        """)
    List<QuizAttempt> findCourseHistory(
            @Param("userId") UUID userId,
            @Param("courseId") UUID courseId,
            @Param("status") QuizAttemptStatus status
    );
}
