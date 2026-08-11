-- =====================================================================
-- V7__Audit_Schema.sql
-- System audit trail: live audit_logs + monthly-partitioned archive.
-- Design: audit_logs is the active table written by the application
-- (AuditLog entity). Because the entity uses a single-column BIGSERIAL
-- PK, the live table cannot itself be partitioned by range (Postgres
-- requires the partition key in the PK). Instead, a partition_audit_logs()
-- function moves rows older than a retention window into
-- audit_logs_archive, which IS partitioned by month. A BRIN index on
-- the live table covers append-heavy time-slice scans.
-- =====================================================================

-- =========================================================================
-- AUDIT LOGS (live)
-- =========================================================================
-- Columns match the AuditLog entity exactly (required for Hibernate
-- ddl-auto: validate). action is the AuditAction enum stored as VARCHAR.
-- The composite idx_audit_entity supports "all changes to entity X"
-- investigations; idx_audit_user supports per-user trails.
-- =========================================================================
CREATE TABLE audit_logs (
    id            BIGSERIAL       PRIMARY KEY,
    user_id       BIGINT,
    user_name     VARCHAR(100),
    employee_id   BIGINT,
    employee_code VARCHAR(20),
    action        VARCHAR(20)     NOT NULL,
    entity_type   VARCHAR(50)     NOT NULL,
    entity_id     BIGINT,
    old_values    TEXT,
    new_values    TEXT,
    ip_address    VARCHAR(45),
    user_agent    VARCHAR(500),
    request_url   VARCHAR(500),
    http_method   VARCHAR(10),
    session_id    VARCHAR(100),
    module        VARCHAR(50),
    sub_module    VARCHAR(50),
    description   VARCHAR(500),
    status        VARCHAR(20),
    error_message TEXT,
    duration_ms   BIGINT,
    timestamp     TIMESTAMP       NOT NULL,
    -- BaseEntity audit columns
    created_at    TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP,
    created_by    VARCHAR(100),
    updated_by    VARCHAR(100),
    version       BIGINT,
    CONSTRAINT ck_audit_action CHECK (
        action IN ('CREATE','READ','UPDATE','DELETE','LOGIN','LOGOUT',
                   'LOGIN_FAILED','PASSWORD_CHANGE','PASSWORD_RESET',
                   'ACCESS_DENIED','EXPORT','IMPORT','APPROVE','REJECT','CANCEL')
    )
);

CREATE INDEX idx_audit_user      ON audit_logs(user_id);
CREATE INDEX idx_audit_entity    ON audit_logs(entity_type, entity_id);
CREATE INDEX idx_audit_action    ON audit_logs(action);
-- BRIN: audit_logs is append-only and queried by time range; BRIN gives
-- ~MB-sized summaries instead of one index entry per row.
CREATE INDEX idx_audit_timestamp ON audit_logs USING brin(timestamp);

-- =========================================================================
-- AUDIT LOGS ARCHIVE (monthly partitions)
-- =========================================================================
-- Parent table. id alone cannot be the PK (partitioning requires the
-- partition key in every unique constraint), so the PK is (id,
-- archived_at). Rows are inserted by partition_audit_logs() (V8), never
-- by the application directly.
-- =========================================================================
CREATE TABLE audit_logs_archive (
    id            BIGINT          NOT NULL,
    archived_at   TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    user_id       BIGINT,
    user_name     VARCHAR(100),
    employee_id   BIGINT,
    employee_code VARCHAR(20),
    action        VARCHAR(20)     NOT NULL,
    entity_type   VARCHAR(50)     NOT NULL,
    entity_id     BIGINT,
    old_values    TEXT,
    new_values    TEXT,
    ip_address    VARCHAR(45),
    user_agent    VARCHAR(500),
    request_url   VARCHAR(500),
    http_method   VARCHAR(10),
    session_id    VARCHAR(100),
    module        VARCHAR(50),
    sub_module    VARCHAR(50),
    description   VARCHAR(500),
    status        VARCHAR(20),
    error_message TEXT,
    duration_ms   BIGINT,
    timestamp     TIMESTAMP       NOT NULL,
    CONSTRAINT pk_audit_archive PRIMARY KEY (id, archived_at)
) PARTITION BY RANGE (archived_at);

-- Initial partitions: one per month starting 2026-08 through 2027-07.
-- Future partitions are created by partition_audit_logs() (V8), which a
-- scheduled job (pg_cron or the application scheduler) invokes monthly.
DO $$
DECLARE
    m DATE := DATE '2026-08-01';
    start_ts TIMESTAMP;
    end_ts   TIMESTAMP;
BEGIN
    FOR i IN 0..11 LOOP
        start_ts := (m + (i || ' months')::interval)::timestamp;
        end_ts   := (m + ((i + 1) || ' months')::interval)::timestamp;
        EXECUTE format(
            'CREATE TABLE IF NOT EXISTS audit_logs_archive_%s_%s
             PARTITION OF audit_logs_archive
             FOR VALUES FROM (%L) TO (%L)',
            to_char(start_ts, 'YYYY'), to_char(start_ts, 'MM'),
            start_ts, end_ts
        );
    END LOOP;
END $$;

COMMENT ON TABLE  audit_logs        IS 'Live audit trail written by the AuditLog entity';
COMMENT ON TABLE  audit_logs_archive IS 'Retained audit rows, partitioned monthly for cheap purge';
COMMENT ON COLUMN audit_logs.action IS 'AuditAction enum: CREATE/READ/UPDATE/DELETE/LOGIN/...';
