-- =====================================================================
-- V2__Rbac_Auth_Schema.sql
-- Role-Based Access Control + authentication tables for SEMS
-- Tables: permissions, roles, role_permissions, users, user_roles,
--         password_reset_tokens, refresh_tokens
-- Design: users/employees are separate concerns (user = auth entity,
--         employee = HR domain entity). M:N via user_roles.
-- =====================================================================

-- =========================================================================
-- PERMISSIONS
-- =========================================================================
-- Granular RESOURCE:ACTION permissions. Checked at @PreAuthorize level
-- in Spring Security. resource_name/action columns are redundant with
-- the composite name but avoid string-splitting at query time.
-- =========================================================================
CREATE TABLE permissions (
    id            BIGSERIAL       PRIMARY KEY,
    name          VARCHAR(100)    NOT NULL UNIQUE,
    description   VARCHAR(200),
    resource_name VARCHAR(50),
    action        VARCHAR(20)
);

CREATE INDEX idx_permission_name ON permissions(name);

-- =========================================================================
-- ROLES
-- =========================================================================
-- Named role definitions (ADMIN, HR, MANAGER, EMPLOYEE, SUPER_ADMIN).
-- permissions are assigned via role_permissions (M:N).
-- =========================================================================
CREATE TABLE roles (
    id            BIGSERIAL       PRIMARY KEY,
    name          VARCHAR(50)     NOT NULL UNIQUE,
    description   VARCHAR(200),
    is_active     BOOLEAN         NOT NULL DEFAULT true,
    created_at    TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP,
    created_by    VARCHAR(100),
    updated_by    VARCHAR(100),
    version       BIGINT
);

-- =========================================================================
-- ROLE ↔ PERMISSIONS
-- =========================================================================
-- Composite PK on (role_id, permission_id) prevents duplicates;
-- ON DELETE CASCADE ensures cleanup when a role or permission is removed.
-- =========================================================================
CREATE TABLE role_permissions (
    role_id       BIGINT NOT NULL REFERENCES roles(id)      ON DELETE CASCADE,
    permission_id BIGINT NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

-- =========================================================================
-- USERS
-- =========================================================================
-- Auth entity separate from employees: an employee may not yet have a
-- user account (e.g. during onboarding); a user may have no employee
-- (e.g. external auditor — future). Soft-deleted to preserve login
-- audit trail. Spring Security fields (isEnabled, isAccountNonLocked,
-- etc.) are stored directly.
-- =========================================================================
CREATE TABLE users (
    id                        BIGSERIAL       PRIMARY KEY,
    username                  VARCHAR(50)     NOT NULL UNIQUE,
    password                  VARCHAR(255)    NOT NULL,
    email                     VARCHAR(100)    NOT NULL UNIQUE,
    employee_id               BIGINT          REFERENCES employees(id),
    is_enabled                BOOLEAN         NOT NULL DEFAULT true,
    is_account_non_expired    BOOLEAN         NOT NULL DEFAULT true,
    is_account_non_locked     BOOLEAN         NOT NULL DEFAULT true,
    is_credentials_non_expired BOOLEAN        NOT NULL DEFAULT true,
    last_login_at             TIMESTAMP,
    failed_login_attempts     INTEGER         NOT NULL DEFAULT 0,
    locked_until              TIMESTAMP,
    password_changed_at       TIMESTAMP,
    must_change_password      BOOLEAN         NOT NULL DEFAULT false,
    -- Soft-delete
    is_deleted                BOOLEAN         NOT NULL DEFAULT false,
    deleted_at                TIMESTAMP,
    deleted_by                VARCHAR(100),
    -- Audit
    created_at                TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                TIMESTAMP,
    created_by                VARCHAR(100),
    updated_by                VARCHAR(100),
    version                   BIGINT
);

CREATE INDEX idx_users_employee_id ON users(employee_id);

-- =========================================================================
-- USER ↔ ROLES
-- =========================================================================
CREATE TABLE user_roles (
    user_id BIGINT NOT NULL REFERENCES users(id)  ON DELETE CASCADE,
    role_id BIGINT NOT NULL REFERENCES roles(id)   ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

-- =========================================================================
-- PASSWORD RESET TOKENS
-- =========================================================================
-- Single-use tokens with expiry. Token is stored as plaintext for
-- verification at login time (short-lived, DB-level only). The `used`
-- flag prevents replay.
-- =========================================================================
CREATE TABLE password_reset_tokens (
    id          BIGSERIAL       PRIMARY KEY,
    token       VARCHAR(100)    NOT NULL UNIQUE,
    user_id     BIGINT          NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    expiry_date TIMESTAMP       NOT NULL,
    used        BOOLEAN         NOT NULL DEFAULT false,
    created_at  TIMESTAMP       DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_prt_user_id ON password_reset_tokens(user_id);
CREATE INDEX idx_prt_expiry  ON password_reset_tokens(expiry_date)
    WHERE used = false; -- partial index: only active tokens are time-sensitive

-- =========================================================================
-- REFRESH TOKENS
-- =========================================================================
-- JWT refresh-token store for rotation/revocation. token_hash is a
-- SHA-256 hex digest — never store plaintext tokens in the DB. The jti
-- claim links the DB row to the JWT for correlation in audit logs.
-- replaced_by points to the successor token (rotation audit trail).
-- =========================================================================
CREATE TABLE refresh_tokens (
    id            BIGSERIAL       PRIMARY KEY,
    user_id       BIGINT          NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash    CHAR(64)        NOT NULL UNIQUE,
    jti           VARCHAR(100)    NOT NULL UNIQUE,
    expires_at    TIMESTAMP       NOT NULL,
    revoked_at    TIMESTAMP,
    replaced_by   BIGINT,          -- self-ref added after table exists
    created_by_ip VARCHAR(45),
    user_agent    VARCHAR(255),
    created_at    TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_refresh_tokens_user     ON refresh_tokens(user_id);
CREATE INDEX idx_refresh_tokens_expiry   ON refresh_tokens(expires_at) WHERE revoked_at IS NULL;

-- Self-referencing FK for token rotation chain
ALTER TABLE refresh_tokens
    ADD CONSTRAINT fk_refresh_tokens_replaced_by
        FOREIGN KEY (replaced_by) REFERENCES refresh_tokens(id);

COMMENT ON TABLE  refresh_tokens    IS 'JWT refresh tokens (hashed); supports rotation & revocation';
COMMENT ON COLUMN refresh_tokens.token_hash IS 'SHA-256 hex of the bearer token; plaintext never persisted';
COMMENT ON COLUMN refresh_tokens.jti        IS 'JWT "jti" claim for audit correlation';
