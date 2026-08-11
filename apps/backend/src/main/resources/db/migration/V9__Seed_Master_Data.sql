-- =====================================================================
-- V9__Seed_Master_Data.sql
-- Reference data: permission catalog, roles + role↔permission mapping,
-- departments, designations, leave types, default shift, bootstrap admin.
-- Design: seeds are idempotent-safe (ON CONFLICT DO NOTHING) so re-running
-- on an already-populated environment is harmless.
-- =====================================================================

-- =========================================================================
-- PERMISSION CATALOG
-- =========================================================================
-- Granular RESOURCE:ACTION permissions. Composite names match
-- Permission.fromName() ('EMPLOYEE:READ' → resource='EMPLOYEE', action='READ').
-- =========================================================================
INSERT INTO permissions (name, description, resource_name, action)
VALUES
    -- Dashboard
    ('DASHBOARD:VIEW',            'View dashboard',                       'DASHBOARD', 'VIEW'),
    -- Employees
    ('EMPLOYEE:CREATE',           'Create employee records',              'EMPLOYEE',  'CREATE'),
    ('EMPLOYEE:READ',             'View employee records',                'EMPLOYEE',  'READ'),
    ('EMPLOYEE:UPDATE',           'Update employee records',              'EMPLOYEE',  'UPDATE'),
    ('EMPLOYEE:DELETE',           'Delete employee records',              'EMPLOYEE',  'DELETE'),
    ('EMPLOYEE:EXPORT',           'Export employee data',                 'EMPLOYEE',  'EXPORT'),
    -- Departments
    ('DEPARTMENT:CREATE',         'Create departments',                   'DEPARTMENT','CREATE'),
    ('DEPARTMENT:READ',           'View departments',                     'DEPARTMENT','READ'),
    ('DEPARTMENT:UPDATE',         'Update departments',                   'DEPARTMENT','UPDATE'),
    ('DEPARTMENT:DELETE',         'Delete departments',                   'DEPARTMENT','DELETE'),
    -- Designations
    ('DESIGNATION:CREATE',        'Create designations',                  'DESIGNATION','CREATE'),
    ('DESIGNATION:READ',          'View designations',                    'DESIGNATION','READ'),
    ('DESIGNATION:UPDATE',        'Update designations',                  'DESIGNATION','UPDATE'),
    ('DESIGNATION:DELETE',        'Delete designations',                  'DESIGNATION','DELETE'),
    -- Documents
    ('DOCUMENT:UPLOAD',           'Upload employee documents',            'DOCUMENT',  'UPLOAD'),
    ('DOCUMENT:READ',             'View employee documents',              'DOCUMENT',  'READ'),
    ('DOCUMENT:DELETE',           'Delete employee documents',            'DOCUMENT',  'DELETE'),
    -- Users
    ('USER:CREATE',               'Create user accounts',                 'USER',      'CREATE'),
    ('USER:READ',                 'View user accounts',                   'USER',      'READ'),
    ('USER:UPDATE',               'Update user accounts',                 'USER',      'UPDATE'),
    ('USER:DELETE',               'Delete user accounts',                 'USER',      'DELETE'),
    ('USER:RESET_PASSWORD',       'Reset user passwords',                 'USER',      'RESET_PASSWORD'),
    ('USER:ASSIGN_ROLE',          'Assign roles to users',                'USER',      'ASSIGN_ROLE'),
    -- Roles
    ('ROLE:CREATE',               'Create roles',                         'ROLE',      'CREATE'),
    ('ROLE:READ',                 'View roles',                           'ROLE',      'READ'),
    ('ROLE:UPDATE',               'Update roles',                         'ROLE',      'UPDATE'),
    ('ROLE:DELETE',               'Delete roles',                         'ROLE',      'DELETE'),
    ('ROLE:ASSIGN_PERMISSION',    'Assign permissions to roles',          'ROLE',      'ASSIGN_PERMISSION'),
    -- Permissions
    ('PERMISSION:READ',           'View permission catalog',              'PERMISSION','READ'),
    -- Attendance
    ('ATTENDANCE:READ',           'View attendance records',              'ATTENDANCE','READ'),
    ('ATTENDANCE:MARK',           'Mark attendance',                      'ATTENDANCE','MARK'),
    ('ATTENDANCE:APPROVE',        'Approve attendance',                   'ATTENDANCE','APPROVE'),
    ('ATTENDANCE:EXPORT',         'Export attendance data',               'ATTENDANCE','EXPORT'),
    -- Regularization
    ('REGULARIZATION:CREATE',     'Request attendance correction',        'REGULARIZATION','CREATE'),
    ('REGULARIZATION:READ',       'View regularization requests',         'REGULARIZATION','READ'),
    ('REGULARIZATION:APPROVE',    'Approve regularization requests',      'REGULARIZATION','APPROVE'),
    -- Shifts
    ('SHIFT:CREATE',              'Create shifts',                        'SHIFT',     'CREATE'),
    ('SHIFT:READ',                'View shifts',                          'SHIFT',     'READ'),
    ('SHIFT:UPDATE',              'Update shifts',                        'SHIFT',     'UPDATE'),
    ('SHIFT:DELETE',              'Delete shifts',                        'SHIFT',     'DELETE'),
    -- Devices
    ('DEVICE:CREATE',             'Register attendance devices',          'DEVICE',    'CREATE'),
    ('DEVICE:READ',               'View attendance devices',              'DEVICE',    'READ'),
    ('DEVICE:UPDATE',             'Update attendance devices',            'DEVICE',    'UPDATE'),
    ('DEVICE:DELETE',             'Remove attendance devices',            'DEVICE',    'DELETE'),
    -- Leave
    ('LEAVE:CREATE',              'Apply for leave',                      'LEAVE',     'CREATE'),
    ('LEAVE:READ',                'View leave requests',                  'LEAVE',     'READ'),
    ('LEAVE:UPDATE',              'Update leave requests',                'LEAVE',     'UPDATE'),
    ('LEAVE:CANCEL',              'Cancel leave requests',                'LEAVE',     'CANCEL'),
    ('LEAVE:APPROVE',             'Approve leave requests',               'LEAVE',     'APPROVE'),
    ('LEAVE:REJECT',              'Reject leave requests',                'LEAVE',     'REJECT'),
    -- Holidays
    ('HOLIDAY:CREATE',            'Create holidays',                      'HOLIDAY',   'CREATE'),
    ('HOLIDAY:READ',              'View holidays',                        'HOLIDAY',   'READ'),
    ('HOLIDAY:UPDATE',            'Update holidays',                      'HOLIDAY',   'UPDATE'),
    ('HOLIDAY:DELETE',            'Delete holidays',                      'HOLIDAY',   'DELETE'),
    -- Leave balances
    ('LEAVE_BALANCE:READ',        'View leave balances',                  'LEAVE_BALANCE','READ'),
    ('LEAVE_BALANCE:ADJUST',      'Adjust leave balances',                'LEAVE_BALANCE','ADJUST'),
    -- Face recognition
    ('FACE:ENROLL',               'Enroll face profile',                  'FACE',      'ENROLL'),
    ('FACE:READ',                 'View face profiles',                   'FACE',      'READ'),
    ('FACE:VERIFY',               'Verify identity via face',             'FACE',      'VERIFY'),
    ('FACE:REVOKE',               'Revoke face profile',                  'FACE',      'REVOKE'),
    -- Notifications
    ('NOTIFICATION:READ',         'View notifications',                   'NOTIFICATION','READ'),
    ('NOTIFICATION:SEND',         'Send notifications',                   'NOTIFICATION','SEND'),
    ('NOTIFICATION:MANAGE',       'Manage notification templates/prefs',  'NOTIFICATION','MANAGE'),
    -- Payslips
    ('PAYSLIP:READ',              'View payslips',                        'PAYSLIP',   'READ'),
    ('PAYSLIP:GENERATE',          'Generate payslips',                    'PAYSLIP',   'GENERATE'),
    -- Reports
    ('REPORT:VIEW',               'View reports',                         'REPORT',    'VIEW'),
    ('REPORT:EXPORT',             'Export reports',                       'REPORT',    'EXPORT'),
    -- Audit
    ('AUDIT:READ',                'View audit logs',                      'AUDIT',     'READ'),
    ('AUDIT:EXPORT',              'Export audit logs',                    'AUDIT',     'EXPORT'),
    -- Policies
    ('POLICY:CREATE',             'Create policies',                      'POLICY',    'CREATE'),
    ('POLICY:READ',               'View policies',                        'POLICY',    'READ'),
    ('POLICY:UPDATE',             'Update policies',                      'POLICY',    'UPDATE'),
    ('POLICY:DELETE',             'Delete policies',                      'POLICY',    'DELETE'),
    -- Settings
    ('SETTINGS:READ',             'View system settings',                 'SETTINGS',  'READ'),
    ('SETTINGS:UPDATE',           'Update system settings',               'SETTINGS',  'UPDATE')
ON CONFLICT (name) DO NOTHING;

-- =========================================================================
-- ROLES
-- =========================================================================
INSERT INTO roles (name, description, is_active)
VALUES
    ('SUPER_ADMIN', 'Full system control, including settings and audit export', true),
    ('ADMIN',       'Administrative control across all modules',               true),
    ('HR',          'Human Resources: employee lifecycle, attendance, leave',  true),
    ('MANAGER',     'Line management: approve attendance and leave',           true),
    ('EMPLOYEE',    'Self-service: own attendance, leave, payslips',           true)
ON CONFLICT (name) DO NOTHING;

-- =========================================================================
-- ROLE → PERMISSION MAPPING
-- =========================================================================

-- SUPER_ADMIN: every permission.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name = 'SUPER_ADMIN'
ON CONFLICT DO NOTHING;

-- ADMIN: everything except system-level settings writes and audit export.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.name NOT IN ('SETTINGS:UPDATE','AUDIT:EXPORT')
WHERE r.name = 'ADMIN'
ON CONFLICT DO NOTHING;

-- HR: employee lifecycle, documents, user provisioning, attendance,
-- regularization, leave administration, face enrollment, notifications,
-- payslip generation, policies.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.name IN (
    'DASHBOARD:VIEW',
    'EMPLOYEE:CREATE','EMPLOYEE:READ','EMPLOYEE:UPDATE','EMPLOYEE:EXPORT',
    'DEPARTMENT:READ',
    'DESIGNATION:READ',
    'DOCUMENT:UPLOAD','DOCUMENT:READ','DOCUMENT:DELETE',
    'USER:CREATE','USER:READ','USER:UPDATE','USER:RESET_PASSWORD','USER:ASSIGN_ROLE',
    'ATTENDANCE:READ','ATTENDANCE:MARK','ATTENDANCE:APPROVE','ATTENDANCE:EXPORT',
    'REGULARIZATION:CREATE','REGULARIZATION:READ','REGULARIZATION:APPROVE',
    'LEAVE:READ','LEAVE:UPDATE','LEAVE:APPROVE','LEAVE:REJECT',
    'HOLIDAY:CREATE','HOLIDAY:READ','HOLIDAY:UPDATE','HOLIDAY:DELETE',
    'LEAVE_BALANCE:READ','LEAVE_BALANCE:ADJUST',
    'FACE:ENROLL','FACE:READ','FACE:REVOKE',
    'NOTIFICATION:READ','NOTIFICATION:SEND','NOTIFICATION:MANAGE',
    'PAYSLIP:READ','PAYSLIP:GENERATE',
    'REPORT:VIEW','REPORT:EXPORT',
    'AUDIT:READ',
    'POLICY:CREATE','POLICY:READ','POLICY:UPDATE','POLICY:DELETE',
    'SETTINGS:READ'
)
WHERE r.name = 'HR'
ON CONFLICT DO NOTHING;

-- MANAGER: line-management approvals and self-service reads.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.name IN (
    'DASHBOARD:VIEW',
    'EMPLOYEE:READ',
    'ATTENDANCE:READ','ATTENDANCE:APPROVE',
    'REGULARIZATION:READ','REGULARIZATION:APPROVE',
    'LEAVE:READ','LEAVE:APPROVE','LEAVE:REJECT',
    'LEAVE_BALANCE:READ',
    'FACE:VERIFY',
    'NOTIFICATION:READ',
    'PAYSLIP:READ',
    'REPORT:VIEW'
)
WHERE r.name = 'MANAGER'
ON CONFLICT DO NOTHING;

-- EMPLOYEE: self-service only.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.name IN (
    'DASHBOARD:VIEW',
    'EMPLOYEE:READ',
    'ATTENDANCE:READ','ATTENDANCE:MARK',
    'REGULARIZATION:CREATE','REGULARIZATION:READ',
    'LEAVE:CREATE','LEAVE:READ','LEAVE:CANCEL',
    'LEAVE_BALANCE:READ',
    'FACE:VERIFY',
    'NOTIFICATION:READ',
    'PAYSLIP:READ'
)
WHERE r.name = 'EMPLOYEE'
ON CONFLICT DO NOTHING;

-- =========================================================================
-- DEPARTMENTS
-- =========================================================================
-- THDC India Limited corporate structure. parent_department_id is NULL for
-- all top-level divisions; department_head_id is set once employees exist.
-- =========================================================================
INSERT INTO departments (department_code, name, description, location, cost_center)
VALUES
    ('HRD', 'Human Resources',       'Talent, onboarding, payroll, welfare',      'Rishikesh', 'CC-HRD'),
    ('FIN', 'Finance & Accounts',    'Budgeting, payments, statutory compliance', 'Rishikesh', 'CC-FIN'),
    ('ENG', 'Engineering',           'Design, construction, project engineering', 'Rishikesh', 'CC-ENG'),
    ('OPS', 'Operations',            'Plant and hydro operations',                'Rishikesh', 'CC-OPS'),
    ('IT',  'Information Technology','Systems, infrastructure, cyber security',   'Rishikesh', 'CC-IT'),
    ('ADM', 'Administration',        'Facilities, transport, general admin',      'Rishikesh', 'CC-ADM'),
    ('SAF', 'Safety & Security',     'Site safety, industrial security',          'Rishikesh', 'CC-SAF'),
    ('LEG', 'Legal & Compliance',    'Contracts, regulatory, litigation',         'Rishikesh', 'CC-LEG')
ON CONFLICT (name) DO NOTHING;

-- =========================================================================
-- DESIGNATIONS
-- =========================================================================
-- Salary bands are indicative INR/month ranges for the grade ladder.
-- is_managerial gates approvals and perquisites.
-- =========================================================================
INSERT INTO designations (designation_code, name, description, grade, level,
                          min_salary, max_salary, is_managerial)
VALUES
    ('GM',   'General Manager',        'Head of a division/department',   'A', 8, 250000, 400000, true),
    ('DGM',  'Deputy General Manager', 'Deputy head of division',         'B', 7, 180000, 280000, true),
    ('CHM',  'Chief Manager',          'Senior functional lead',          'C', 6, 130000, 200000, true),
    ('SM',   'Senior Manager',         'Senior team lead',                'C', 6, 110000, 170000, true),
    ('MGR',  'Manager',                'Team lead',                       'D', 5,  90000, 140000, true),
    ('DM',   'Deputy Manager',         'Deputy team lead',                'D', 5,  75000, 115000, true),
    ('AM',   'Assistant Manager',      'Team coordinator',                'D', 4,  60000,  95000, false),
    ('SE',   'Senior Engineer',        'Senior technical specialist',     'E', 4,  55000,  85000, false),
    ('ENGG', 'Engineer',               'Technical specialist',            'E', 3,  45000,  70000, false),
    ('AE',   'Assistant Engineer',     'Entry technical role',            'E', 3,  40000,  60000, false),
    ('EXEC', 'Executive',              'Administrative executive',        'F', 2,  35000,  55000, false),
    ('SO',   'Senior Officer',         'Senior support officer',          'F', 2,  30000,  45000, false),
    ('OFF',  'Officer',                'Support officer',                 'F', 2,  25000,  40000, false),
    ('TA',   'Technical Assistant',    'Technical support assistant',     'F', 1,  22000,  35000, false),
    ('AST',  'Assistant',              'Clerical support',                'F', 1,  20000,  32000, false)
ON CONFLICT (designation_code) DO NOTHING;

-- =========================================================================
-- LEAVE TYPES
-- =========================================================================
-- Codes are the canonical set used by the domain enums (CL, PL, SL, EL,
-- ML, LWP, RH, OPTIONAL). default_balance seeds each employee's annual
-- ledger; accrual_rate is days/month where the type accrues.
-- =========================================================================
INSERT INTO leave_types (code, name, description, is_paid, default_balance,
                         max_consecutive_days, carry_forward_limit,
                         accrual_rate, requires_approval, min_notice_days,
                         color, sort_order)
VALUES
    ('CL',       'Casual Leave',       'Short personal errands',          true,  8, 15,   0, 0.00, true, 1, '#22C55E', 1),
    ('PL',       'Privilege Leave',    'Planned annual leave',            true, 30, 90,  45, 1.00, true, 3, '#3B82F6', 2),
    ('SL',       'Sick Leave',         'Medical leave with certificate',  true, 12, 30,   0, 0.00, true, 0, '#EF4444', 3),
    ('EL',       'Earned Leave',       'Accrued leave for long absence',  true, 15, 45,  30, 0.83, true, 7, '#8B5CF6', 4),
    ('ML',       'Maternity Leave',    'Statutory maternity leave',       true,180,180,   0, 0.00, true,30, '#EC4899', 5),
    ('LWP',      'Leave Without Pay',  'Unpaid leave of absence',        false,  0, NULL, 0, 0.00, true, 0, '#6B7280', 6),
    ('RH',       'Restricted Holiday', 'Opt-in restricted holidays',      true,  2,  1,   0, 0.00, true, 2, '#F59E0B', 7),
    ('OPTIONAL', 'Optional Holiday',   'Optional festival holidays',       true,  2,  2,   0, 0.00, true, 2, '#10B981', 8)
ON CONFLICT (code) DO NOTHING;

-- =========================================================================
-- DEFAULT SHIFT
-- =========================================================================
-- 09:00-18:00 general office shift; all employees default to it until a
-- department-specific roster is configured.
-- =========================================================================
INSERT INTO shifts (shift_code, name, start_time, end_time, is_overnight,
                    grace_period_minutes, late_threshold_minutes,
                    early_departure_threshold_minutes, break_duration_minutes,
                    is_active)
VALUES ('GENERAL', 'General Shift', '09:00:00', '18:00:00', false,
        15, 15, 15, 60, true)
ON CONFLICT (shift_code) DO NOTHING;

-- =========================================================================
-- NOTIFICATION TEMPLATES
-- =========================================================================
-- {placeholders} are resolved at send time. Kept in the DB so content
-- owners can edit wording without a release.
-- =========================================================================
INSERT INTO notification_templates (code, name, channel, subject, body, is_active)
VALUES
    ('LEAVE_APPROVED',      'Leave approved',            'EMAIL',
     'Leave Approved - {employee_name}',
     'Dear {employee_name}, your {leave_type} request from {start_date} to {end_date} has been APPROVED. Approved by {approver_name}.',
     true),
    ('LEAVE_REJECTED',      'Leave rejected',            'EMAIL',
     'Leave Rejected - {employee_name}',
     'Dear {employee_name}, your {leave_type} request from {start_date} to {end_date} has been REJECTED. Reason: {reason}.',
     true),
    ('ATTENDANCE_MARKED',   'Attendance marked',         'EMAIL',
     'Attendance recorded for {attendance_date}',
     'Your attendance for {attendance_date} has been recorded as {status}.',
     true),
    ('PAYSLIP_GENERATED',   'Payslip generated',         'EMAIL',
     'Payslip for {month_year} available',
     'Dear {employee_name}, your payslip for {month_year} is now available. Net pay: {net_pay}.',
     true),
    ('REGULARIZATION_DECISION', 'Regularization decision', 'EMAIL',
     'Attendance regularization {status}',
     'Your attendance regularization request for {attendance_date} has been {status}. Remarks: {remarks}.',
     true),
    ('ANNOUNCEMENT',        'General announcement',      'IN_APP',
     '{title}',
     '{message}',
     true)
ON CONFLICT (code) DO NOTHING;

-- =========================================================================
-- BOOTSTRAP ADMIN
-- =========================================================================
-- Default credentials: admin / admin123
-- must_change_password = true forces a password change at first login.
-- The hash below is a bcrypt($2b$, 10 rounds) of 'admin123' (generated via
-- bcryptjs; Spring Security''s BCryptPasswordEncoder accepts $2b$).
-- =========================================================================
INSERT INTO users (username, password, email, employee_id,
                   is_enabled, is_account_non_expired, is_account_non_locked,
                   is_credentials_non_expired, failed_login_attempts,
                   must_change_password, created_by)
VALUES (
    'admin',
    '$2b$10$8FxvHb5y2RxbxA.OFW/w7OkR7WDhmyKGipmQV2mxKI2pegcbAP6jG',
    'admin@sems.local',
    NULL,
    true, true, true, true, 0, true,
    'system'
)
ON CONFLICT (username) DO NOTHING;

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM users u
CROSS JOIN roles r
WHERE u.username = 'admin' AND r.name = 'SUPER_ADMIN'
ON CONFLICT DO NOTHING;

COMMENT ON TABLE permissions IS 'Granular RESOURCE:ACTION access-control catalog';
COMMENT ON TABLE roles       IS 'Named RBAC roles with permission sets';
COMMENT ON TABLE role_permissions IS 'M:N role ↔ permission grants';
COMMENT ON COLUMN users.password IS 'BCrypt hash; bootstrap admin forces password change on first login';
