
package com.aistudymentor.backend.repository;

import com.aistudymentor.backend.entity.DocumentChunk;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DocumentChunkRepository
        extends JpaRepository<DocumentChunk, UUID> {
    @org.springframework.data.jpa.repository.Query("""
        select c.document.id as documentId, count(c) as total
        from DocumentChunk c where c.document.course.id = :courseId group by c.document.id
        """)
    List<DocumentCount> counts(UUID courseId);

    interface DocumentCount {
        UUID getDocumentId();
        long getTotal();
    }


    List<DocumentChunk> findByDocumentIdOrderByChunkIndexAsc(
            UUID documentId
    );
}
