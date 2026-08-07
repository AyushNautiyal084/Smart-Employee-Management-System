-- V2__Seed_Master_Data.sql
-- Seed initial master data for SEMS
-- Author: SEMS Team
-- Version: 1.0.0

-- Insert default permissions
INSERT INTO permissions (name, description, resource_name, action) VALUES
-- Employee permissions
('EMPLOYEE:CREATE', 'Create new employees', 'EMPLOYEE', 'CREATE'),
('EMPLOYEE:READ', 'View employee details', 'EMPLOYEE', 'READ'),
('EMPLOYEE:UPDATE', 'Update employee information', 'EMPLOYEE', 'UPDATE'),
('EMPLOYEE:DELETE', 'Delete employees', 'EMPLOYEE', 'DELETE'),
('EMPLOYEE:EXPORT', 'Export employee data', 'EMPLOYEE', 'EXPORT'),

-- Attendance permissions
('ATTENDANCE:CREATE', 'Mark attendance', 'ATTENDANCE', 'CREATE'),
('ATTENDANCE:READ', 'View attendance records', 'ATTENDANCE', 'READ'),
('ATTENDANCE:UPDATE', 'Update attendance', 'ATTENDANCE', 'UPDATE'),
('ATTENDANCE:DELETE', 'Delete attendance records', 'ATTENDANCE', 'DELETE'),
('ATTENDANCE:REGULARIZE', 'Regularize attendance', 'ATTENDANCE', 'REGULARIZE'),

-- Leave permissions
('LEAVE:CREATE', 'Apply for leave', 'LEAVE', 'CREATE'),
('LEAVE:READ', 'View leave requests', 'LEAVE', 'READ'),
('LEAVE:UPDATE', 'Update leave requests', 'LEAVE', 'UPDATE'),
('LEAVE:DELETE', 'Cancel leave requests', 'LEAVE', 'DELETE'),
('LEAVE:APPROVE', 'Approve leave requests', 'LEAVE', 'APPROVE'),
('LEAVE:REJECT', 'Reject leave requests', 'LEAVE', 'REJECT'),

-- Report permissions
('REPORT:VIEW', 'View reports', 'REPORT', 'VIEW'),
('REPORT:EXPORT', 'Export reports', 'REPORT', 'EXPORT'),
('REPORT:GENERATE', 'Generate reports', 'REPORT', 'GENERATE'),

-- User management permissions
('USER:CREATE', 'Create users', 'USER', 'CREATE'),
('USER:READ', 'View users', 'USER', 'READ'),
('USER:UPDATE', 'Update users', 'USER', 'UPDATE'),
('USER:DELETE', 'Delete users', 'USER', 'DELETE'),

-- Role management permissions
('ROLE:CREATE', 'Create roles', 'ROLE', 'CREATE'),
('ROLE:READ', 'View roles', 'ROLE', 'READ'),
('ROLE:UPDATE', 'Update roles', 'ROLE', 'UPDATE'),
('ROLE:DELETE', 'Delete roles', 'ROLE', 'DELETE'),

-- Audit permissions
('AUDIT:READ', 'View audit logs', 'AUDIT', 'READ'),
('AUDIT:EXPORT', 'Export audit logs', 'AUDIT', 'EXPORT'),

-- Dashboard permissions
('DASHBOARD:VIEW', 'View dashboard', 'DASHBOARD', 'VIEW'),

-- Settings permissions
('SETTINGS:READ', 'View settings', 'SETTINGS', 'READ'),
('SETTINGS:UPDATE', 'Update settings', 'SETTINGS', 'UPDATE');

-- Insert default roles
INSERT INTO roles (name, description, is_active) VALUES
('ADMIN', 'System Administrator with full access', true),
('HR', 'Human Resources with employee management access', true),
('MANAGER', 'Department Manager with team management access', true),
('EMPLOYEE', 'Regular Employee with limited access', true),
('SUPER_ADMIN', 'Super Administrator with all privileges', true);

-- Assign all permissions to ADMIN role
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name = 'ADMIN';

-- Assign specific permissions to HR role
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name = 'HR'
AND p.name IN (
    'EMPLOYEE:CREATE', 'EMPLOYEE:READ', 'EMPLOYEE:UPDATE', 'EMPLOYEE:EXPORT',
    'ATTENDANCE:READ', 'ATTENDANCE:REGULARIZE',
    'LEAVE:READ', 'LEAVE:APPROVE', 'LEAVE:REJECT',
    'REPORT:VIEW', 'REPORT:EXPORT', 'REPORT:GENERATE',
    'USER:CREATE', 'USER:READ', 'USER:UPDATE',
    'ROLE:READ',
    'AUDIT:READ', 'AUDIT:EXPORT',
    'DASHBOARD:VIEW'
);

-- Assign specific permissions to MANAGER role
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name = 'MANAGER'
AND p.name IN (
    'EMPLOYEE:READ',
    'ATTENDANCE:READ',
    'LEAVE:READ', 'LEAVE:APPROVE', 'LEAVE:REJECT',
    'REPORT:VIEW',
    'DASHBOARD:VIEW'
);

-- Assign specific permissions to EMPLOYEE role
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name = 'EMPLOYEE'
AND p.name IN (
    'EMPLOYEE:READ',
    'ATTENDANCE:CREATE', 'ATTENDANCE:READ',
    'LEAVE:CREATE', 'LEAVE:READ', 'LEAVE:UPDATE', 'LEAVE:DELETE',
    'DASHBOARD:VIEW'
);

-- Assign all permissions to SUPER_ADMIN role
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name = 'SUPER_ADMIN';

-- Insert default departments
INSERT INTO departments (department_code, name, description, is_active) VALUES
('DEPT001', 'Human Resources', 'Human Resources Department', true),
('DEPT002', 'Finance', 'Finance and Accounts Department', true),
('DEPT003', 'Information Technology', 'IT Department', true),
('DEPT004', 'Operations', 'Operations Department', true),
('DEPT005', 'Engineering', 'Engineering Department', true),
('DEPT006', 'Administration', 'Administration Department', true),
('DEPT007', 'Legal', 'Legal Department', true),
('DEPT008', 'Marketing', 'Marketing and Communications Department', true);

-- Insert default designations
INSERT INTO designations (designation_code, name, description, is_active, is_managerial) VALUES
('DES001', 'Chief Executive Officer', 'CEO', true, true),
('DES002', 'Chief Operating Officer', 'COO', true, true),
('DES003', 'Chief Financial Officer', 'CFO', true, true),
('DES004', 'General Manager', 'General Manager', true, true),
('DES005', 'Deputy General Manager', 'Deputy General Manager', true, true),
('DES006', 'Manager', 'Manager', true, true),
('DES007', 'Assistant Manager', 'Assistant Manager', true, true),
('DES008', 'Senior Engineer', 'Senior Engineer', true, false),
('DES009', 'Engineer', 'Engineer', true, false),
('DES010', 'Junior Engineer', 'Junior Engineer', true, false),
('DES011', 'Senior Officer', 'Senior Officer', true, false),
('DES012', 'Officer', 'Officer', true, false),
('DES013', 'Junior Officer', 'Junior Officer', true, false),
('DES014', 'Executive', 'Executive', true, false),
('DES015', 'Senior Executive', 'Senior Executive', true, false);

-- Insert admin user (password: Admin@123 - BCrypt encoded)
INSERT INTO users (username, password, email, is_enabled, is_account_non_expired, is_account_non_locked, is_credentials_non_expired, must_change_password)
VALUES ('admin', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'admin@thdc.co.in', true, true, true, true, false);

-- Assign ADMIN role to admin user
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM users u
CROSS JOIN roles r
WHERE u.username = 'admin' AND r.name = 'SUPER_ADMIN';

-- Insert sample leave types (for reference)
-- Note: Leave types are stored as enum, but this serves as documentation
-- CL - Casual Leave
-- PL - Privilege Leave
-- SL - Sick Leave
-- EL - Earned Leave
-- ML - Maternity Leave
-- LWP - Leave Without Pay
-- RH - Restricted Holiday
-- OPTIONAL - Optional Holiday
