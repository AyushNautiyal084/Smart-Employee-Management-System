package com.thdc.sems.domain.face.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Immutable audit log of every face-match + liveness check attempt.
 * Records both the match result and liveness detection outcome.
 * <p>
 * Does NOT extend BaseEntity — the V5 migration does not include
 * created_at / updated_at / version columns on this table.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Entity
@Table(name = "face_verification_attempts", indexes = {
    @Index(name = "idx_fva_employee", columnList = "employee_id"),
    @Index(name = "idx_fva_attendance", columnList = "attendance_id"),
    @Index(name = "idx_fva_attempted", columnList = "attempted_at"),
    @Index(name = "idx_fva_accepted", columnList = "accepted"),
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FaceVerificationAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(name = "attendance_id")
    private Long attendanceId;

    @Column(name = "attendance_event_id")
    private Long attendanceEventId;

    @Column(name = "matched_person_id", length = 100)
    private String matchedPersonId;

    @Column(name = "match_score", nullable = false)
    private Double matchScore;

    @Column(nullable = false)
    private Double threshold;

    @Column(nullable = false)
    private Boolean accepted;

    @Column(name = "liveness_passed")
    private Boolean livenessPassed;

    @Column(name = "liveness_score")
    private Double livenessScore;

    @Column(name = "liveness_verdict", length = 50)
    private String livenessVerdict;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private VerificationMethod method = VerificationMethod.FACE_RECOGNITION;

    @Column(name = "device_id", length = 100)
    private String deviceId;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @CreationTimestamp
    @Column(name = "attempted_at", nullable = false, updatable = false)
    private LocalDateTime attemptedAt;

    @Column(name = "created_by", length = 100)
    private String createdBy;

    // -----------------------------------------------------------------
    // Enums
    // -----------------------------------------------------------------

    public enum VerificationMethod {
        FACE_RECOGNITION, BIOMETRIC, FACE_LIVENESS
    }
}
