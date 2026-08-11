-- =====================================================================
-- V5__Face_Recognition_Schema.sql
-- Face recognition: profiles (canonical embeddings for search),
-- enrollment history, and verification attempt audit log.
-- Requires: pgvector extension for vector search.
-- Design: employees.face_embedding_id (V1) is a cross-reference to
-- face_profiles.person_id; the actual vector lives here for HNSW
-- approximate-nearest-neighbor search via pgvector.
-- =====================================================================

-- pgvector extension (requires pgvector/pgvector:pg16 image)
CREATE EXTENSION IF NOT EXISTS vector;

-- =========================================================================
-- FACE PROFILES (canonical record per employee)
-- =========================================================================
-- One row per enrolled employee. Stores the CURRENT canonical embedding
-- for live search. The embedding is L2-normalized (512-dim for InsightFace
-- ArcFace). model_version tracks which AI model produced the embedding;
-- cross-model comparisons are invalid.
-- =========================================================================
CREATE TABLE face_profiles (
    id                  BIGSERIAL       PRIMARY KEY,
    employee_id         BIGINT          NOT NULL UNIQUE REFERENCES employees(id) ON DELETE CASCADE,
    person_id           VARCHAR(100)    NOT NULL UNIQUE,
    status              VARCHAR(20)     NOT NULL DEFAULT 'ACTIVE',
    embedding           vector(512)     NOT NULL,
    embedding_dim       INTEGER         NOT NULL DEFAULT 512,
    registration_source VARCHAR(30),
    registration_photo_url VARCHAR(500),
    registered_by       BIGINT          REFERENCES users(id),
    model_version       VARCHAR(50),
    quality_score       DOUBLE PRECISION,
    det_score           DOUBLE PRECISION,
    enrolled_at         TIMESTAMP,
    last_verified_at    TIMESTAMP,
    created_at          TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP,
    CONSTRAINT ck_fp_status CHECK (
        status IN ('ACTIVE','INACTIVE','PENDING_VERIFICATION','REJECTED')
    ),
    CONSTRAINT ck_fp_source CHECK (
        registration_source IS NULL OR
        registration_source IN ('ENROLLMENT','RE_ENROLLMENT','MOBILE','DEVICE')
    ),
    CONSTRAINT ck_fp_embedding_dim CHECK (embedding_dim > 0),
    CONSTRAINT ck_fp_quality CHECK (
        quality_score IS NULL OR (quality_score >= 0 AND quality_score <= 1)
    )
);

-- HNSW index for approximate cosine nearest-neighbor search
-- m=16, ef_construction=64 are standard starting parameters for ~1k
-- faces. Increase m for larger galleries; ef_construction trades
-- build time for search accuracy.
CREATE INDEX idx_fp_embedding_hnsw ON face_profiles
    USING hnsw (embedding vector_cosine_ops)
    WITH (m = 16, ef_construction = 64);

CREATE INDEX idx_fp_person_id   ON face_profiles(person_id);
CREATE INDEX idx_fp_status      ON face_profiles(status);

-- =========================================================================
-- FACE EMBEDDINGS (enrollment history)
-- =========================================================================
-- Append-only audit trail of every embedding enrolled or updated.
-- Kept for: (1) re-enrollment provenance, (2) model-migration tracking
-- when upgrading to a new InsightFace/ArcFace model version, and
-- (3) forensic review of false positives/negatives.
-- =========================================================================
CREATE TABLE face_embeddings (
    id                BIGSERIAL       PRIMARY KEY,
    face_profile_id   BIGINT          NOT NULL REFERENCES face_profiles(id) ON DELETE CASCADE,
    employee_id       BIGINT          NOT NULL REFERENCES employees(id),
    embedding         vector(512)     NOT NULL,
    model_version     VARCHAR(50),
    image_url         VARCHAR(500),
    reason            VARCHAR(100)    NOT NULL DEFAULT 'INITIAL',
    captured_at       TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by        VARCHAR(100),
    CONSTRAINT ck_fe_reason CHECK (
        reason IN ('INITIAL','RE_ENROLL','QUALITY_IMPROVEMENT','MODEL_MIGRATION','MANUAL')
    )
);

CREATE INDEX idx_fe_profile_id ON face_embeddings(face_profile_id);
CREATE INDEX idx_fe_employee   ON face_embeddings(employee_id);

-- =========================================================================
-- FACE VERIFICATION ATTEMPTS
-- =========================================================================
-- Immutable audit log of every face-match attempt (check-in or standalone
-- verification). Records both the match result AND liveness detection
-- outcome. Acceptance is determined by: score >= threshold AND liveness
-- passed. This table is the forensic basis for false-match investigations.
-- =========================================================================
CREATE TABLE face_verification_attempts (
    id                  BIGSERIAL       PRIMARY KEY,
    employee_id         BIGINT          NOT NULL REFERENCES employees(id),
    attendance_id       BIGINT          REFERENCES attendance(id),
    attendance_event_id BIGINT,
    matched_person_id   VARCHAR(100),
    match_score         DOUBLE PRECISION NOT NULL,
    threshold           DOUBLE PRECISION NOT NULL,
    accepted            BOOLEAN         NOT NULL,
    liveness_passed     BOOLEAN,
    liveness_score      DOUBLE PRECISION,
    liveness_verdict    VARCHAR(50),
    image_url           VARCHAR(500),
    method              VARCHAR(20)     NOT NULL DEFAULT 'FACE_RECOGNITION',
    device_id           VARCHAR(100),
    ip_address          VARCHAR(45),
    attempted_at        TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by          VARCHAR(100),
    CONSTRAINT ck_fva_method CHECK (
        method IN ('FACE_RECOGNITION','BIOMETRIC','FACE_LIVENESS')
    ),
    CONSTRAINT ck_fva_liveness_verdict CHECK (
        liveness_verdict IS NULL OR
        liveness_verdict IN ('REAL','SPOOFED','UNCERTAIN','REPLAY_ATTACK','SCREEN_ATTACK')
    )
);

CREATE INDEX idx_fva_employee    ON face_verification_attempts(employee_id);
CREATE INDEX idx_fva_attendance  ON face_verification_attempts(attendance_id);
CREATE INDEX idx_fva_attempted   ON face_verification_attempts(attempted_at);
CREATE INDEX idx_fva_accepted    ON face_verification_attempts(accepted);

COMMENT ON TABLE  face_profiles              IS 'Canonical face profile per employee; stores live-searchable embedding';
COMMENT ON TABLE  face_embeddings            IS 'Append-only enrollment history for provenance & model migration';
COMMENT ON TABLE  face_verification_attempts  IS 'Immutable audit log of every face-match + liveness check';
COMMENT ON COLUMN face_profiles.embedding    IS 'L2-normalized 512-dim vector (InsightFace ArcFace); HNSW-indexed';
COMMENT ON COLUMN face_profiles.model_version IS 'AI model that produced the embedding (cross-model comparisons invalid)';
