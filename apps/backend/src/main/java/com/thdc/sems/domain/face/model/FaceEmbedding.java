package com.thdc.sems.domain.face.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Array;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/**
 * Append-only audit trail of every embedding enrolled or updated.
 * Used for re-enrollment provenance, model-migration tracking, and
 * forensic review of false matches.
 * <p>
 * Does NOT extend BaseEntity — the V5 migration does not have the
 * created_at / updated_at / version columns on this table; embedding
 * is a vector(512) NOT NULL via pgvector.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Entity
@Table(name = "face_embeddings", indexes = {
    @Index(name = "idx_fe_profile_id", columnList = "face_profile_id"),
    @Index(name = "idx_fe_employee", columnList = "employee_id"),
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FaceEmbedding {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "face_profile_id", nullable = false)
    private Long faceProfileId;

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @JdbcTypeCode(SqlTypes.VECTOR)
    @Column(name = "embedding", nullable = false, columnDefinition = "vector(512)")
    @Array(length = 512)
    private float[] embedding;

    @Column(name = "model_version", length = 50)
    private String modelVersion;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 100)
    @Builder.Default
    private EmbeddingReason reason = EmbeddingReason.INITIAL;

    @CreationTimestamp
    @Column(name = "captured_at", nullable = false, updatable = false)
    private LocalDateTime capturedAt;

    @Column(name = "created_by", length = 100)
    private String createdBy;

    // -----------------------------------------------------------------
    // Enums
    // -----------------------------------------------------------------

    public enum EmbeddingReason {
        INITIAL, RE_ENROLL, QUALITY_IMPROVEMENT, MODEL_MIGRATION, MANUAL
    }
}
