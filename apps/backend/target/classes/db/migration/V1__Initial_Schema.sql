-- V1__Initial_Schema.sql
-- Initial database schema for SEMS (Smart Employee Management System)
-- Author: SEMS Team
-- Version: 1.0.0

-- Enable UUID extension
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- Create enum types
CREATE TYPE gender_type AS ENUM ('MALE', 'FEMALE', 'OTHER');
CREATE TYPE employee_status AS ENUM ('ACTIVE', 'INACTIVE', 'ON_LEAVE', 'SUSPENDED', 'TERMINATED', 'RESIGNED');
CREATE TYPE employment_type AS ENUM ('PERMANENT', 'CONTRACT', 'TEMPORARY', 'INTERN', 'CONSULTANT');
CREATE TYPE attendance_status AS ENUM ('PRESENT', 'ABSENT', 'HALF_DAY', 'LATE', 'EARLY_DEPARTURE', 'ON_LEAVE', 'HOLIDAY', 'WEEKEND', 'WORK_FROM_HOME');
CREATE TYPE leave_type AS ENUM ('CL', 'PL', 'SL', 'EL', 'ML', 'PL', 'LWP', 'RH', 'OPTIONAL');
CREATE TYPE leave_status AS ENUM ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED', 'WITHDRAWN');
CREATE TYPE notification_type AS ENUM ('LEAVE_REQUEST', 'LEAVE_APPROVED', 'LEAVE_REJECTED', 'ATTENDANCE_REGULARIZATION', 'ATTENDANCE_MARKED', 'PAYSLIP_GENERATED', 'POLICY_UPDATE', 'SYSTEM', 'ANNOUNCEMENT', 'REMINDER', 'ALERT');
CREATE TYPE notification_status AS ENUM ('UNREAD', 'READ', 'ARCHIVED', 'DELETED');
CREATE TYPE audit_action AS ENUM ('CREATE', 'READ', 'UPDATE', 'DELETE', 'LOGIN', 'LOGOUT', 'LOGIN_FAILED', 'PASSWORD_CHANGE', 'PASSWORD_RESET', 'ACCESS_DENIED', 'EXPORT', 'IMPORT', 'APPROVE', 'REJECT', 'CANCEL');

-- Departments table
CREATE TABLE departments (
    id BIGSERIAL PRIMARY KEY,
    department_code VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(500),
    parent_department_id BIGINT REFERENCES departments(id),
    department_head_id BIGINT,
    location VARCHAR(100),
    cost_center VARCHAR(20),
    is_active BOOLEAN NOT NULL DEFAULT true,
    employee_count INTEGER DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    version BIGINT
);

-- Designations table
CREATE TABLE designations (
    id BIGSERIAL PRIMARY KEY,
    designation_code VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(500),
    department_id BIGINT REFERENCES departments(id),
    grade VARCHAR(20),
    level INTEGER,
    min_salary DECIMAL(12, 2),
    max_salary DECIMAL(12, 2),
    is_active BOOLEAN NOT NULL DEFAULT true,
    is_managerial BOOLEAN DEFAULT false,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    version BIGINT
);

-- Employees table
CREATE TABLE employees (
    id BIGSERIAL PRIMARY KEY,
    employee_code VARCHAR(20) NOT NULL UNIQUE,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    middle_name VARCHAR(100),
    email VARCHAR(100) NOT NULL UNIQUE,
    phone VARCHAR(20),
    alternate_phone VARCHAR(20),
    date_of_birth DATE,
    gender gender_type,
    address VARCHAR(500),
    city VARCHAR(100),
    state VARCHAR(100),
    pincode VARCHAR(20),
    country VARCHAR(100),
    department_id BIGINT REFERENCES departments(id),
    designation_id BIGINT REFERENCES designations(id),
    reporting_manager_id BIGINT REFERENCES employees(id),
    date_of_joining DATE NOT NULL,
    date_of_leaving DATE,
    status employee_status NOT NULL DEFAULT 'ACTIVE',
    employment_type employment_type,
    probation_end_date DATE,
    confirmation_date DATE,
    pan_number VARCHAR(10),
    aadhaar_number VARCHAR(12),
    bank_name VARCHAR(100),
    bank_account_number VARCHAR(30),
    bank_ifsc_code VARCHAR(15),
    pf_account_number VARCHAR(30),
    uan_number VARCHAR(20),
    basic_salary DECIMAL(12, 2),
    photo_url VARCHAR(500),
    face_embedding_id VARCHAR(100),
    face_registered BOOLEAN NOT NULL DEFAULT false,
    face_registered_at TIMESTAMP,
    qualifications VARCHAR(1000),
    skills VARCHAR(500),
    emergency_contact_name VARCHAR(100),
    emergency_contact_phone VARCHAR(20),
    emergency_contact_relation VARCHAR(50),
    is_deleted BOOLEAN NOT NULL DEFAULT false,
    deleted_at TIMESTAMP,
    deleted_by VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    version BIGINT
);

-- Permissions table
CREATE TABLE permissions (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(200),
    resource_name VARCHAR(50),
    action VARCHAR(20)
);

-- Roles table
CREATE TABLE roles (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(200),
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    version BIGINT
);

-- Role-Permission mapping table
CREATE TABLE role_permissions (
    role_id BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id BIGINT NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

-- Users table
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    employee_id BIGINT REFERENCES employees(id),
    is_enabled BOOLEAN NOT NULL DEFAULT true,
    is_account_non_expired BOOLEAN NOT NULL DEFAULT true,
    is_account_non_locked BOOLEAN NOT NULL DEFAULT true,
    is_credentials_non_expired BOOLEAN NOT NULL DEFAULT true,
    last_login_at TIMESTAMP,
    failed_login_attempts INTEGER DEFAULT 0,
    locked_until TIMESTAMP,
    password_changed_at TIMESTAMP,
    must_change_password BOOLEAN NOT NULL DEFAULT false,
    is_deleted BOOLEAN NOT NULL DEFAULT false,
    deleted_at TIMESTAMP,
    deleted_by VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    version BIGINT
);

-- User-Role mapping table
CREATE TABLE user_roles (
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

-- Attendance table
CREATE TABLE attendance (
    id BIGSERIAL PRIMARY KEY,
    employee_id BIGINT NOT NULL REFERENCES employees(id),
    attendance_date DATE NOT NULL,
    check_in_time TIME,
    check_out_time TIME,
    check_in_method VARCHAR(20),
    check_out_method VARCHAR(20),
    check_in_location VARCHAR(200),
    check_out_location VARCHAR(200),
    check_in_latitude DOUBLE PRECISION,
    check_in_longitude DOUBLE PRECISION,
    check_out_latitude DOUBLE PRECISION,
    check_out_longitude DOUBLE PRECISION,
    check_in_photo_url VARCHAR(500),
    check_out_photo_url VARCHAR(500),
    status attendance_status NOT NULL DEFAULT 'ABSENT',
    working_hours DOUBLE PRECISION,
    overtime_hours DOUBLE PRECISION,
    is_late BOOLEAN NOT NULL DEFAULT false,
    late_minutes INTEGER,
    is_early_departure BOOLEAN NOT NULL DEFAULT false,
    early_departure_minutes INTEGER,
    shift_id BIGINT,
    shift_start_time TIME,
    shift_end_time TIME,
    is_holiday BOOLEAN DEFAULT false,
    is_weekend BOOLEAN DEFAULT false,
    remarks VARCHAR(500),
    is_regularized BOOLEAN DEFAULT false,
    regularization_id BIGINT,
    device_id VARCHAR(100),
    face_confidence_score DOUBLE PRECISION,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    version BIGINT,
    CONSTRAINT unique_employee_attendance UNIQUE (employee_id, attendance_date)
);

-- Leave balances table
CREATE TABLE leave_balances (
    id BIGSERIAL PRIMARY KEY,
    employee_id BIGINT NOT NULL REFERENCES employees(id),
    leave_type_id BIGINT NOT NULL,
    leave_type leave_type NOT NULL,
    year INTEGER NOT NULL,
    opening_balance INTEGER NOT NULL DEFAULT 0,
    credited INTEGER NOT NULL DEFAULT 0,
    used INTEGER NOT NULL DEFAULT 0,
    pending INTEGER NOT NULL DEFAULT 0,
    available INTEGER NOT NULL DEFAULT 0,
    carried_forward INTEGER DEFAULT 0,
    encashed INTEGER DEFAULT 0,
    lapsed INTEGER DEFAULT 0,
    last_updated DATE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    version BIGINT,
    CONSTRAINT unique_employee_leave_type_year UNIQUE (employee_id, leave_type_id, year)
);

-- Leave requests table
CREATE TABLE leave_requests (
    id BIGSERIAL PRIMARY KEY,
    employee_id BIGINT NOT NULL REFERENCES employees(id),
    leave_type_id BIGINT NOT NULL,
    leave_type leave_type NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    total_days INTEGER NOT NULL,
    reason VARCHAR(500),
    status leave_status NOT NULL DEFAULT 'PENDING',
    approver_id BIGINT REFERENCES employees(id),
    approval_date DATE,
    approval_remarks VARCHAR(500),
    rejection_reason VARCHAR(500),
    cancelled_at DATE,
    cancelled_by BIGINT,
    cancellation_reason VARCHAR(500),
    contact_number VARCHAR(20),
    address_during_leave VARCHAR(500),
    is_half_day BOOLEAN DEFAULT false,
    half_day_type VARCHAR(10),
    attachment_url VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    version BIGINT
);

-- Notifications table
CREATE TABLE notifications (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    employee_id BIGINT REFERENCES employees(id),
    title VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,
    type notification_type NOT NULL,
    status notification_status NOT NULL DEFAULT 'UNREAD',
    reference_type VARCHAR(50),
    reference_id BIGINT,
    action_url VARCHAR(500),
    sent_at TIMESTAMP,
    read_at TIMESTAMP,
    delivery_channel VARCHAR(20) DEFAULT 'IN_APP',
    email_sent BOOLEAN DEFAULT false,
    email_sent_at TIMESTAMP,
    sms_sent BOOLEAN DEFAULT false,
    sms_sent_at TIMESTAMP,
    push_sent BOOLEAN DEFAULT false,
    push_sent_at TIMESTAMP,
    priority VARCHAR(10) DEFAULT 'NORMAL',
    expires_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    version BIGINT
);

-- Audit logs table
CREATE TABLE audit_logs (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT,
    user_name VARCHAR(100),
    employee_id BIGINT,
    employee_code VARCHAR(20),
    action audit_action NOT NULL,
    entity_type VARCHAR(50) NOT NULL,
    entity_id BIGINT,
    old_values TEXT,
    new_values TEXT,
    ip_address VARCHAR(45),
    user_agent VARCHAR(500),
    request_url VARCHAR(500),
    http_method VARCHAR(10),
    session_id VARCHAR(100),
    module VARCHAR(50),
    sub_module VARCHAR(50),
    description VARCHAR(500),
    status VARCHAR(20),
    error_message TEXT,
    duration_ms BIGINT,
    timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    version BIGINT
);

-- Create indexes for better query performance
CREATE INDEX idx_employees_code ON employees(employee_code);
CREATE INDEX idx_employees_email ON employees(email);
CREATE INDEX idx_employees_department ON employees(department_id);
CREATE INDEX idx_employees_status ON employees(status);
CREATE INDEX idx_employees_manager ON employees(reporting_manager_id);
CREATE INDEX idx_employees_deleted ON employees(is_deleted);

CREATE INDEX idx_users_username ON users(username);
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_employee ON users(employee_id);

CREATE INDEX idx_attendance_employee ON attendance(employee_id);
CREATE INDEX idx_attendance_date ON attendance(attendance_date);
CREATE INDEX idx_attendance_status ON attendance(status);
CREATE INDEX idx_attendance_employee_date ON attendance(employee_id, attendance_date);

CREATE INDEX idx_leave_employee ON leave_requests(employee_id);
CREATE INDEX idx_leave_status ON leave_requests(status);
CREATE INDEX idx_leave_dates ON leave_requests(start_date, end_date);
CREATE INDEX idx_leave_approver ON leave_requests(approver_id);

CREATE INDEX idx_leave_balance_employee ON leave_balances(employee_id);
CREATE INDEX idx_leave_balance_year ON leave_balances(year);
CREATE INDEX idx_leave_balance_type ON leave_balances(leave_type);

CREATE INDEX idx_notifications_user ON notifications(user_id);
CREATE INDEX idx_notifications_status ON notifications(status);
CREATE INDEX idx_notifications_type ON notifications(type);
CREATE INDEX idx_notifications_created ON notifications(created_at);

CREATE INDEX idx_audit_user ON audit_logs(user_id);
CREATE INDEX idx_audit_entity ON audit_logs(entity_type, entity_id);
CREATE INDEX idx_audit_action ON audit_logs(action);
CREATE INDEX idx_audit_timestamp ON audit_logs(timestamp);

-- Comments on tables
COMMENT ON TABLE employees IS 'Employee master table containing all employee information';
COMMENT ON TABLE departments IS 'Department master table for organizational structure';
COMMENT ON TABLE designations IS 'Designation/Job title master table';
COMMENT ON TABLE users IS 'User accounts for system access';
COMMENT ON TABLE roles IS 'Role definitions for RBAC';
COMMENT ON TABLE permissions IS 'Granular permissions for access control';
COMMENT ON TABLE attendance IS 'Daily attendance records for employees';
COMMENT ON TABLE leave_requests IS 'Leave applications and approvals';
COMMENT ON TABLE leave_balances IS 'Employee leave balance tracking';
COMMENT ON TABLE notifications IS 'System notifications for users';
COMMENT ON TABLE audit_logs IS 'Comprehensive audit trail for all system changes';
