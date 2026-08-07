-- V3__Create_Functions_And_Procedures.sql
-- Create stored procedures and functions for SEMS
-- Author: SEMS Team
-- Version: 1.0.0

-- Function to update employee count in departments
CREATE OR REPLACE FUNCTION update_department_employee_count()
RETURNS TRIGGER AS $$
BEGIN
    IF TG_OP = 'INSERT' AND NEW.department_id IS NOT NULL AND NEW.is_deleted = false THEN
        UPDATE departments
        SET employee_count = employee_count + 1
        WHERE id = NEW.department_id;
    ELSIF TG_OP = 'UPDATE' AND OLD.department_id != NEW.department_id THEN
        IF OLD.department_id IS NOT NULL THEN
            UPDATE departments
            SET employee_count = GREATEST(employee_count - 1, 0)
            WHERE id = OLD.department_id;
        END IF;
        IF NEW.department_id IS NOT NULL AND NEW.is_deleted = false THEN
            UPDATE departments
            SET employee_count = employee_count + 1
            WHERE id = NEW.department_id;
        END IF;
    ELSIF TG_OP = 'UPDATE' AND NEW.is_deleted = true AND OLD.is_deleted = false THEN
        IF NEW.department_id IS NOT NULL THEN
            UPDATE departments
            SET employee_count = GREATEST(employee_count - 1, 0)
            WHERE id = NEW.department_id;
        END IF;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Trigger for employee count update
DROP TRIGGER IF EXISTS trigger_update_department_count ON employees;
CREATE TRIGGER trigger_update_department_count
AFTER INSERT OR UPDATE ON employees
FOR EACH ROW
EXECUTE FUNCTION update_department_employee_count();

-- Function to calculate leave balance
CREATE OR REPLACE FUNCTION calculate_leave_balance(
    p_employee_id BIGINT,
    p_leave_type leave_type,
    p_year INTEGER
)
RETURNS INTEGER AS $$
DECLARE
    v_balance INTEGER;
BEGIN
    SELECT available INTO v_balance
    FROM leave_balances
    WHERE employee_id = p_employee_id
      AND leave_type = p_leave_type
      AND year = p_year;

    RETURN COALESCE(v_balance, 0);
END;
$$ LANGUAGE plpgsql;

-- Function to check overlapping leave requests
CREATE OR REPLACE FUNCTION check_overlapping_leaves(
    p_employee_id BIGINT,
    p_start_date DATE,
    p_end_date DATE,
    p_exclude_id BIGINT DEFAULT NULL
)
RETURNS BOOLEAN AS $$
DECLARE
    v_count INTEGER;
BEGIN
    SELECT COUNT(*) INTO v_count
    FROM leave_requests
    WHERE employee_id = p_employee_id
      AND status IN ('PENDING', 'APPROVED')
      AND (id != p_exclude_id OR p_exclude_id IS NULL)
      AND (
        (start_date BETWEEN p_start_date AND p_end_date)
        OR (end_date BETWEEN p_start_date AND p_end_date)
        OR (start_date <= p_start_date AND end_date >= p_end_date)
      );

    RETURN v_count > 0;
END;
$$ LANGUAGE plpgsql;

-- Function to get employee attendance summary
CREATE OR REPLACE FUNCTION get_employee_attendance_summary(
    p_employee_id BIGINT,
    p_start_date DATE,
    p_end_date DATE
)
RETURNS TABLE (
    total_days BIGINT,
    present_days BIGINT,
    absent_days BIGINT,
    late_days BIGINT,
    half_days BIGINT,
    leave_days BIGINT,
    total_working_hours DOUBLE PRECISION
) AS $$
BEGIN
    RETURN QUERY
    SELECT
        COUNT(*) AS total_days,
        COUNT(*) FILTER (WHERE status = 'PRESENT') AS present_days,
        COUNT(*) FILTER (WHERE status = 'ABSENT') AS absent_days,
        COUNT(*) FILTER (WHERE status = 'LATE' OR is_late = true) AS late_days,
        COUNT(*) FILTER (WHERE status = 'HALF_DAY') AS half_days,
        COUNT(*) FILTER (WHERE status = 'ON_LEAVE') AS leave_days,
        COALESCE(SUM(working_hours), 0) AS total_working_hours
    FROM attendance
    WHERE employee_id = p_employee_id
      AND attendance_date BETWEEN p_start_date AND p_end_date;
END;
$$ LANGUAGE plpgsql;

-- Function to generate employee code
CREATE OR REPLACE FUNCTION generate_employee_code(
    p_department_code VARCHAR
)
RETURNS VARCHAR AS $$
DECLARE
    v_code VARCHAR(20);
    v_sequence INTEGER;
BEGIN
    SELECT COALESCE(MAX(CAST(SUBSTRING(employee_code FROM 8 FOR 4) AS INTEGER)), 0) + 1
    INTO v_sequence
    FROM employees
    WHERE employee_code LIKE p_department_code || '%';

    v_code := p_department_code || LPAD(v_sequence::TEXT, 4, '0');

    RETURN v_code;
END;
$$ LANGUAGE plpgsql;

-- Procedure to update leave balance
CREATE OR REPLACE PROCEDURE update_leave_balance(
    p_employee_id BIGINT,
    p_leave_type leave_type,
    p_year INTEGER,
    p_days INTEGER,
    p_operation VARCHAR
)
LANGUAGE plpgsql
AS $$
BEGIN
    IF p_operation = 'CREDIT' THEN
        INSERT INTO leave_balances (employee_id, leave_type_id, leave_type, year, opening_balance, credited, available)
        VALUES (p_employee_id, 0, p_leave_type, p_year, p_days, p_days, p_days)
        ON CONFLICT (employee_id, leave_type_id, year)
        DO UPDATE SET
            credited = leave_balances.credited + p_days,
            available = leave_balances.available + p_days;
    ELSIF p_operation = 'DEBIT' THEN
        UPDATE leave_balances
        SET used = used + p_days,
            available = available - p_days
        WHERE employee_id = p_employee_id
          AND leave_type = p_leave_type
          AND year = p_year;
    ELSIF p_operation = 'REVERSE' THEN
        UPDATE leave_balances
        SET used = GREATEST(used - p_days, 0),
            available = available + p_days
        WHERE employee_id = p_employee_id
          AND leave_type = p_leave_type
          AND year = p_year;
    END IF;
END;
$$;

-- Function to calculate years of service
CREATE OR REPLACE FUNCTION calculate_years_of_service(
    p_employee_id BIGINT
)
RETURNS DECIMAL AS $$
DECLARE
    v_joining_date DATE;
    v_years DECIMAL;
BEGIN
    SELECT date_of_joining INTO v_joining_date
    FROM employees
    WHERE id = p_employee_id;

    IF v_joining_date IS NULL THEN
        RETURN 0;
    END IF;

    v_years := EXTRACT(YEAR FROM AGE(CURRENT_DATE, v_joining_date)) +
               EXTRACT(MONTH FROM AGE(CURRENT_DATE, v_joining_date)) / 12.0;

    RETURN ROUND(v_years, 2);
END;
$$ LANGUAGE plpgsql;

-- View for active employees with details
CREATE OR REPLACE VIEW vw_active_employees AS
SELECT
    e.id,
    e.employee_code,
    e.first_name,
    e.last_name,
    e.email,
    e.phone,
    e.status,
    d.name AS department_name,
    des.name AS designation_name,
    e.date_of_joining,
    e.face_registered
FROM employees e
LEFT JOIN departments d ON e.department_id = d.id
LEFT JOIN designations des ON e.designation_id = des.id
WHERE e.is_deleted = false AND e.status = 'ACTIVE';

-- View for attendance summary
CREATE OR REPLACE VIEW vw_attendance_summary AS
SELECT
    a.employee_id,
    e.employee_code,
    e.first_name,
    e.last_name,
    d.name AS department_name,
    a.attendance_date,
    a.status,
    a.check_in_time,
    a.check_out_time,
    a.working_hours,
    a.is_late
FROM attendance a
JOIN employees e ON a.employee_id = e.id
LEFT JOIN departments d ON e.department_id = d.id;

-- View for leave summary
CREATE OR REPLACE VIEW vw_leave_summary AS
SELECT
    lr.id,
    lr.employee_id,
    e.employee_code,
    e.first_name,
    e.last_name,
    d.name AS department_name,
    lr.leave_type,
    lr.start_date,
    lr.end_date,
    lr.total_days,
    lr.status,
    lr.reason,
    approver.first_name || ' ' || approver.last_name AS approver_name
FROM leave_requests lr
JOIN employees e ON lr.employee_id = e.id
LEFT JOIN departments d ON e.department_id = d.id
LEFT JOIN employees approver ON lr.approver_id = approver.id;

-- Grant permissions (adjust as needed for production)
-- GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO sems_user;
-- GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO sems_user;
-- GRANT ALL PRIVILEGES ON ALL FUNCTIONS IN SCHEMA public TO sems_user;
