
package com.aistudymentor.backend.repository;

import com.aistudymentor.backend.entity.StudyMaterial;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface StudyMaterialRepository
        extends JpaRepository<StudyMaterial, UUID> {

    List<StudyMaterial> findByCourseIdOrderByCreatedAtDesc(
            UUID courseId
    );
}
