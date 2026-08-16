package com.thdc.sems.domain.face.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Array;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/**
 * Canonical face profile per employee — stores the live-searchable vector
 * embedding via pgvector. One row per enrolled employee.
 * <p>
 * Does NOT extend BaseEntity because the V5 migration does not include
 * created_by / updated_by / version columns; BaseEntity validation
 * would break ddl-auto=validate in prod.
 * <p>
 * Employee.face_embedding_id is a cross-reference to this table's person_id.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Entity
@Table(name = "face_profiles", indexes = {
    @Index(name = "idx_fp_person_id", columnList = "person_id"),
    @Index(name = "idx_fp_status", columnList = "status"),
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FaceProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_id", nullable = false, unique = true)
    private Long employeeId;

    @Column(name = "person_id", nullable = false, unique = true, length = 100)
    private String personId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private FaceProfileStatus status = FaceProfileStatus.ACTIVE;

    /** L2-normalized 512-dim vector (InsightFace ArcFace); HNSW-indexed. */
    @JdbcTypeCode(SqlTypes.VECTOR)
    @Column(name = "embedding", nullable = false, columnDefinition = "vector(512)")
    @Array(length = 512)
    private float[] embedding;

    @Column(name = "embedding_dim", nullable = false)
    @Builder.Default
    private int embeddingDim = 512;

    @Enumerated(EnumType.STRING)
    @Column(name = "registration_source", length = 30)
    private RegistrationSource registrationSource;

    @Column(name = "registration_photo_url", length = 500)
    private String registrationPhotoUrl;

    @Column(name = "registered_by")
    private Long registeredById;

    @Column(name = "model_version", length = 50)
    private String modelVersion;

    @Column(name = "quality_score")
    private Double qualityScore;

    @Column(name = "det_score")
    private Double detScore;

    @Column(name = "enrolled_at")
    private LocalDateTime enrolledAt;

    @Column(name = "last_verified_at")
    private LocalDateTime lastVerifiedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // -----------------------------------------------------------------
    // Enums
    // -----------------------------------------------------------------

    public enum FaceProfileStatus {
        ACTIVE, INACTIVE, PENDING_VERIFICATION, REJECTED
    }

    public enum RegistrationSource {
        ENROLLMENT, RE_ENROLLMENT, MOBILE, DEVICE
    }
}
