-- =====================================================================
-- V4__Leave_Schema.sql
-- Leave management: type config, holidays, balances, requests,
-- multi-level approvals.
-- Design: leave_types is a configurable lookup table (not a PG enum)
-- with per-type defaults (accrual, carry-forward, max consecutive).
-- leave_requests.leave_type enum column is denormalized for read-model
-- compatibility; a sync trigger keeps it consistent.
-- =====================================================================

-- =========================================================================
-- LEAVE TYPES (configurable lookup)
-- =========================================================================
-- Each row defines a leave category and its policy defaults. The `code`
-- column matches the domain enum values (CL, PL, SL, etc.) and is kept
-- in sync with leave_balances.leave_type / leave_requests.leave_type via
-- a trigger (V8). This replaces the hardcoded enum approach, making the
-- system extensible (e.g. comp-off, bereavement, work-from-home).
-- =========================================================================
CREATE TABLE leave_types (
    id                  BIGSERIAL       PRIMARY KEY,
    code                VARCHAR(10)     NOT NULL UNIQUE,
    name                VARCHAR(100)    NOT NULL,
    description         VARCHAR(500),
    is_paid             BOOLEAN         NOT NULL DEFAULT true,
    default_balance     INTEGER         NOT NULL DEFAULT 0,
    max_consecutive_days INTEGER,
    carry_forward_limit INTEGER         NOT NULL DEFAULT 0,
    accrual_rate        DECIMAL(5,2)    NOT NULL DEFAULT 0,
    requires_approval   BOOLEAN         NOT NULL DEFAULT true,
    min_notice_days     INTEGER         NOT NULL DEFAULT 0,
    is_active           BOOLEAN         NOT NULL DEFAULT true,
    color               VARCHAR(7),
    sort_order          INTEGER         NOT NULL DEFAULT 0,
    created_at          TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP,
    created_by          VARCHAR(100),
    updated_by          VARCHAR(100),
    version             BIGINT,
    CONSTRAINT ck_lt_default_balance  CHECK (default_balance >= 0),
    CONSTRAINT ck_lt_carry_forward    CHECK (carry_forward_limit >= 0),
    CONSTRAINT ck_lt_min_notice       CHECK (min_notice_days >= 0),
    CONSTRAINT ck_lt_max_consecutive  CHECK (
        max_consecutive_days IS NULL OR max_consecutive_days > 0
    )
);

COMMENT ON TABLE leave_types IS 'Configurable leave categories with policy defaults';

-- =========================================================================
-- HOLIDAYS
-- =========================================================================
-- Company-wide and regional holidays. holiday_date is UNIQUE to prevent
-- duplicate entries. is_recurring supports holidays that repeat annually
-- (e.g. Republic Day). Year partitioning is by the `year` column for
-- efficient annual leave-balance computation.
-- =========================================================================
CREATE TABLE holidays (
    id            BIGSERIAL       PRIMARY KEY,
    name          VARCHAR(200)    NOT NULL,
    holiday_date  DATE            NOT NULL UNIQUE,
    holiday_type  VARCHAR(50)     NOT NULL,
    description   TEXT,
    is_recurring  BOOLEAN         DEFAULT false,
    year          INTEGER         NOT NULL,
    active        BOOLEAN         NOT NULL DEFAULT true,
    created_at    TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP,
    created_by    VARCHAR(100),
    updated_by    VARCHAR(100),
    version       BIGINT,
    CONSTRAINT ck_holidays_type CHECK (
        holiday_type IN ('PUBLIC','NATIONAL','REGIONAL','OPTIONAL')
    ),
    CONSTRAINT ck_holidays_year CHECK (year BETWEEN 2020 AND 2099)
);

CREATE INDEX idx_holidays_year    ON holidays(year);
CREATE INDEX idx_holidays_type    ON holidays(holiday_type);

-- =========================================================================
-- LEAVE BALANCES
-- =========================================================================
-- Per-employee, per-leave-type, per-year balance ledger. `available` is
-- a derived column (opening+credited+carried_forward-used-pending-encashed)
-- maintained by the update_leave_balance procedure (V8) and application
-- logic. CHECK constraints enforce non-negative running totals.
-- unique (employee_id, leave_type_id, year) prevents duplicate rows.
-- =========================================================================
CREATE TABLE leave_balances (
    id                BIGSERIAL       PRIMARY KEY,
    employee_id       BIGINT          NOT NULL REFERENCES employees(id),
    leave_type_id     BIGINT          NOT NULL REFERENCES leave_types(id),
    leave_type        VARCHAR(10)     NOT NULL,
    year              INTEGER         NOT NULL,
    opening_balance   INTEGER         NOT NULL DEFAULT 0,
    credited          INTEGER         NOT NULL DEFAULT 0,
    used              INTEGER         NOT NULL DEFAULT 0,
    pending           INTEGER         NOT NULL DEFAULT 0,
    available         INTEGER         NOT NULL DEFAULT 0,
    carried_forward   INTEGER         NOT NULL DEFAULT 0,
    encashed          INTEGER         NOT NULL DEFAULT 0,
    lapsed            INTEGER         NOT NULL DEFAULT 0,
    last_updated      DATE,
    created_at        TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP,
    created_by        VARCHAR(100),
    updated_by        VARCHAR(100),
    version           BIGINT,
    CONSTRAINT uq_lb_emp_type_year UNIQUE (employee_id, leave_type_id, year),
    CONSTRAINT ck_lb_opening      CHECK (opening_balance >= 0),
    CONSTRAINT ck_lb_credited     CHECK (credited >= 0),
    CONSTRAINT ck_lb_used         CHECK (used >= 0),
    CONSTRAINT ck_lb_pending      CHECK (pending >= 0),
    CONSTRAINT ck_lb_available    CHECK (available >= 0),
    CONSTRAINT ck_lb_cf           CHECK (carried_forward >= 0),
    CONSTRAINT ck_lb_encashed     CHECK (encashed >= 0),
    CONSTRAINT ck_lb_lapsed       CHECK (lapsed >= 0),
    CONSTRAINT ck_lb_leave_type CHECK (
        leave_type IN ('CL','PL','SL','EL','ML','LWP','RH','OPTIONAL')
    )
);

CREATE INDEX idx_lb_employee ON leave_balances(employee_id);
CREATE INDEX idx_lb_year     ON leave_balances(year);

-- =========================================================================
-- LEAVE REQUESTS
-- =========================================================================
-- Employee leave applications. `approver_id` stores the CURRENT / FINAL
-- approver (denormalized for read-model convenience); the full multi-
-- level workflow is tracked in leave_request_approvals (child table).
-- is_half_day + half_day_type constrain partial-day leaves.
-- =========================================================================
CREATE TABLE leave_requests (
    id                    BIGSERIAL       PRIMARY KEY,
    employee_id           BIGINT          NOT NULL REFERENCES employees(id),
    leave_type_id         BIGINT          NOT NULL REFERENCES leave_types(id),
    leave_type            VARCHAR(10)     NOT NULL,
    start_date            DATE            NOT NULL,
    end_date              DATE            NOT NULL,
    total_days            INTEGER         NOT NULL,
    reason                VARCHAR(500),
    status                VARCHAR(20)     NOT NULL DEFAULT 'PENDING',
    approver_id           BIGINT          REFERENCES employees(id),
    approval_date         DATE,
    approval_remarks      VARCHAR(500),
    rejection_reason      VARCHAR(500),
    cancelled_at          DATE,
    cancelled_by          BIGINT,
    cancellation_reason   VARCHAR(500),
    contact_number        VARCHAR(20),
    address_during_leave  VARCHAR(500),
    is_half_day           BOOLEAN         DEFAULT false,
    half_day_type         VARCHAR(10),
    attachment_url        VARCHAR(500),
    created_at            TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at            TIMESTAMP,
    created_by            VARCHAR(100),
    updated_by            VARCHAR(100),
    version               BIGINT,
    CONSTRAINT ck_lr_dates       CHECK (end_date >= start_date),
    CONSTRAINT ck_lr_total_days  CHECK (total_days >= 1),
    CONSTRAINT ck_lr_status      CHECK (
        status IN ('PENDING','APPROVED','REJECTED','CANCELLED','WITHDRAWN')
    ),
    CONSTRAINT ck_lr_leave_type  CHECK (
        leave_type IN ('CL','PL','SL','EL','ML','LWP','RH','OPTIONAL')
    ),
    CONSTRAINT ck_lr_half_day_type CHECK (
        (is_half_day = false AND half_day_type IS NULL)
        OR (is_half_day = true AND half_day_type IN ('FIRST_HALF','SECOND_HALF'))
    )
);

CREATE INDEX idx_lr_employee_id   ON leave_requests(employee_id);
CREATE INDEX idx_lr_status        ON leave_requests(status);
CREATE INDEX idx_lr_start_date    ON leave_requests(start_date);
CREATE INDEX idx_lr_emp_dates     ON leave_requests(employee_id, start_date, end_date);
CREATE INDEX idx_lr_approver      ON leave_requests(approver_id);
CREATE INDEX idx_lr_leave_type    ON leave_requests(leave_type_id);

-- =========================================================================
-- LEAVE REQUEST APPROVALS (multi-level workflow)
-- =========================================================================
-- Append-only approval chain. Each row records one step: who approved
-- or rejected, at what level, and when. Enables N-level approval
-- workflows (manager → HR → director) without polluting the
-- leave_requests row. The leave_requests.approver_id always reflects
-- the current / final approver for read-model convenience.
-- =========================================================================
CREATE TABLE leave_request_approvals (
    id                BIGSERIAL       PRIMARY KEY,
    leave_request_id  BIGINT          NOT NULL REFERENCES leave_requests(id) ON DELETE CASCADE,
    approver_id       BIGINT          NOT NULL REFERENCES employees(id),
    level             INTEGER         NOT NULL,
    action            VARCHAR(20)     NOT NULL,
    remarks           VARCHAR(500),
    action_at         TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_lra_level  CHECK (level >= 1),
    CONSTRAINT ck_lra_action CHECK (
        action IN ('SUBMITTED','APPROVED','REJECTED','FORWARDED','RECALLED')
    )
);

CREATE INDEX idx_lra_request ON leave_request_approvals(leave_request_id);
CREATE INDEX idx_lra_approver ON leave_request_approvals(approver_id);

COMMENT ON TABLE leave_types            IS 'Configurable leave categories with policy defaults';
COMMENT ON TABLE leave_balances         IS 'Per-employee annual leave ledger';
COMMENT ON TABLE leave_requests         IS 'Leave applications with approval workflow';
COMMENT ON TABLE leave_request_approvals IS 'Multi-level approval chain (append-only)';
COMMENT ON TABLE holidays               IS 'Company-wide and regional holidays';
COMMENT ON COLUMN leave_balances.available IS 'Derived: opening+credited+cf-used-pending-encashed; maintained by procedure';
