package com.aistudymentor.backend.repository;

import com.aistudymentor.backend.entity.Document;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface DocumentRepository
        extends JpaRepository<Document, UUID> {

    List<Document> findByCourseIdOrderByCreatedAtDesc(
            UUID courseId
    );

    @Query("""
            SELECT COUNT(d) > 0
            FROM Document d
            WHERE d.id = :documentId
              AND d.course.user.id = :userId
            """)
    boolean existsByIdAndOwnerId(
            @Param("documentId") UUID documentId,
            @Param("userId") UUID userId
    );
}