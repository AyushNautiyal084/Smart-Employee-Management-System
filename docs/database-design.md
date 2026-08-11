<title>Database Design — Smart Employee Management System</title>

> PostgreSQL 16 + pgvector. Flyway migrations in `apps/backend/src/main/resources/db/migration/`. 31 tables across 9 migrations.

## Migration Overview

| # | File | Purpose |
|---|---|---|
| V1 | `V1__Core_Schema.sql` | Core org structure |
| V2 | `V2__Rbac_Auth_Schema.sql` | Authentication & RBAC |
| V3 | `V3__Attendance_Schema.sql` | Attendance tracking |
| V4 | `V4__Leave_Schema.sql` | Leave management |
| V5 | `V5__Face_Recognition_Schema.sql` | Face embeddings (pgvector) |
| V6 | `V6__Notification_Schema.sql` | Notification system |
| V7 | `V7__Audit_Schema.sql` | Audit logging (partitioned) |
| V8 | `V8__Functions_Views_Triggers.sql` | DB logic layer |
| V9 | `V9__Seed_Master_Data.sql` | Reference & bootstrap data |

---

## V1 — Core Schema (4 tables)

### departments
`id, name (UNIQUE), code (UNIQUE), description, parent_id → departments(id), is_active, created_at, updated_at, deleted_at`

### designations
`id, title (UNIQUE), level, description, is_active, created_at, updated_at, deleted_at`

### employees
`id, employee_code (UNIQUE, gen: EMP-XXXXX), first_name, last_name, email (UNIQUE), phone, date_of_birth, date_of_joining, department_id → departments, designation_id → designations, manager_id → employees(self-ref), employment_type (FULL_TIME/PART_TIME/CONTRACT), salary, status (ACTIVE/INACTIVE/TERMINATED/ON_LEAVE), user_id → users(id), face_enrolled BOOLEAN, created_at, updated_at, deleted_at`

### employee_documents
`id, employee_id → employees, name, type, file_path, file_size, mime_type, uploaded_at, created_at, updated_at`

---

## V2 — RBAC & Auth (7 tables)

### permissions
`id, name (UNIQUE), description, resource, action (CREATE/READ/UPDATE/DELETE/*), created_at`

### roles
`id, name (UNIQUE: SUPER_ADMIN, ADMIN, HR, MANAGER, EMPLOYEE), description, is_active, created_at, updated_at`

### role_permissions
`role_id → roles, permission_id → permissions` (PK = both)

### users
`id, username (UNIQUE), email (UNIQUE), password_hash (BCrypt), employee_id → employees (UNIQUE), is_active, last_login, created_at, updated_at`

### user_roles
`user_id → users, role_id → roles` (PK = both)

### password_reset_tokens
`id, user_id → users, token_hash, expires_at, used_at, created_at`

### refresh_tokens
`id, user_id → users, token_hash, expires_at, revoked_at, created_at, ip_address, user_agent`

---

## V3 — Attendance (5 tables)

### shifts
`id, name, start_time (TIME), end_time (TIME), grace_period_minutes, is_active, created_at`

### devices
`id, name, type (BIOMETRIC/FACE_RECOGNITION/KIOSK), location, is_active, last_sync, created_at`

### attendance
`id, employee_id → employees, date (DATE, UNIQUE with employee), check_in, check_out, status (PRESENT/ABSENT/LATE/ON_LEAVE/HOLIDAY), shift_id → shifts, total_hours, late_minutes, early_minutes, remarks, device_id → devices, latitude, longitude, created_at, updated_at`

### punch_events
`id, attendance_id → attendance, employee_id → employees, type (CHECK_IN/CHECK_OUT), timestamp, device_id → devices, latitude, longitude, is_manual, verified BOOLEAN, created_at`

### regularization_requests
`id, employee_id → employees, attendance_id → attendance, reason, status (PENDING/APPROVED/REJECTED), reviewed_by → users, reviewed_at, comment, created_at, updated_at`

---

## V4 — Leave Management (5 tables)

### leave_types
`id, name, code (UNIQUE: CL/PL/SL/ML/PTL/CO), description, max_days_per_year, accrual_frequency (MONTHLY/YEARLY/ONE_TIME), is_paid BOOLEAN, is_active, created_at, updated_at`

### holidays
`id, name, date (DATE), type (COMPANY_WIDE/REGIONAL/OPTIONAL), year, applicable_departments (TEXT[], null=all), is_recurring BOOLEAN, created_at, updated_at`

### leave_balances
`id, employee_id → employees, leave_type_id → leave_types, year, entitled_days, used_days, pending_days, available_days (computed), carried_forward, expires_at, created_at, updated_at` (UNIQUE: employee+leave_type+year)

### leave_requests
`id, employee_id → employees, leave_type_id → leave_types, start_date, end_date, total_days, half_day BOOLEAN, reason, status (DRAFT/PENDING/APPROVED/REJECTED/CANCELLED), current_level INT, created_at, updated_at`

### leave_approvals
`id, leave_request_id → leave_requests, approver_id → users, level INT, status (PENDING/APPROVED/REJECTED), comment, decided_at, created_at`

---

## V5 — Face Recognition (pgvector) (3 tables)

### face_profiles
`id BIGSERIAL, employee_id → employees (UNIQUE), embedding vector(512), quality_score FLOAT, enrolled_at, last_verified, is_active, created_at, updated_at`

### face_enrollment_history
`id, profile_id → face_profiles, enrollment_type (INITIAL/UPDATE), image_hash (SHA256), quality_score, result_status, error_message, ip_address, created_at`

### face_verification_attempts
`id, profile_id → face_profiles, employee_id → employees, similarity_score FLOAT, liveness_passed BOOLEAN, result (MATCH/NO_MATCH/AMBIGUOUS/LIVENESS_FAILED), request_ip, attempt_timestamp, created_at`

---

## V6 — Notifications (4 tables)

### notification_templates
`id, name (UNIQUE), channel (IN_APP/EMAIL/SMS/PUSH), subject, body (placeholders: {name}, {date}, etc.), is_active, created_at, updated_at`

### notifications
`id, user_id → users, template_id → notification_templates, channel, subject, body, data (JSONB), is_read BOOLEAN, read_at, created_at, read_by → users`

### notification_preferences
`id, user_id → users, channel, template_type, enabled BOOLEAN, created_at, updated_at`

### device_tokens
`id, user_id → users, token, platform (ANDROID/IOS/WEB), device_name, is_active BOOLEAN, created_at, updated_at`

---

## V7 — Audit Logging (partitioned) (2 tables)

### audit_logs
`id BIGSERIAL, user_id → users, action (CREATE/UPDATE/DELETE), table_name, record_id, old_values JSONB, new_values JSONB, ip_address, user_agent, txid, created_at` (child tables: `audit_logs_YYYY_MM`, route via `create_audit_archive_partition()`)

### audit_logs_archive
`id BIGINT, user_id, action, table_name, record_id, old_values, new_values, ip_address, user_agent, txid, created_at, partition_name` (partitioned by `partition_name`)

---

## V8 — Functions, Views & Triggers

**`generate_employee_code()`** → `EMP-XXXXX` by finding MAX(code) and incrementing.

**`calculate_years_of_service(date)`** → years between `date_of_joining` and today (or supplied date), as NUMERIC(5,2).

**`trg_update_leave_balance_on_insert`** — AFTER INSERT on `leave_requests` where `status = 'APPROVED'`: debits `available_days` from `leave_balances`. Atomic, prevents double-spend.

**`trg_prevent_overlapping_leave`** — BEFORE INSERT on `leave_requests`: raises exception if dates overlap with an existing approved request for same employee/leave_type.

**`emp_leave_balance_view`** — denormalised join: employee name, leave type, year, entitled, used, pending, available.

**`emp_attendance_summary_view`** — month + employee + shift + total hours + late count + early count.

---

## V9 — Seed Master Data

Roles: SUPER_ADMIN, ADMIN, HR, MANAGER, EMPLOYEE (ON CONFLICT DO NOTHING)

Permissions: ~20 granular permissions across modules (employees.crud, attendance.record, leave.approve, etc.)

Leave types: CL (12 days/yr), PL (10), SL (5), ML (180, one-time), PTL (60, one-time), CO (as applicable)

Default admin: `admin` / `Admin@123` (BCrypt hash pre-computed)

Default shift: `General Shift` 09:00–18:00, 15 min grace

---

## Key Relationships Diagram

```
users ←──────────── user_roles ──────────── roles
 │                  (M:N)                 │
 │◄──── employees.users (1:1)           │
 │                                         │
 └─── employees                           │
       ├── department ─→ departments       │
       ├── designation ─→ designations     │
       ├── manager ─→ employees (self)     │
       ├── documents → employee_documents │
       ├── attendance → attendance        │
       │     └── punch_events             │
       ├── leave_balances → leave_requests │
       │     └── leave_approvals           │
       ├── face_profile → face_profiles   │
       ├── notifications → notifications  │
       └── audit_logs
```

---

## Index Strategy

- `employees(employee_code)` — unique lookup
- `employees(department_id, status)` — admin list filter
- `attendance(employee_id, date)` — daily record fetch
- `leave_requests(employee_id, status, start_date)` — leave calendar
- `leave_balances(employee_id, leave_type_id, year)` — balance check
- `face_profiles(embedding)` — pgvector ivfflat index for similarity search
- `audit_logs(table_name, created_at)` — log queries
- `refresh_tokens(token_hash)` — logout/invalidate