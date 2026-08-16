package com.thdc.sems.domain.face.service;

import com.thdc.sems.application.dto.response.FaceStatusResponse;
import com.thdc.sems.application.dto.response.FaceVerifyResponse;

/**
 * Service for face enrollment, status, and matching operations.
 * Delegates AI inference to the FastAPI AI service via {@code FaceClient}.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
public interface FaceRecognitionService {

    /**
     * Get the face registration status for an employee.
     *
     * @param employeeId the employee ID
     * @return face status (faceRegistered=false if not enrolled)
     */
    FaceStatusResponse getFaceStatus(Long employeeId);

    /**
     * Enroll (register) a face for an employee. Calls the AI service
     * to register and returns the canonical embedding, then persists the
     * FaceProfile and FaceEmbedding records.
     *
     * @param employeeId         the employee ID
     * @param imageBytes         the face image as raw bytes
     * @param registrationSource optional source tag (ENROLLMENT, MOBILE, etc.)
     * @return updated face status
     */
    FaceStatusResponse enrollFace(Long employeeId, byte[] imageBytes, String registrationSource);

    /**
     * Delete the face registration for an employee — removes from
     * the AI service and deletes the local FaceProfile record.
     *
     * @param employeeId the employee ID
     */
    void deleteFaceRegistration(Long employeeId);

    /**
     * Match a face image against all enrolled faces.
     *
     * @param imageBytes the face image as raw bytes
     * @param threshold  optional match threshold override
     * @return match result with candidates
     */
    FaceVerifyResponse matchFace(byte[] imageBytes, Double threshold);
}
