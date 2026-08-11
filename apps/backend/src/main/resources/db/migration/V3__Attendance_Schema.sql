-- =====================================================================
-- V3__Attendance_Schema.sql
-- Attendance tracking: shifts, devices, daily records, punch events,
-- and regularization requests.
-- Design: attendance is the DAILY AGGREGATE row (one per employee/day);
-- attendance_events are the immutable punch log (supports multiple
-- check-ins, breaks, re-entries). regularization_id FK is deferred.
-- =====================================================================

-- =========================================================================
-- SHIFTS
-- =========================================================================
-- Work-shift definitions. A shift defines the expected working window,
-- grace periods, and break duration. Multiple departments can share a
-- shift. is_overnight flags shifts like 22:00–06:00 that cross midnight.
-- =========================================================================
CREATE TABLE shifts (
    id                            BIGSERIAL       PRIMARY KEY,
    shift_code                    VARCHAR(20)     NOT NULL UNIQUE,
    name                          VARCHAR(100)    NOT NULL,
    start_time                    TIME            NOT NULL,
    end_time                      TIME            NOT NULL,
    is_overnight                  BOOLEAN         NOT NULL DEFAULT false,
    grace_period_minutes          INTEGER         NOT NULL DEFAULT 0,
    late_threshold_minutes        INTEGER         NOT NULL DEFAULT 15,
    early_departure_threshold_minutes INTEGER      NOT NULL DEFAULT 15,
    break_duration_minutes        INTEGER         NOT NULL DEFAULT 0,
    is_active                     BOOLEAN         NOT NULL DEFAULT true,
    created_at                    TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                    TIMESTAMP,
    created_by                    VARCHAR(100),
    updated_by                    VARCHAR(100),
    version                       BIGINT,
    CONSTRAINT ck_shifts_time_range CHECK (
        is_overnight = true OR start_time != end_time
    ),
    CONSTRAINT ck_shifts_grace CHECK (grace_period_minutes >= 0),
    CONSTRAINT ck_shifts_break CHECK (break_duration_minutes >= 0)
);

-- =========================================================================
-- ATTENDANCE DEVICES
-- =========================================================================
-- Registered biometric / face / card readers. Tracks location, type,
-- and last heartbeat for device-health monitoring.
-- =========================================================================
CREATE TABLE attendance_devices (
    id                  BIGSERIAL       PRIMARY KEY,
    device_code         VARCHAR(50)     NOT NULL UNIQUE,
    name                VARCHAR(100)    NOT NULL,
    device_type         VARCHAR(30)     NOT NULL,
    location            VARCHAR(200),
    is_active           BOOLEAN         NOT NULL DEFAULT true,
    last_heartbeat_at   TIMESTAMP,
    created_at          TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP,
    created_by          VARCHAR(100),
    updated_by          VARCHAR(100),
    version             BIGINT,
    CONSTRAINT ck_att_dev_type CHECK (device_type IN ('BIOMETRIC','FACE','CARD','GPS'))
);

CREATE INDEX idx_att_dev_type   ON attendance_devices(device_type);
CREATE INDEX idx_att_dev_active ON attendance_devices(is_active);

-- =========================================================================
-- ATTENDANCE (daily aggregate)
-- =========================================================================
-- One row per (employee, attendance_date). The daily record is
-- maintained by the application layer (or triggers) from attendance-
-- Events. regularization_id FK is added AFTER attendance_regularizations
-- is created (circular FK).
-- =========================================================================
CREATE TABLE attendance (
    id                        BIGSERIAL       PRIMARY KEY,
    employee_id               BIGINT          NOT NULL REFERENCES employees(id),
    attendance_date           DATE            NOT NULL,
    shift_id                  BIGINT          REFERENCES shifts(id),
    -- Check-in / check-out fields
    check_in_time             TIME,
    check_out_time            TIME,
    check_in_method           VARCHAR(20),
    check_out_method          VARCHAR(20),
    check_in_location         VARCHAR(200),
    check_out_location        VARCHAR(200),
    check_in_latitude         DOUBLE PRECISION,
    check_in_longitude        DOUBLE PRECISION,
    check_out_latitude        DOUBLE PRECISION,
    check_out_longitude       DOUBLE PRECISION,
    check_in_photo_url        VARCHAR(500),
    check_out_photo_url       VARCHAR(500),
    -- Status & computed fields
    status                    VARCHAR(20)     NOT NULL DEFAULT 'ABSENT',
    working_hours             DOUBLE PRECISION,
    overtime_hours            DOUBLE PRECISION,
    is_late                   BOOLEAN         NOT NULL DEFAULT false,
    late_minutes              INTEGER,
    is_early_departure        BOOLEAN         NOT NULL DEFAULT false,
    early_departure_minutes   INTEGER,
    -- Day classification
    is_holiday                BOOLEAN         DEFAULT false,
    is_weekend                BOOLEAN         DEFAULT false,
    remarks                   VARCHAR(500),
    -- Regularization
    is_regularized            BOOLEAN         DEFAULT false,
    regularization_id         BIGINT,          -- FK added below
    -- Device & face recognition
    device_id                 VARCHAR(100),
    face_confidence_score     DOUBLE PRECISION,
    -- Audit
    created_at                TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                TIMESTAMP,
    created_by                VARCHAR(100),
    updated_by                VARCHAR(100),
    version                   BIGINT,
    -- Unique constraint: one aggregate row per employee per day
    CONSTRAINT uq_attendance_employee_date UNIQUE (employee_id, attendance_date),
    -- Check constraints
    CONSTRAINT ck_attendance_status CHECK (
        status IN ('PRESENT','ABSENT','HALF_DAY','LATE','EARLY_DEPARTURE',
                   'ON_LEAVE','HOLIDAY','WEEKEND','WORK_FROM_HOME')
    ),
    CONSTRAINT ck_attendance_check_in_method CHECK (
        check_in_method IS NULL OR
        check_in_method IN ('BIOMETRIC','FACE_RECOGNITION','CARD','MANUAL','MOBILE','GPS','NFC','QR')
    ),
    CONSTRAINT ck_attendance_check_out_method CHECK (
        check_out_method IS NULL OR
        check_out_method IN ('BIOMETRIC','FACE_RECOGNITION','CARD','MANUAL','MOBILE','GPS','NFC','QR')
    ),
    CONSTRAINT ck_attendance_working_hours CHECK (
        working_hours IS NULL OR working_hours >= 0
    ),
    CONSTRAINT ck_attendance_overtime_hours CHECK (
        overtime_hours IS NULL OR overtime_hours >= 0
    ),
    CONSTRAINT ck_attendance_late_minutes CHECK (
        late_minutes IS NULL OR late_minutes >= 0
    ),
    CONSTRAINT ck_attendance_early_minutes CHECK (
        early_departure_minutes IS NULL OR early_departure_minutes >= 0
    ),
    CONSTRAINT ck_attendance_latitude_in CHECK (
        (check_in_latitude  IS NULL) OR (check_in_latitude  BETWEEN -90 AND 90)
    ),
    CONSTRAINT ck_attendance_latitude_out CHECK (
        (check_out_latitude IS NULL) OR (check_out_latitude BETWEEN -90 AND 90)
    ),
    CONSTRAINT ck_attendance_longitude_in CHECK (
        (check_in_longitude  IS NULL) OR (check_in_longitude  BETWEEN -180 AND 180)
    ),
    CONSTRAINT ck_attendance_longitude_out CHECK (
        (check_out_longitude IS NULL) OR (check_out_longitude BETWEEN -180 AND 180)
    )
);

CREATE INDEX idx_attendance_date      ON attendance(attendance_date);
CREATE INDEX idx_attendance_status    ON attendance(status);
CREATE INDEX idx_attendance_shift     ON attendance(shift_id);

-- =========================================================================
-- ATTENDANCE EVENTS (punch log)
-- =========================================================================
-- Immutable append-only log of every punch action (check-in, check-out,
-- break-in, break-out). Supports multiple events per day and provides
-- an audit trail. The daily attendance row is derived from these events.
-- =========================================================================
CREATE TABLE attendance_events (
    id                  BIGSERIAL       PRIMARY KEY,
    attendance_id       BIGINT          NOT NULL REFERENCES attendance(id) ON DELETE CASCADE,
    employee_id         BIGINT          NOT NULL REFERENCES employees(id),
    event_time          TIMESTAMP       NOT NULL,
    event_type          VARCHAR(20)     NOT NULL,
    method              VARCHAR(20)     NOT NULL,
    device_id           BIGINT          REFERENCES attendance_devices(id),
    device_identifier   VARCHAR(100),
    latitude            DOUBLE PRECISION,
    longitude           DOUBLE PRECISION,
    photo_url           VARCHAR(500),
    face_verified       BOOLEAN         DEFAULT false,
    face_confidence     DOUBLE PRECISION,
    face_person_id      VARCHAR(100),
    source              VARCHAR(20)     DEFAULT 'DEVICE',
    ip_address          VARCHAR(45),
    created_at          TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_ae_event_type CHECK (
        event_type IN ('CHECK_IN','CHECK_OUT','BREAK_IN','BREAK_OUT')
    ),
    CONSTRAINT ck_ae_method CHECK (
        method IN ('BIOMETRIC','FACE_RECOGNITION','CARD','MANUAL','MOBILE','GPS','NFC','QR')
    ),
    CONSTRAINT ck_ae_source CHECK (
        source IN ('MOBILE','DEVICE','PORTAL','API')
    ),
    CONSTRAINT ck_ae_latitude CHECK (
        latitude IS NULL OR latitude BETWEEN -90 AND 90
    ),
    CONSTRAINT ck_ae_longitude CHECK (
        longitude IS NULL OR longitude BETWEEN -180 AND 180
    )
);

CREATE INDEX idx_ae_attendance   ON attendance_events(attendance_id);
CREATE INDEX idx_ae_employee_time ON attendance_events(employee_id, event_time);
CREATE INDEX idx_ae_type         ON attendance_events(event_type);

-- =========================================================================
-- ATTENDANCE REGULARIZATIONS
-- =========================================================================
-- Requests to correct attendance (missing check-in, wrong status, etc.).
-- Each request references the affected attendance row and goes through
-- an approval workflow. An attendance row's is_regularized flag is set
-- once the request is APPROVED.
-- =========================================================================
CREATE TABLE attendance_regularizations (
    id                BIGSERIAL       PRIMARY KEY,
    attendance_id     BIGINT          NOT NULL REFERENCES attendance(id) ON DELETE CASCADE,
    employee_id       BIGINT          NOT NULL REFERENCES employees(id),
    requested_status  VARCHAR(20)     NOT NULL,
    reason            VARCHAR(500)    NOT NULL,
    evidence_url      VARCHAR(500),
    status            VARCHAR(20)     NOT NULL DEFAULT 'PENDING',
    approver_id       BIGINT          REFERENCES employees(id),
    approver_remarks  VARCHAR(500),
    decided_at        TIMESTAMP,
    created_at        TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP,
    created_by        VARCHAR(100),
    updated_by        VARCHAR(100),
    version           BIGINT,
    CONSTRAINT ck_ar_requested_status CHECK (
        requested_status IN ('PRESENT','HALF_DAY','LATE','EARLY_DEPARTURE',
                             'WORK_FROM_HOME','ABSENT')
    ),
    CONSTRAINT ck_ar_status CHECK (
        status IN ('PENDING','APPROVED','REJECTED','CANCELLED')
    )
);

CREATE INDEX idx_ar_employee  ON attendance_regularizations(employee_id);
CREATE INDEX idx_ar_status    ON attendance_regularizations(status);
CREATE INDEX idx_ar_attendance ON attendance_regularizations(attendance_id);

-- =========================================================================
-- DEFERRED FK: attendance.regularization_id → attendance_regularizations
-- =========================================================================
ALTER TABLE attendance
    ADD CONSTRAINT fk_attendance_regularization
        FOREIGN KEY (regularization_id) REFERENCES attendance_regularizations(id);

COMMENT ON TABLE  attendance              IS 'Daily attendance aggregate; one row per employee per day';
COMMENT ON TABLE  attendance_events       IS 'Immutable punch event log (check-in/out, breaks)';
COMMENT ON TABLE  attendance_regularizations IS 'Attendance correction requests with approval workflow';
COMMENT ON TABLE  shifts                  IS 'Work-shift definitions (timing, grace, breaks)';
COMMENT ON TABLE  attendance_devices      IS 'Registered biometric/face/card readers';
