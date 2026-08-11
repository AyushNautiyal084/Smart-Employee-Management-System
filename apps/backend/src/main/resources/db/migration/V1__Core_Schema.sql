-- =====================================================================
-- V1__Core_Schema.sql
-- Core organizational schema for SEMS
-- Tables: departments, designations, employees, employee_documents
-- Design: VARCHAR + CHECK for enum-mapped columns (matches Hibernate
--         EnumType.STRING schema; avoids PG enum ALTER TYPE pain).
-- =====================================================================

-- Extensions
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- =========================================================================
-- DEPARTMENTS
-- =========================================================================
-- Self-referencing parent_department_id enables org trees (division →
-- department → team). employee_count is denormalized (maintained by
-- trigger) for reporting speed; department_head_id FK is deferred to
-- after employees is created (circular dependency).
-- =========================================================================
CREATE TABLE departments (
    id                    BIGSERIAL       PRIMARY KEY,
    department_code       VARCHAR(20)     NOT NULL UNIQUE,
    name                  VARCHAR(100)    NOT NULL UNIQUE,
    description           VARCHAR(500),
    parent_department_id  BIGINT,
    department_head_id    BIGINT,
    location              VARCHAR(100),
    cost_center           VARCHAR(20),
    is_active             BOOLEAN         NOT NULL DEFAULT true,
    employee_count        INTEGER         NOT NULL DEFAULT 0,
    created_at            TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at            TIMESTAMP,
    created_by            VARCHAR(100),
    updated_by            VARCHAR(100),
    version               BIGINT
);

CREATE INDEX idx_departments_parent ON departments(parent_department_id);

-- =========================================================================
-- DESIGNATIONS
-- =========================================================================
-- grade/level support salary-band tiers independent of department.
-- min/max_salary CHECK range prevents inverted bands.
-- =========================================================================
CREATE TABLE designations (
    id                BIGSERIAL       PRIMARY KEY,
    designation_code  VARCHAR(20)     NOT NULL UNIQUE,
    name              VARCHAR(100)    NOT NULL UNIQUE,
    description       VARCHAR(500),
    department_id     BIGINT          REFERENCES departments(id),
    grade             VARCHAR(20),
    level             INTEGER,
    min_salary        DECIMAL(12,2),
    max_salary        DECIMAL(12,2),
    is_active         BOOLEAN         NOT NULL DEFAULT true,
    is_managerial     BOOLEAN         NOT NULL DEFAULT false,
    created_at        TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP,
    created_by        VARCHAR(100),
    updated_by        VARCHAR(100),
    version           BIGINT,
    CONSTRAINT ck_designations_salary_range
        CHECK (
            (min_salary IS NULL AND max_salary IS NULL)
            OR (max_salary IS NULL)
            OR (max_salary >= min_salary)
        )
);

CREATE INDEX idx_designations_department ON designations(department_id);
CREATE INDEX idx_designations_grade       ON designations(grade);

-- =========================================================================
-- EMPLOYEES
-- =========================================================================
-- Canonical employee record. Soft-deleted via is_deleted / deleted_at /
-- deleted_by (SoftDeletable base class). face_embedding_id is a cross-
-- reference to the AI service's person_id; the actual embedding vector
-- lives in face_profiles (V5) for pgvector search.
-- =========================================================================
CREATE TABLE employees (
    id                        BIGSERIAL       PRIMARY KEY,
    employee_code             VARCHAR(20)     NOT NULL UNIQUE,
    first_name                VARCHAR(100)    NOT NULL,
    last_name                 VARCHAR(100)    NOT NULL,
    middle_name               VARCHAR(100),
    email                     VARCHAR(100)    NOT NULL UNIQUE,
    phone                     VARCHAR(20),
    alternate_phone           VARCHAR(20),
    date_of_birth             DATE,
    gender                    VARCHAR(10)     NOT NULL,
    address                   VARCHAR(500),
    city                      VARCHAR(100),
    state                     VARCHAR(100),
    pincode                   VARCHAR(20),
    country                   VARCHAR(100),
    department_id             BIGINT          REFERENCES departments(id),
    designation_id            BIGINT          REFERENCES designations(id),
    reporting_manager_id      BIGINT          REFERENCES employees(id),
    date_of_joining           DATE            NOT NULL,
    date_of_leaving           DATE,
    status                    VARCHAR(20)     NOT NULL DEFAULT 'ACTIVE',
    employment_type           VARCHAR(20),
    probation_end_date        DATE,
    confirmation_date         DATE,
    pan_number                VARCHAR(10),
    aadhaar_number            VARCHAR(12),
    bank_name                 VARCHAR(100),
    bank_account_number       VARCHAR(30),
    bank_ifsc_code            VARCHAR(15),
    pf_account_number         VARCHAR(30),
    uan_number                VARCHAR(20),
    basic_salary              DECIMAL(12,2),
    photo_url                 VARCHAR(500),
    face_embedding_id         VARCHAR(100),
    face_registered           BOOLEAN         NOT NULL DEFAULT false,
    face_registered_at        TIMESTAMP,
    qualifications            VARCHAR(1000),
    skills                    VARCHAR(500),
    emergency_contact_name    VARCHAR(100),
    emergency_contact_phone   VARCHAR(20),
    emergency_contact_relation VARCHAR(50),
    -- Soft-delete columns (matches SoftDeletable mapped superclass)
    is_deleted                BOOLEAN         NOT NULL DEFAULT false,
    deleted_at                TIMESTAMP,
    deleted_by                VARCHAR(100),
    -- Audit columns (matches BaseEntity)
    created_at                TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                TIMESTAMP,
    created_by                VARCHAR(100),
    updated_by                VARCHAR(100),
    version                   BIGINT,
    -- Check constraints replacing PG enum types
    CONSTRAINT ck_employees_gender
        CHECK (gender IN ('MALE','FEMALE','OTHER')),
    CONSTRAINT ck_employees_status
        CHECK (status IN ('ACTIVE','INACTIVE','ON_LEAVE','SUSPENDED','TERMINATED','RESIGNED')),
    CONSTRAINT ck_employees_employment_type
        CHECK (employment_type IS NULL
               OR employment_type IN ('PERMANENT','CONTRACT','TEMPORARY','INTERN','CONSULTANT')),
    CONSTRAINT ck_employees_date_of_leaving
        CHECK (date_of_leaving IS NULL OR date_of_leaving >= date_of_joining),
    CONSTRAINT ck_employees_basic_salary
        CHECK (basic_salary IS NULL OR basic_salary >= 0)
);

CREATE INDEX idx_employees_department  ON employees(department_id);
CREATE INDEX idx_employees_designation ON employees(designation_id);
CREATE INDEX idx_employees_status      ON employees(status);
CREATE INDEX idx_employees_manager     ON employees(reporting_manager_id);
CREATE INDEX idx_employees_deleted     ON employees(is_deleted);
CREATE INDEX idx_employees_name        ON employees(first_name, last_name);

-- =========================================================================
-- EMPLOYEE DOCUMENTS
-- =========================================================================
-- Stores metadata for uploaded files (physical storage in object store
-- or filesystem). ON DELETE CASCADE fires only on physical employee
-- deletion, which is rare (soft-delete is the norm).
-- =========================================================================
CREATE TABLE employee_documents (
    id                BIGSERIAL       PRIMARY KEY,
    employee_id       BIGINT          NOT NULL REFERENCES employees(id) ON DELETE CASCADE,
    document_type     VARCHAR(50)     NOT NULL,
    document_name     VARCHAR(255)    NOT NULL,
    original_filename VARCHAR(255),
    stored_filename   VARCHAR(255)    NOT NULL,
    file_path         VARCHAR(500)    NOT NULL,
    file_size         BIGINT,
    mime_type         VARCHAR(100),
    description       VARCHAR(500),
    uploaded_by       VARCHAR(100),
    uploaded_at       TIMESTAMP       DEFAULT CURRENT_TIMESTAMP,
    created_at        TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP,
    created_by        VARCHAR(100),
    updated_by        VARCHAR(100),
    version           BIGINT,
    CONSTRAINT ck_emp_doc_file_size CHECK (file_size IS NULL OR file_size >= 0)
);

CREATE INDEX idx_document_employee_id ON employee_documents(employee_id);
CREATE INDEX idx_document_type        ON employee_documents(document_type);
CREATE INDEX idx_document_uploaded_at ON employee_documents(uploaded_at);

-- =========================================================================
-- DEFERRED FOREIGN KEYS (break circular dependency)
-- =========================================================================
ALTER TABLE departments
    ADD CONSTRAINT fk_departments_parent
        FOREIGN KEY (parent_department_id) REFERENCES departments(id),
    ADD CONSTRAINT fk_departments_head
        FOREIGN KEY (department_head_id) REFERENCES employees(id);

-- =========================================================================
-- TABLE COMMENTS
-- =========================================================================
COMMENT ON TABLE  departments        IS 'Organizational hierarchy with self-referencing parent tree';
COMMENT ON TABLE  designations       IS 'Job titles / positions with salary bands';
COMMENT ON TABLE  employees          IS 'Employee master; source-of-truth. Soft-deleted.';
COMMENT ON TABLE  employee_documents IS 'Uploaded employee files (ID proofs, certificates, etc.)';
COMMENT ON COLUMN employees.face_embedding_id
    IS 'Cross-reference to AI service person_id; actual vector in face_profiles';
COMMENT ON COLUMN employees.version  IS 'Optimistic locking version (JPA @Version)';
