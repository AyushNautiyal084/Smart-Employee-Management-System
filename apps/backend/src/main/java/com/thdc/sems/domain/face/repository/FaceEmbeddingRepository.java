package com.thdc.sems.domain.face.repository;

import com.thdc.sems.domain.face.model.FaceEmbedding;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for the {@code face_embeddings} table.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Repository
public interface FaceEmbeddingRepository extends JpaRepository<FaceEmbedding, Long> {

    List<FaceEmbedding> findByEmployeeId(Long employeeId);

    List<FaceEmbedding> findByFaceProfileId(Long faceProfileId);

    Optional<FaceEmbedding> findFirstByEmployeeIdOrderByCapturedAtDesc(Long employeeId);

    Optional<FaceEmbedding> findFirstByFaceProfileIdOrderByCapturedAtDesc(Long faceProfileId);

    boolean existsByEmployeeId(Long employeeId);

    boolean existsByFaceProfileId(Long faceProfileId);
}