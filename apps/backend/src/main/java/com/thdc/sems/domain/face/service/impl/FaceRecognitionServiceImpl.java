package com.thdc.sems.domain.face.service.impl;

import com.thdc.sems.application.dto.response.FaceStatusResponse;
import com.thdc.sems.application.dto.response.FaceVerifyResponse;
import com.thdc.sems.domain.common.exception.BusinessRuleViolationException;
import com.thdc.sems.domain.common.exception.EntityNotFoundException;
import com.thdc.sems.domain.common.exception.FaceRecognitionException;
import com.thdc.sems.domain.employee.model.Employee;
import com.thdc.sems.domain.employee.repository.EmployeeRepository;
import com.thdc.sems.domain.face.model.FaceEmbedding;
import com.thdc.sems.domain.face.model.FaceProfile;
import com.thdc.sems.domain.face.repository.FaceEmbeddingRepository;
import com.thdc.sems.domain.face.repository.FaceProfileRepository;
import com.thdc.sems.domain.face.service.FaceRecognitionService;
import com.thdc.sems.infrastructure.client.FaceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Implementation of {@link FaceRecognitionService}.
 * <p>
 * The AI service (FastAPI) owns the canonical vector store. The Java
 * backend persists metadata + enrollment/verification audit rows to
 * the V5 tables and tracks the face_registered flag on Employee.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FaceRecognitionServiceImpl implements FaceRecognitionService {

    private final FaceClient faceClient;
    private final EmployeeRepository employeeRepository;
    private final FaceProfileRepository faceProfileRepository;
    private final FaceEmbeddingRepository faceEmbeddingRepository;

    // -----------------------------------------------------------------
    // GET status
    // -----------------------------------------------------------------

    @Override
    public FaceStatusResponse getFaceStatus(Long employeeId) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EntityNotFoundException("Employee", employeeId));

        FaceProfile profile = faceProfileRepository.findByEmployeeId(employeeId).orElse(null);

        return buildStatus(employee, profile);
    }

    // -----------------------------------------------------------------
    // ENROLL
    // -----------------------------------------------------------------

    @Override
    @Transactional
    public FaceStatusResponse enrollFace(Long employeeId, byte[] imageBytes, String registrationSource) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EntityNotFoundException("Employee", employeeId));

        if (Boolean.TRUE.equals(employee.getFaceRegistered())) {
            throw new BusinessRuleViolationException(
                    "Employee " + employeeId + " already has a face registered. Remove it first.");
        }

        String personId = "EMP-" + employee.getEmployeeCode();
        log.info("Enrolling face for employee {} (personId={})", employeeId, personId);

        // 1. Register with AI service
        FaceClient.RegisterResult registerResult = faceClient.registerFace(personId, imageBytes);
        log.info("AI register: personId={}, created={}, embeddingDim={}",
                registerResult.personId(), registerResult.created(), registerResult.embeddingDim());

        // 2. Retrieve the canonical embedding back from the AI service
        //    (needed for the NOT NULL vector column in face_profiles)
        FaceClient.FaceRecord faceRecord = faceClient.getFace(personId, true);
        if (faceRecord.embedding() == null) {
            throw new FaceRecognitionException("AI service returned no embedding for " + personId);
        }
        float[] embedding = faceRecord.embedding();

        // 3. Persist FaceProfile (canonical embedding for HNSW search)
        FaceProfile faceProfile = FaceProfile.builder()
                .employeeId(employeeId)
                .personId(personId)
                .status(FaceProfile.FaceProfileStatus.ACTIVE)
                .embedding(embedding)
                .embeddingDim(embedding.length)
                .registrationSource(
                        registrationSource != null
                                ? FaceProfile.RegistrationSource.valueOf(registrationSource)
                                : FaceProfile.RegistrationSource.ENROLLMENT)
                .modelVersion("insightface-arcface-r100")
                .enrolledAt(LocalDateTime.now())
                .build();
        faceProfileRepository.save(faceProfile);

        // 4. Persist FaceEmbedding audit record
        FaceEmbedding faceEmbedding = FaceEmbedding.builder()
                .faceProfileId(faceProfile.getId())
                .employeeId(employeeId)
                .embedding(embedding)
                .modelVersion("insightface-arcface-r100")
                .reason(FaceEmbedding.EmbeddingReason.INITIAL)
                .build();
        faceEmbeddingRepository.save(faceEmbedding);

        // 5. Update Employee flags
        employee.setFaceRegistered(true);
        employee.setFaceRegisteredAt(LocalDateTime.now());
        employee.setFaceEmbeddingId(personId);
        employeeRepository.save(employee);

        log.info("Face enrolled for employee {} — personId={}", employeeId, personId);
        return buildStatus(employee, faceProfile);
    }

    // -----------------------------------------------------------------
    // DELETE
    // -----------------------------------------------------------------

    @Override
    @Transactional
    public void deleteFaceRegistration(Long employeeId) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EntityNotFoundException("Employee", employeeId));

        if (!Boolean.TRUE.equals(employee.getFaceRegistered())) {
            throw new BusinessRuleViolationException("Employee " + employeeId + " has no face registered.");
        }

        String personId = employee.getFaceEmbeddingId();

        // 1. Remove from AI service
        try {
            faceClient.deleteFace(personId);
            log.info("Deleted face from AI service: personId={}", personId);
        } catch (FaceRecognitionException ex) {
            log.warn("Failed to delete from AI service (proceeding with local cleanup): {}", ex.getMessage());
        }

        // 2. Delete FaceProfile (cascades to face_embeddings via FK)
        faceProfileRepository.findByPersonId(personId)
                .ifPresent(faceProfileRepository::delete);

        // 3. Update Employee
        employee.setFaceRegistered(false);
        employee.setFaceRegisteredAt(null);
        employee.setFaceEmbeddingId(null);
        employeeRepository.save(employee);

        log.info("Face registration removed for employee {} — personId={}", employeeId, personId);
    }

    // -----------------------------------------------------------------
    // MATCH
    // -----------------------------------------------------------------

    @Override
    public FaceVerifyResponse matchFace(byte[] imageBytes, Double threshold) {
        FaceClient.MatchResult result = faceClient.matchFace(imageBytes, threshold, 5);

        List<FaceVerifyResponse.Candidate> candidates = result.candidates() != null
                ? result.candidates().stream()
                        .map(c -> new FaceVerifyResponse.Candidate(c.personId(), c.score()))
                        .toList()
                : List.of();

        return FaceVerifyResponse.builder()
                .matched(result.matched())
                .matchedPersonId(result.topCandidate() != null ? result.topCandidate().personId() : null)
                .matchScore(result.topCandidate() != null ? result.topCandidate().score() : null)
                .threshold(result.threshold())
                .candidates(candidates)
                .build();
    }

    // -----------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------

    private FaceStatusResponse buildStatus(Employee employee, FaceProfile profile) {
        FaceStatusResponse.FaceStatusResponseBuilder builder = FaceStatusResponse.builder()
                .employeeId(employee.getId())
                .faceRegistered(Boolean.TRUE.equals(employee.getFaceRegistered()));

        if (profile != null) {
            builder.personId(profile.getPersonId())
                   .status(profile.getStatus().name())
                   .enrolledAt(profile.getEnrolledAt())
                   .lastVerifiedAt(profile.getLastVerifiedAt())
                   .embeddingDim(profile.getEmbeddingDim())
                   .qualityScore(profile.getQualityScore());
        }
        return builder.build();
    }
}
