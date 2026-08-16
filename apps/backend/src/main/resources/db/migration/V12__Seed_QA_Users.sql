-- =====================================================================
-- V12__Seed_QA_Users.sql
--
-- Fixes the bootstrap admin credentials (admin/Admin@123 vs admin123)
-- to match documented behavior (docs/api.md, docs/deployment/DOCKER.md,
-- docker-compose.yml) and seeds four role-specific QA users with linked
-- employee profiles for the Postman collection, k6 performance tests,
-- and security tests.
--
-- All inserts are idempotent (ON CONFLICT DO NOTHING / WHERE NOT EXISTS).
-- =====================================================================

-- =========================================================================
-- 1. FIX ADMIN PASSWORD  →  Admin@123 (bcrypt verified)
-- =========================================================================
-- The original V9 seeded 'admin123'; all documentation and test suites
-- reference 'Admin@123'. This UPDATE aligns the hash with the docs.
-- Idempotent: only updates if password still matches the old hash.
-- =========================================================================
UPDATE users
SET    password = '$2b$10$fnO2lG/.KQ9IlSRUBnO0WOVCGzgkhsRPfarPhwy41ESP3uwv6hcu2',
       must_change_password = false,
       updated_at = CURRENT_TIMESTAMP,
       updated_by = 'seeds'
WHERE  username = 'admin'
  AND  password = '$2b$10$8FxvHb5y2RxbxA.OFW/w7OkR7WDhmyKGipmQV2mxKI2pegcbAP6jG';

-- =========================================================================
-- 2. GRANT ADMIN ROLE  (SUPER_ADMIN alone blocks /api/v1/admin/**)
-- =========================================================================
-- SecurityConfig gates /admin/** on hasRole('ADMIN'). The bootstrap admin
-- only had SUPER_ADMIN, meaning the top admin could not use admin endpoints.
-- Granting ADMIN too fixes the RBAC gate without a code change.
-- =========================================================================
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM   users u
CROSS  JOIN roles r
WHERE  u.username = 'admin' AND r.name = 'ADMIN'
ON CONFLICT DO NOTHING;

-- =========================================================================
-- 3. EMPLOYEE PROFILES  (needed for attendance, leave, face enrollment)
-- =========================================================================
-- All services using getCurrentEmployee() require the user to have an
-- employee_id linked. We create four employees (one per QA role) and
-- link them to their respective user accounts.
-- Uses CTEs to capture inserted IDs for reliable linking, avoiding
-- subquery-NULL issues when ON CONFLICT DO NOTHING skips the insert.
-- =========================================================================

-- 3a. Admin employee (EMP_ADM001)
WITH ins_adm AS (
    INSERT INTO employees (employee_code, first_name, last_name, email,
                           gender, date_of_joining, status)
    VALUES ('EMP_ADM001', 'Admin', 'Superuser', 'admin@sems.local',
            'MALE', '2024-01-01', 'ACTIVE')
    ON CONFLICT (employee_code) DO NOTHING
    RETURNING id
)
UPDATE users
SET    employee_id = COALESCE(
           (SELECT id FROM ins_adm),
           (SELECT id FROM employees WHERE employee_code = 'EMP_ADM001')
       )
WHERE  username = 'admin' AND employee_id IS NULL;

-- 3b. HR user + employee (EMP_HR001)
WITH ins_hr_emp AS (
    INSERT INTO employees (employee_code, first_name, last_name, email,
                           gender, date_of_joining, status)
    VALUES ('EMP_HR001', 'HR', 'Manager', 'hr@sems.local',
            'FEMALE', '2024-03-01', 'ACTIVE')
    ON CONFLICT (employee_code) DO NOTHING
    RETURNING id
),
ins_hr_user AS (
    INSERT INTO users (username, password, email, employee_id,
                       is_enabled, is_account_non_expired, is_account_non_locked,
                       is_credentials_non_expired, failed_login_attempts,
                       must_change_password, created_by)
    SELECT 'hr',
           '$2b$10$fnO2lG/.KQ9IlSRUBnO0WOVCGzgkhsRPfarPhwy41ESP3uwv6hcu2',
           'hr@sems.local',
           COALESCE((SELECT id FROM ins_hr_emp),
                    (SELECT id FROM employees WHERE employee_code = 'EMP_HR001')),
           true, true, true, true, 0, false, 'seeds'
    WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'hr')
    RETURNING id
)
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM   users u
CROSS  JOIN roles r
WHERE  u.username = 'hr' AND r.name = 'HR'
  AND  NOT EXISTS (
      SELECT 1 FROM user_roles ur WHERE ur.user_id = u.id AND ur.role_id = r.id
  );

-- 3c. Manager user + employee (EMP_MGR001)
WITH ins_mgr_emp AS (
    INSERT INTO employees (employee_code, first_name, last_name, email,
                           gender, date_of_joining, status,
                           reporting_manager_id)
    SELECT 'EMP_MGR001', 'Team', 'Manager', 'manager@sems.local',
           'MALE', '2024-02-01', 'ACTIVE', e.id
    FROM   employees e
    WHERE  e.employee_code = 'EMP_ADM001'
    ON CONFLICT (employee_code) DO NOTHING
    RETURNING id
),
ins_mgr_user AS (
    INSERT INTO users (username, password, email, employee_id,
                       is_enabled, is_account_non_expired, is_account_non_locked,
                       is_credentials_non_expired, failed_login_attempts,
                       must_change_password, created_by)
    SELECT 'manager',
           '$2b$10$fnO2lG/.KQ9IlSRUBnO0WOVCGzgkhsRPfarPhwy41ESP3uwv6hcu2',
           'manager@sems.local',
           COALESCE((SELECT id FROM ins_mgr_emp),
                    (SELECT id FROM employees WHERE employee_code = 'EMP_MGR001')),
           true, true, true, true, 0, false, 'seeds'
    WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'manager')
    RETURNING id
)
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM   users u
CROSS  JOIN roles r
WHERE  u.username = 'manager' AND r.name = 'MANAGER'
  AND  NOT EXISTS (
      SELECT 1 FROM user_roles ur WHERE ur.user_id = u.id AND ur.role_id = r.id
  );

-- 3d. Employee user + employee (EMP_EMP001) — reports to manager
WITH ins_emp_emp AS (
    INSERT INTO employees (employee_code, first_name, last_name, email,
                           gender, date_of_joining, status,
                           reporting_manager_id)
    SELECT 'EMP_EMP001', 'Regular', 'Employee', 'employee@sems.local',
           'FEMALE', '2024-06-01', 'ACTIVE', e.id
    FROM   employees e
    WHERE  e.employee_code = 'EMP_MGR001'
    ON CONFLICT (employee_code) DO NOTHING
    RETURNING id
),
ins_emp_user AS (
    INSERT INTO users (username, password, email, employee_id,
                       is_enabled, is_account_non_expired, is_account_non_locked,
                       is_credentials_non_expired, failed_login_attempts,
                       must_change_password, created_by)
    SELECT 'employee',
           '$2b$10$fnO2lG/.KQ9IlSRUBnO0WOVCGzgkhsRPfarPhwy41ESP3uwv6hcu2',
           'employee@sems.local',
           COALESCE((SELECT id FROM ins_emp_emp),
                    (SELECT id FROM employees WHERE employee_code = 'EMP_EMP001')),
           true, true, true, true, 0, false, 'seeds'
    WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'employee')
    RETURNING id
)
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM   users u
CROSS  JOIN roles r
WHERE  u.username = 'employee' AND r.name = 'EMPLOYEE'
  AND  NOT EXISTS (
      SELECT 1 FROM user_roles ur WHERE ur.user_id = u.id AND ur.role_id = r.id
  );

-- =========================================================================
-- 4. LEAVE BALANCES  (needed for k6 leave-create and Postman leave tests)
-- =========================================================================
-- Seed 2026 CL + PL balances for all four QA employees so leave requests
-- succeed without InsufficientLeaveBalanceException.
-- Uses leave_type_id (FK to leave_types) as required by schema; the
-- sync_leave_type_code trigger (V8) auto-populates the denormalized
-- leave_type column. ON CONFLICT uses the actual unique constraint
-- (employee_id, leave_type_id, year).
-- =========================================================================
INSERT INTO leave_balances (employee_id, leave_type_id, year,
                            opening_balance, credited, used, pending,
                            available, carried_forward, encashed, lapsed,
                            last_updated, created_by)
SELECT e.id, lt.id, 2026,
       12, 0, 0, 0,
       12, 0, 0, 0,
       CURRENT_DATE, 'seeds'
FROM   employees e
JOIN   leave_types lt ON lt.code = 'CL'
WHERE  e.employee_code IN ('EMP_ADM001','EMP_HR001','EMP_MGR001','EMP_EMP001')
  AND  NOT EXISTS (
      SELECT 1 FROM leave_balances lb
      WHERE  lb.employee_id = e.id
        AND  lb.leave_type_id = lt.id
        AND  lb.year = 2026
  );

INSERT INTO leave_balances (employee_id, leave_type_id, year,
                            opening_balance, credited, used, pending,
                            available, carried_forward, encashed, lapsed,
                            last_updated, created_by)
SELECT e.id, lt.id, 2026,
       30, 0, 0, 0,
       30, 0, 0, 0,
       CURRENT_DATE, 'seeds'
FROM   employees e
JOIN   leave_types lt ON lt.code = 'PL'
WHERE  e.employee_code IN ('EMP_ADM001','EMP_HR001','EMP_MGR001','EMP_EMP001')
  AND  NOT EXISTS (
      SELECT 1 FROM leave_balances lb
      WHERE  lb.employee_id = e.id
        AND  lb.leave_type_id = lt.id
        AND  lb.year = 2026
  );
