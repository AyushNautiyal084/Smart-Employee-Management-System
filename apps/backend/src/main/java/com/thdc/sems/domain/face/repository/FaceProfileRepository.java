package com.thdc.sems.domain.face.repository;

import com.thdc.sems.domain.face.model.FaceProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository for the {@code face_profiles} table.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Repository
public interface FaceProfileRepository extends JpaRepository<FaceProfile, Long> {

    Optional<FaceProfile> findByEmployeeId(Long employeeId);

    Optional<FaceProfile> findByPersonId(String personId);

    boolean existsByEmployeeId(Long employeeId);
}
