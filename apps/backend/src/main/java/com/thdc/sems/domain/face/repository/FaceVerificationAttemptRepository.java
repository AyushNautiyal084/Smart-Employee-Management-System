package com.thdc.sems.domain.face.repository;

import com.thdc.sems.domain.face.model.FaceVerificationAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository for the {@code face_verification_attempts} audit table.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Repository
public interface FaceVerificationAttemptRepository extends JpaRepository<FaceVerificationAttempt, Long> {

    List<FaceVerificationAttempt> findByEmployeeIdOrderByAttemptedAtDesc(Long employeeId);

    long countByEmployeeIdAndAcceptedTrue(Long employeeId);
}
