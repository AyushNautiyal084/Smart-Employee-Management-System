-- =====================================================================
-- V8__Functions_Views_Triggers.sql
-- Database logic: generated identifiers, audit archive, leave balance
-- ledger, overlap prevention, denormalized counters, and read-model views.
-- Design: enforce invariants in the DB where the application cannot be
-- trusted (overlap, balance non-negativity, leave-type sync). Views keep
-- the hottest reporting queries out of the ORM.
-- =====================================================================

-- =========================================================================
-- EMPLOYEE CODE SEQUENCE + GENERATOR
-- =========================================================================
-- Codes are THDC + zero-padded sequence (THDC01000...). The loop re-checks
-- uniqueness in case a code was assigned out-of-band.
-- =========================================================================
CREATE SEQUENCE employee_code_seq START 1000;

CREATE OR REPLACE FUNCTION generate_employee_code()
RETURNS VARCHAR(20)
LANGUAGE plpgsql
AS $$
DECLARE
    v_code VARCHAR(20);
    v_exists INTEGER;
BEGIN
    LOOP
        v_code := 'THDC' || LPAD(nextval('employee_code_seq')::text, 5, '0');
        SELECT COUNT(*) INTO v_exists FROM employees WHERE employee_code = v_code;
        EXIT WHEN v_exists = 0;
    END LOOP;
    RETURN v_code;
END;
$$;

-- =========================================================================
-- YEARS OF SERVICE
-- =========================================================================
-- Computed against date_of_leaving if set, else today. Returned as decimal
-- years (365.25-day basis) for reports and leave entitlement rules.
-- =========================================================================
CREATE OR REPLACE FUNCTION calculate_years_of_service(p_employee_id BIGINT)
RETURNS NUMERIC(5,2)
LANGUAGE plpgsql
AS $$
DECLARE
    v_joining DATE;
    v_end     DATE;
BEGIN
    SELECT date_of_joining, COALESCE(date_of_leaving, CURRENT_DATE)
      INTO v_joining, v_end
      FROM employees
     WHERE id = p_employee_id;

    IF v_joining IS NULL THEN
        RETURN NULL;
    END IF;
    RETURN ROUND((v_end - v_joining) / 365.25, 2);
END;
$$;

-- =========================================================================
-- DEPARTMENT EMPLOYEE COUNT (denormalized counter)
-- =========================================================================
-- Keeps departments.employee_count accurate on insert / department
-- transfer / soft-delete / un-delete / physical delete. Soft-deleted
-- employees do not count toward the figure.
-- =========================================================================
CREATE OR REPLACE FUNCTION update_department_employee_count()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    old_active BOOLEAN;
    new_active BOOLEAN;
BEGIN
    IF TG_OP = 'DELETE' THEN
        IF NOT OLD.is_deleted AND OLD.department_id IS NOT NULL THEN
            UPDATE departments
               SET employee_count = GREATEST(employee_count - 1, 0)
             WHERE id = OLD.department_id;
        END IF;
        RETURN OLD;
    END IF;

    new_active := NOT NEW.is_deleted;
    IF TG_OP = 'INSERT' THEN
        IF new_active AND NEW.department_id IS NOT NULL THEN
            UPDATE departments SET employee_count = employee_count + 1
             WHERE id = NEW.department_id;
        END IF;
        RETURN NEW;
    END IF;

    -- UPDATE
    old_active := NOT OLD.is_deleted;
    IF NEW.department_id IS DISTINCT FROM OLD.department_id THEN
        IF old_active AND OLD.department_id IS NOT NULL THEN
            UPDATE departments
               SET employee_count = GREATEST(employee_count - 1, 0)
             WHERE id = OLD.department_id;
        END IF;
        IF new_active AND NEW.department_id IS NOT NULL THEN
            UPDATE departments SET employee_count = employee_count + 1
             WHERE id = NEW.department_id;
        END IF;
    ELSIF NEW.is_deleted IS DISTINCT FROM OLD.is_deleted
      AND NEW.department_id IS NOT NULL THEN
        IF old_active THEN
            UPDATE departments
               SET employee_count = GREATEST(employee_count - 1, 0)
             WHERE id = NEW.department_id;
        ELSE
            UPDATE departments SET employee_count = employee_count + 1
             WHERE id = NEW.department_id;
        END IF;
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_emp_dept_count
    AFTER INSERT OR UPDATE OF department_id, is_deleted OR DELETE ON employees
    FOR EACH ROW EXECUTE FUNCTION update_department_employee_count();

-- =========================================================================
-- LEAVE TYPE CODE SYNC
-- =========================================================================
-- leave_requests.leave_type / leave_balances.leave_type are denormalized
-- copies of leave_types.code for read-model compatibility. This trigger
-- keeps them consistent whenever leave_type_id is set or changed.
-- =========================================================================
CREATE OR REPLACE FUNCTION sync_leave_type_code()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    SELECT code INTO NEW.leave_type
      FROM leave_types
     WHERE id = NEW.leave_type_id;

    IF NEW.leave_type IS NULL THEN
        RAISE EXCEPTION 'Invalid leave_type_id %', NEW.leave_type_id;
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_lr_sync_leave_type
    BEFORE INSERT OR UPDATE OF leave_type_id ON leave_requests
    FOR EACH ROW EXECUTE FUNCTION sync_leave_type_code();

CREATE TRIGGER trg_lb_sync_leave_type
    BEFORE INSERT OR UPDATE OF leave_type_id ON leave_balances
    FOR EACH ROW EXECUTE FUNCTION sync_leave_type_code();

-- =========================================================================
-- OVERLAPPING LEAVE PREVENTION
-- =========================================================================
-- A PENDING or APPROVED request that intersects the new/updated date range
-- blocks the write. Physical delete is allowed (that is how a mistake is
-- undone); status transitions to CANCELLED/WITHDRAWN clear the way first.
-- =========================================================================
CREATE OR REPLACE FUNCTION check_overlapping_leaves()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_overlaps BIGINT;
BEGIN
    IF NEW.status IN ('CANCELLED','WITHDRAWN') THEN
        RETURN NEW; -- inert requests never conflict
    END IF;

    SELECT COUNT(*) INTO v_overlaps
      FROM leave_requests
     WHERE employee_id  = NEW.employee_id
       AND status       IN ('PENDING','APPROVED')
       AND id IS DISTINCT FROM NEW.id
       AND NOT (NEW.start_date > end_date OR NEW.end_date < start_date);

    IF v_overlaps > 0 THEN
        RAISE EXCEPTION 'Employee % already has overlapping leave for % to %',
            NEW.employee_id, NEW.start_date, NEW.end_date
        USING ERRCODE = 'P0001';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_lr_no_overlap
    BEFORE INSERT OR UPDATE OF start_date, end_date, status ON leave_requests
    FOR EACH ROW EXECUTE FUNCTION check_overlapping_leaves();

-- =========================================================================
-- LEAVE BALANCE LEDGER
-- =========================================================================
-- available is a derived column:
--   opening + credited + carried_forward - used - pending - encashed
-- calculate_leave_balance(p_balance_id) recomputes it from components;
-- update_leave_balance(...) applies one atomic adjustment and recomputes.
-- COALESCE(p_x, <current>) means an omitted argument leaves the column
-- untouched. Results are clamped at 0; a negative figure signals that a
-- reconciliation is required, so the function returns the pre-clamp value
-- in a diagnostic RAISE-free way is not possible here — callers should
-- inspect the returned row.
-- =========================================================================
CREATE OR REPLACE FUNCTION calculate_leave_balance(p_balance_id BIGINT)
RETURNS INTEGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_available INTEGER;
BEGIN
    SELECT opening_balance + credited + carried_forward
           - used - pending - encashed
      INTO v_available
      FROM leave_balances
     WHERE id = p_balance_id;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Leave balance % not found', p_balance_id;
    END IF;
    RETURN v_available;
END;
$$;

CREATE OR REPLACE FUNCTION update_leave_balance(
    p_balance_id      BIGINT,
    p_opening_balance INTEGER DEFAULT NULL,
    p_credited        INTEGER DEFAULT NULL,
    p_used            INTEGER DEFAULT NULL,
    p_pending         INTEGER DEFAULT NULL,
    p_carried_forward INTEGER DEFAULT NULL,
    p_encashed        INTEGER DEFAULT NULL,
    p_lapsed          INTEGER DEFAULT NULL
) RETURNS leave_balances
LANGUAGE plpgsql
AS $$
DECLARE
    v_row leave_balances%ROWTYPE;
BEGIN
    UPDATE leave_balances
       SET opening_balance = COALESCE(p_opening_balance, opening_balance),
           credited        = COALESCE(p_credited,        credited),
           used            = COALESCE(p_used,            used),
           pending         = COALESCE(p_pending,         pending),
           carried_forward = COALESCE(p_carried_forward, carried_forward),
           encashed        = COALESCE(p_encashed,        encashed),
           lapsed          = COALESCE(p_lapsed,          lapsed),
           available       = GREATEST(
                 COALESCE(p_opening_balance, opening_balance)
               + COALESCE(p_credited,        credited)
               + COALESCE(p_carried_forward, carried_forward)
               - COALESCE(p_used,            used)
               - COALESCE(p_pending,         pending)
               - COALESCE(p_encashed,        encashed), 0),
           last_updated    = CURRENT_DATE,
           updated_at      = CURRENT_TIMESTAMP
     WHERE id = p_balance_id
     RETURNING * INTO v_row;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Leave balance % not found', p_balance_id;
    END IF;
    RETURN v_row;
END;
$$;

-- =========================================================================
-- EMPLOYEE ATTENDANCE SUMMARY (function-based report)
-- =========================================================================
CREATE OR REPLACE FUNCTION get_employee_attendance_summary(
    p_employee_id BIGINT,
    p_from DATE,
    p_to   DATE
) RETURNS TABLE (
    employee_id          BIGINT,
    total_days           BIGINT,
    present_days         BIGINT,
    late_days            BIGINT,
    early_departure_days BIGINT,
    absent_days          BIGINT,
    on_leave_days        BIGINT,
    total_working_hours  NUMERIC
) LANGUAGE plpgsql
AS $$
BEGIN
    RETURN QUERY
    SELECT
        a.employee_id,
        COUNT(*)::BIGINT,
        COUNT(*) FILTER (WHERE a.status IN ('PRESENT','LATE','EARLY_DEPARTURE','WORK_FROM_HOME'))::BIGINT,
        COUNT(*) FILTER (WHERE a.is_late)::BIGINT,
        COUNT(*) FILTER (WHERE a.is_early_departure)::BIGINT,
        COUNT(*) FILTER (WHERE a.status = 'ABSENT')::BIGINT,
        COUNT(*) FILTER (WHERE a.status = 'ON_LEAVE')::BIGINT,
        COALESCE(SUM(a.working_hours), 0)::NUMERIC
    FROM attendance a
    WHERE a.employee_id = p_employee_id
      AND a.attendance_date BETWEEN p_from AND p_to
    GROUP BY a.employee_id;
END;
$$;

-- =========================================================================
-- AUDIT ARCHIVAL
-- =========================================================================
-- Moves audit_logs rows older than the retention window into the monthly
-- partitioned archive and guarantees the next month's partition exists.
-- Returns the number of rows moved. Call from a scheduled job monthly.
-- =========================================================================
CREATE OR REPLACE FUNCTION partition_audit_logs(p_retention_months INTEGER DEFAULT 24)
RETURNS INTEGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_moved  INTEGER;
    v_cutoff TIMESTAMP := CURRENT_TIMESTAMP - (p_retention_months || ' months')::interval;
    v_month  TIMESTAMP := date_trunc('month', CURRENT_TIMESTAMP);
    v_next   TIMESTAMP := v_month + interval '1 month';
BEGIN
    WITH moved AS (
        DELETE FROM audit_logs
         WHERE timestamp < v_cutoff
         RETURNING *
    )
    INSERT INTO audit_logs_archive (
        id, archived_at, user_id, user_name, employee_id, employee_code,
        action, entity_type, entity_id, old_values, new_values,
        ip_address, user_agent, request_url, http_method, session_id,
        module, sub_module, description, status, error_message,
        duration_ms, timestamp
    )
    SELECT
        id, CURRENT_TIMESTAMP, user_id, user_name, employee_id, employee_code,
        action, entity_type, entity_id, old_values, new_values,
        ip_address, user_agent, request_url, http_method, session_id,
        module, sub_module, description, status, error_message,
        duration_ms, timestamp
      FROM moved;

    GET DIAGNOSTICS v_moved = ROW_COUNT;

    EXECUTE format(
        'CREATE TABLE IF NOT EXISTS audit_logs_archive_%s_%s
         PARTITION OF audit_logs_archive
         FOR VALUES FROM (%L) TO (%L)',
        to_char(v_next, 'YYYY'), to_char(v_next, 'MM'),
        v_next, v_next + interval '1 month'
    );

    RETURN v_moved;
END;
$$;

-- =========================================================================
-- READ-MODEL VIEWS
-- =========================================================================

-- Active employees with joined department / designation / manager.
CREATE OR REPLACE VIEW vw_active_employees AS
SELECT
    e.id,
    e.employee_code,
    e.first_name,
    e.middle_name,
    e.last_name,
    CONCAT_WS(' ', e.first_name, e.middle_name, e.last_name) AS full_name,
    e.email,
    e.phone,
    e.gender,
    e.date_of_birth,
    e.date_of_joining,
    e.status,
    e.employment_type,
    e.department_id,
    d.department_code,
    d.name AS department_name,
    e.designation_id,
    ds.name AS designation_name,
    ds.grade,
    e.reporting_manager_id
FROM employees e
LEFT JOIN departments  d  ON d.id  = e.department_id
LEFT JOIN designations ds ON ds.id = e.designation_id
WHERE e.is_deleted = false;

-- Per-employee per-month attendance rollup.
CREATE OR REPLACE VIEW vw_attendance_summary AS
SELECT
    a.employee_id,
    e.employee_code,
    CONCAT_WS(' ', e.first_name, e.middle_name, e.last_name) AS full_name,
    DATE_TRUNC('month', a.attendance_date)::date AS month,
    COUNT(*)                                                                AS working_days,
    COUNT(*) FILTER (WHERE a.status IN ('PRESENT','LATE','EARLY_DEPARTURE','WORK_FROM_HOME')) AS present_days,
    COUNT(*) FILTER (WHERE a.is_late)                                       AS late_days,
    COUNT(*) FILTER (WHERE a.is_early_departure)                            AS early_departure_days,
    COUNT(*) FILTER (WHERE a.status = 'ABSENT')                             AS absent_days,
    COUNT(*) FILTER (WHERE a.status = 'ON_LEAVE')                           AS on_leave_days,
    COUNT(*) FILTER (WHERE a.is_holiday)                                    AS holiday_days,
    COUNT(*) FILTER (WHERE a.is_weekend)                                    AS weekend_days,
    COALESCE(ROUND(SUM(a.working_hours)::numeric, 2), 0)                    AS total_hours,
    COALESCE(ROUND(SUM(a.overtime_hours)::numeric, 2), 0)                   AS total_overtime_hours
FROM attendance a
JOIN employees e ON e.id = a.employee_id
WHERE e.is_deleted = false
GROUP BY a.employee_id, e.employee_code, e.first_name, e.middle_name, e.last_name,
         DATE_TRUNC('month', a.attendance_date);

-- Per-employee per-leave-type annual rollup.
CREATE OR REPLACE VIEW vw_leave_summary AS
SELECT
    lr.employee_id,
    e.employee_code,
    CONCAT_WS(' ', e.first_name, e.middle_name, e.last_name) AS full_name,
    lr.leave_type,
    lt.name AS leave_type_name,
    EXTRACT(YEAR FROM lr.start_date)::int AS year,
    COUNT(*)                                              AS total_requests,
    SUM(lr.total_days)                                    AS total_days,
    COUNT(*) FILTER (WHERE lr.status = 'PENDING')         AS pending_requests,
    COUNT(*) FILTER (WHERE lr.status = 'APPROVED')        AS approved_requests,
    COUNT(*) FILTER (WHERE lr.status = 'REJECTED')        AS rejected_requests,
    SUM(lr.total_days) FILTER (WHERE lr.status = 'APPROVED') AS approved_days
FROM leave_requests lr
JOIN employees e    ON e.id  = lr.employee_id
LEFT JOIN leave_types lt ON lt.id = lr.leave_type_id
WHERE e.is_deleted = false
GROUP BY lr.employee_id, e.employee_code, e.first_name, e.middle_name, e.last_name,
         lr.leave_type, lt.name, EXTRACT(YEAR FROM lr.start_date);

COMMENT ON FUNCTION generate_employee_code() IS 'THDC + zero-padded sequence (THDC01000...)';
COMMENT ON FUNCTION update_department_employee_count() IS 'Maintains departments.employee_count on employee lifecycle changes';
COMMENT ON FUNCTION sync_leave_type_code() IS 'Copies leave_types.code into denormalized leave_type column';
COMMENT ON FUNCTION check_overlapping_leaves() IS 'Rejects PENDING/APPROVED leave requests that overlap an existing one';
COMMENT ON FUNCTION update_leave_balance IS 'Atomic leave ledger adjustment + available recomputation';
COMMENT ON FUNCTION partition_audit_logs(p_retention_months INTEGER) IS 'Archives expired audit rows and creates the next monthly partition';
