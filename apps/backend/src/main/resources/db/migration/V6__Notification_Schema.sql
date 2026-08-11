-- =====================================================================
-- V6__Notification_Schema.sql
-- Notification system: delivery, per-user preferences, device tokens,
-- and reusable templates.
-- Design: notifications is the delivery log (multi-channel). Preferences
-- and templates support configurable routing and consistent messaging.
-- =====================================================================

-- =========================================================================
-- NOTIFICATION TEMPLATES
-- =========================================================================
-- Reusable message templates keyed by code. {placeholders} in subject/body
-- are resolved at send time by the application layer. Separating templates
-- from delivery lets content authors update messages without touching code.
-- =========================================================================
CREATE TABLE notification_templates (
    id          BIGSERIAL       PRIMARY KEY,
    code        VARCHAR(50)     NOT NULL UNIQUE,
    name        VARCHAR(100)    NOT NULL,
    channel     VARCHAR(20)     NOT NULL,
    subject     VARCHAR(200),
    body        TEXT            NOT NULL,
    is_active   BOOLEAN         NOT NULL DEFAULT true,
    created_at  TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP,
    created_by  VARCHAR(100),
    updated_by  VARCHAR(100),
    CONSTRAINT ck_nt_channel CHECK (
        channel IN ('IN_APP','EMAIL','SMS','PUSH')
    )
);

-- =========================================================================
-- NOTIFICATIONS (delivery log)
-- =========================================================================
-- One row per notification event. delivery_channel indicates the primary
-- channel (IN_APP is always written). The email_sent/sms_sent/push_sent
-- flags track per-channel delivery status for retry logic. reference_type
-- + reference_id enable polymorphic linking (e.g. type='LEAVE_REQUEST',
-- id=42).
-- =========================================================================
CREATE TABLE notifications (
    id                BIGSERIAL       PRIMARY KEY,
    user_id           BIGINT          NOT NULL REFERENCES users(id),
    employee_id       BIGINT          REFERENCES employees(id),
    title             VARCHAR(200)    NOT NULL,
    message           TEXT            NOT NULL,
    type              VARCHAR(30)     NOT NULL,
    status            VARCHAR(20)     NOT NULL DEFAULT 'UNREAD',
    reference_type    VARCHAR(50),
    reference_id      BIGINT,
    action_url        VARCHAR(500),
    sent_at           TIMESTAMP,
    read_at           TIMESTAMP,
    delivery_channel  VARCHAR(20)     DEFAULT 'IN_APP',
    email_sent        BOOLEAN         DEFAULT false,
    email_sent_at     TIMESTAMP,
    sms_sent          BOOLEAN         DEFAULT false,
    sms_sent_at       TIMESTAMP,
    push_sent         BOOLEAN         DEFAULT false,
    push_sent_at      TIMESTAMP,
    priority          VARCHAR(10)     DEFAULT 'NORMAL',
    expires_at        TIMESTAMP,
    created_at        TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP,
    created_by        VARCHAR(100),
    updated_by        VARCHAR(100),
    version           BIGINT,
    CONSTRAINT ck_notif_type CHECK (
        type IN ('LEAVE_REQUEST','LEAVE_APPROVED','LEAVE_REJECTED',
                 'ATTENDANCE_REGULARIZATION','ATTENDANCE_MARKED',
                 'PAYSLIP_GENERATED','POLICY_UPDATE','SYSTEM',
                 'ANNOUNCEMENT','REMINDER','ALERT')
    ),
    CONSTRAINT ck_notif_status CHECK (
        status IN ('UNREAD','READ','ARCHIVED','DELETED')
    ),
    CONSTRAINT ck_notif_channel CHECK (
        delivery_channel IN ('IN_APP','EMAIL','SMS','PUSH')
    ),
    CONSTRAINT ck_notif_priority CHECK (
        priority IN ('LOW','NORMAL','HIGH','URGENT')
    )
);

-- Composite index: user inbox query (user_id + status + created_at DESC)
-- is the hottest notification query; this index is a covering index for
-- the typical "fetch my unread" API call.
CREATE INDEX idx_notif_user_status_created
    ON notifications(user_id, status, created_at DESC);
CREATE INDEX idx_notif_type    ON notifications(type);
CREATE INDEX idx_notif_user    ON notifications(user_id);

-- =========================================================================
-- NOTIFICATION PREFERENCES
-- =========================================================================
-- Per-user, per-type, per-channel opt-in/out. A missing row means
-- "use system default" (all channels enabled). Explicit row means
-- user chose.
-- =========================================================================
CREATE TABLE notification_preferences (
    id          BIGSERIAL       PRIMARY KEY,
    user_id     BIGINT          NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type        VARCHAR(30)     NOT NULL,
    channel     VARCHAR(20)     NOT NULL,
    enabled     BOOLEAN         NOT NULL DEFAULT true,
    updated_at  TIMESTAMP,
    CONSTRAINT uq_np_user_type_channel UNIQUE (user_id, type, channel),
    CONSTRAINT ck_np_channel CHECK (
        channel IN ('IN_APP','EMAIL','SMS','PUSH')
    )
);

CREATE INDEX idx_np_user ON notification_preferences(user_id);

-- =========================================================================
-- NOTIFICATION DEVICE TOKENS
-- =========================================================================
-- Push delivery target registry. Each row represents one device
-- (mobile app, web browser). is_active supports token rotation and
-- de-registration without deleting history.
-- =========================================================================
CREATE TABLE notification_device_tokens (
    id          BIGSERIAL       PRIMARY KEY,
    user_id     BIGINT          NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    device_id   VARCHAR(100),
    platform    VARCHAR(20)     NOT NULL,
    push_token  TEXT            NOT NULL,
    is_active   BOOLEAN         NOT NULL DEFAULT true,
    last_seen_at TIMESTAMP,
    created_at  TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP,
    CONSTRAINT ck_ndt_platform CHECK (
        platform IN ('ANDROID','IOS','WEB','DESKTOP')
    )
);

CREATE UNIQUE INDEX idx_ndt_token_unique ON notification_device_tokens(push_token)
    WHERE is_active = true;
CREATE INDEX idx_ndt_user ON notification_device_tokens(user_id);

COMMENT ON TABLE  notifications              IS 'Multi-channel notification delivery log';
COMMENT ON TABLE  notification_preferences   IS 'Per-user opt-in/out by type and channel';
COMMENT ON TABLE  notification_device_tokens IS 'Push delivery target registry';
COMMENT ON TABLE  notification_templates     IS 'Reusable notification message templates';
COMMENT ON COLUMN notifications.reference_type IS 'Polymorphic entity type for link (e.g. LEAVE_REQUEST)';
COMMENT ON COLUMN notifications.reference_id   IS 'Polymorphic entity ID for link';
