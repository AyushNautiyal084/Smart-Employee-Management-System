<title>SRS — Smart Employee Management System</title>

## 1 Introduction

### 1.1 Purpose
The **Smart Employee Management System (SEMS)** is an enterprise-grade web application for THDC India Limited that consolidates employee lifecycle management, attendance tracking with AI-powered face recognition, leave management with multi-level approval workflows, real-time notifications, and comprehensive audit logging into a single, role-based platform.

### 1.2 Scope
SEMS covers the full employee journey — from onboarding through separation — and equips administrators, HR staff, managers, and employees with distinct, role-appropriate interfaces and capabilities.

### 1.3 Definitions

| Term | Meaning |
|---|---|
| **SEMS** | Smart Employee Management System |
| **THDC** | THDC India Limited |
| **RBAC** | Role-Based Access Control |
| **JWT** | JSON Web Token — stateless authentication mechanism |
| **pgvector** | PostgreSQL extension enabling vector similarity search for face embeddings |
| **Liveness check** | Anti-spoofing verification that a face belongs to a live human, not a photo or screen |

## 2 Overall Description

### 2.1 User Characteristics
- **SUPER_ADMIN** — Full system access; manages all tenants and system-level settings
- **ADMIN** — Organisation-level configuration; manages all modules
- **HR** — Manages employees, departments, designations, leave configuration
- **MANAGER** — Approves leave and views team attendance; limited to their reporting chain
- **EMPLOYEE** — Uses self-service: records attendance, applies for leave, views own data

### 2.2 Technology Stack

| Layer | Technology |
|---|---|
| Frontend | React 19 + TypeScript + Vite + Tailwind CSS + shadcn/ui |
| Backend API | Java 21 + Spring Boot 3.3 + Spring Security + Spring Data JPA |
| AI Service | Python 3.11 + FastAPI + InsightFace + OpenCV + ONNX Runtime |
| Database | PostgreSQL 16 with pgvector (512-dim face embeddings) |
| Cache | Redis 7 |
| Reverse Proxy | Nginx |
| Migrations | Flyway |
| Object Mapping | MapStruct |
| Code Generation | Lombok |

### 2.3 Module Overview

| Module | Key Capabilities |
|---|---|
| Employee Management | Onboarding, profile CRUD, documents, salary info, emergency contacts, soft-delete |
| Attendance | Face-recognition check-in/out, shift-based schedules, GPS capture, regularisation |
| Leave Management | Multi-type leave, balance ledger, multi-level approval, leave calendar |
| Face Recognition | Enrollment, liveness check, identity match via pgvector similarity search |
| Notifications | In-app, email, SMS, push; templated, preference-driven, device tokens |
| Reports | Attendance summaries, leave analytics, department reports, export to PDF/Excel |
| Audit Logging | Every mutation logged to a partitioned archive table with monthly roll-up |
| Authentication | JWT access + refresh tokens, password reset flow, role-based API access |

## 3 Functional Requirements

### 3.1 Authentication & Authorisation
- JWT access token (15-min TTL) + refresh token (7-day TTL, stored in DB)
- Secure logout with token invalidation; logout-all terminates all user sessions
- Forgot-password sends time-limited reset token; reset-password consumes it
- Role-annotated Spring Security path rules:
  - `/api/v1/auth/**` — permit all
  - `/api/v1/admin/**` — ADMIN only
  - `/api/v1/hr/**` — ADMIN or HR
  - `/api/v1/manager/**` — ADMIN, HR, or MANAGER
  - All other paths — authenticated users

### 3.2 Employee Management
- CRUD on employees with generated employee codes (`EMP-XXXXX`)
- Soft-delete (retain for audit; cascade to users)
- Document upload (files stored on disk; metadata in DB)
- Department and designation management (CRUD, soft-delete)
- Filter by department, employment status, manager

### 3.3 Attendance
- Daily attendance record per employee (status: PRESENT, ABSENT, LATE, ON_LEAVE, HOLIDAY)
- Face-recognition verification at check-in and check-out
- Punch events (timestamped in/out events within a day)
- Regularisation requests for corrections
- Shift schedule assignment (shift name, start time, end time)
- Attendance analytics (summary by period, department breakdown)

### 3.4 Leave Management
- Configurable leave types (CL, PL, SL, ML, PTL, CO + custom)
- Leave balance ledger (accrual, deduction, carry-forward)
- Multi-level approval chain (1 → 2 → … → N approvers)
- Leave calendar showing team availability
- Cancellation by employee before final approval
- Rejection by any approver in the chain
- Holiday management (company-wide, regional, optional)

### 3.5 Face Recognition (AI Service)
- **Enroll** — Detect face in photo → extract 512-dim InsightFace embedding → store in pgvector
- **Verify** — Liveness check (blink/head-movement via MediaPipe) + embedding match against enrolled profiles; threshold 0.5 cosine similarity
- **Register** — Combined enroll + create face_profile record
- Vector search: `cosine_distance < 0.5` across all enrolled profiles

### 3.6 Notifications
- Four channels: IN_APP, EMAIL, SMS, PUSH
- Template-driven (subject + body with placeholders)
- Per-user delivery preferences
- Device tokens for push notifications
- Unread count, mark-as-read, mark-all-read

### 3.7 Audit Logging
- Every write operation logged: who, what table/row, old/new values, timestamp, IP
- Live table (`audit_logs`) + monthly-partitioned archive (`audit_logs_archive`)
- Partitioning enforced at DB level with `txid_current()`-based routing

### 3.8 Reports
- Leave summary (employee, date range) → PDF/Excel export
- Leave by department (aggregated, date range)
- Leave by employee (per-employee breakdown, date range)
- Dashboard stats (counts by type, trends)

## 4 Non-Functional Requirements

| Requirement | Target |
|---|---|
| Availability | 99 % uptime |
| Response time | API < 200 ms (p95) at normal load |
| Concurrent users | ≥ 500 simultaneous sessions |
| Data retention | Audit logs retained ≥ 7 years |
| Password storage | BCrypt with cost factor 12 |
| JWT security | HS256, secret ≥ 256 bits |
| Face data | Never stored as images; only vector embeddings |
| Compliance | GDPR-adjacent data practices; no PII in logs |

## 5 Data Architecture

31 database tables across 9 Flyway migrations:

| Migration | Tables |
|---|---|
| V1__Core_Schema | departments, designations, employees, employee_documents |
| V2__Rbac_Auth_Schema | permissions, roles, role_permissions, users, user_roles, password_reset_tokens, refresh_tokens |
| V3__Attendance_Schema | shifts, devices, attendance, punch_events, regularization_requests |
| V4__Leave_Schema | leave_types, holidays, leave_balances, leave_requests, leave_approvals |
| V5__Face_Recognition_Schema | face_profiles, face_enrollment_history, face_verification_attempts |
| V6__Notification_Schema | notification_templates, notifications, notification_preferences, device_tokens |
| V7__Audit_Schema | audit_logs, audit_logs_archive |
| V8__Functions_Views_Triggers | DB functions + triggers (ledger, overlap prevention, counters) |
| V9__Seed_Master_Data | Bootstrap data (roles, permissions, leave types, default admin) |

## 6 Acceptance Criteria

| ID | Criterion |
|---|---|
| AC-01 | User can log in with username/password and receive JWT access + refresh tokens |
| AC-02 | Admin can create an employee; employee code is auto-generated |
| AC-03 | Employee can enroll a face profile; profile is stored as 512-dim pgvector |
| AC-04 | Employee can check in via face verification; liveness must pass |
| AC-05 | Employee can apply for leave; request enters approval chain |
| AC-06 | Manager sees pending leave requests from direct reports |
| AC-07 | Approved leave reduces leave balance atomically (DB trigger) |
| AC-08 | Employee receives in-app notification on leave approval/rejection |
| AC-09 | Admin can view audit log filtered by table, user, date range |
| AC-10 | All API endpoints return consistent `ApiResponse` envelope |
| AC-11 | Unauthenticated requests to protected endpoints return 401 |
| AC-12 | Role-restricted endpoints return 403 for unauthorized roles |