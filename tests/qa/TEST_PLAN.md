# SEMS — Enterprise Test Plan

| | |
|---|---|
| **System** | Smart Employee Management System (SEMS) |
| **Document Owner** | QA Engineering |
| **Version** | 1.0.0 |
| **Applies To** | `sems-backend` (Java 21 / Spring Boot 3.3.2), `sems-frontend` (React 19 / TypeScript / Vite), `sems-ai-service` (FastAPI / InsightFace / OpenCV) |
| **Last Updated** | 2026-08-12 |

---

## 1. Introduction

### 1.1 Purpose

This Test Plan defines the overall quality strategy, scope, resources, environments, schedules, and exit criteria for SEMS. It is the governing document for all functional, integration, security, performance, and face-recognition test activities referenced by:

- `TEST_CASES.md` — executable functional/API/DB test cases
- `SECURITY_TEST_PLAN.md` — OWASP-aligned security test campaign
- `PERFORMANCE_TEST_PLAN.md` — load/stress/spike/endurance campaigns
- `FACE_TEST_DATASET.md` — face dataset strategy, liveness vectors, and threshold tuning

### 1.2 Objectives

1. Verify that every module meets its functional specification, referencing the exact controllers, services, and endpoints described in Section 3.
2. Validate role-based access control (`@PreAuthorize` + `hasRole`/`hasAuthority`) across all 15 controllers.
3. Prove data integrity invariants enforced at both application and database layers (unique constraints, `CHECK` constraints, `BEFORE INSERT OR UPDATE` triggers, Flyway migrations V1–V11).
4. Confirm the face-recognition pipeline (detect → embed → match → liveness) meets accuracy, latency, and anti-spoof requirements.
5. Demonstrate the system meets non-functional requirements: 50 concurrent users, P95 latency budgets, 4+ hour endurance, and OWASP Top 10 security posture.

### 1.3 Scope

**In scope**

| Area | Artifact |
|---|---|
| Authentication & session mgmt | `AuthController`, `AuthServiceImpl`, `JwtService`, Redis token store |
| RBAC / Users / Roles / Permissions | `RoleController`, `PermissionController`, `SecurityConfig`, `V2__Rbac_Auth_Schema.sql` |
| Employee lifecycle | `EmployeeController`, `EmployeeServiceImpl`, `V1__Core_Schema.sql` |
| Org structure | `DepartmentController`, `DesignationController` |
| Attendance | `AttendanceController`, `AttendanceServiceImpl`, `AttendanceScopeResolver`, `V3__Attendance_Schema.sql`, `V10__Add_Shift_Times_To_Attendance.sql` |
| Leave | `LeaveRequestController`, `LeaveRequestServiceImpl`, `V4__Leave_Schema.sql`, overlap trigger in `V8__Functions_Views_Triggers.sql` |
| Face recognition | `FaceRecognitionController`, `FaceRecognitionService`, AI service `faces.py`, `verify.py`, `liveness.py` |
| Holidays | `HolidayController` |
| Notifications | `NotificationController` |
| Dashboard | `DashboardController` |
| Reports | `ReportController`, read-model views in `V8__Functions_Views_Triggers.sql` |
| DB integrity & migrations | Flyway `db/migration/V1__…V11__…` |
| API contract & error contract | `GlobalExceptionHandler`, Swagger `/v3/api-docs`, `springdoc` |

**Out of scope**

- Third-party payroll engines consuming exported data (interfacing only).
- Mobile native clients (the mobile check-in path is exercised via the `source=MOBILE` API contract only).
- On-prem hardware biometric devices beyond the `attendance_devices` heartbeat/registration API.

---

## 2. Test Strategy

### 2.1 Test Pyramid

| Layer | Tech | Where | Coverage Target |
|---|---|---|---|
| Unit | JUnit 5 / Mockito (backend), Vitest (frontend), pytest (AI) | `src/test` | ≥ 80% line, ≥ 70% branch (JaCoCo gate) |
| Integration | `@SpringBootTest` + Testcontainers PostgreSQL 16, H2 avoided | `src/test/java/**` | All repository + Flyway migration scenarios |
| Contract | Spring MockMvc + `MockRestServiceServer` for AI client; OpenAPI diff | CI `verify` stage | All public endpoints `{200, 4xx, 5xx}` |
| E2E | Playwright (frontend), REST-assured chains (backend) | `tests/e2e` | Critical user journeys (Section 6.4) |
| Non-functional | k6 (perf), OWASP ZAP / Semgrep (sec), custom blink-vector harness (face) | `PERFORMANCE_TEST_PLAN.md`, `SECURITY_TEST_PLAN.md`, `FACE_TEST_DATASET.md` | See each plan's exit criteria |

### 2.2 Test Data Strategy

| Layer | Data Source | Retention |
|---|---|---|
| Unit | In-memory fixtures / `@MockBean` | ephemeral |
| Integration | Testcontainers `postgres:16` (profile `test`: `jdbc:tc:postgresql:16:///sems_test`, `ddl-auto: create-drop`, Flyway disabled) + seed data | per-run |
| QA env | Anonymized prod-shaped snapshot (`sems_qa`) loaded via `V9__Seed_Master_Data.sql` + synthetic generator | weekly refresh |
| AI service | Synthetic + licensed face corpus per `FACE_TEST_DATASET.md` | versioned dataset |

**PII handling** — All non-prod data is synthetic or anonymized. Real PII fields (`panNumber`, `aadhaarNumber`, `bankAccountNumber`, `bankIfscCode`, `pfAccountNumber`, `uanNumber`) must be masked in any screen capture or defect attachment. See `SECURITY_TEST_PLAN.md` §PII.

### 2.3 Environments

| Env | Purpose | Configuration |
|---|---|---|
| `dev` | Local development, exploratory tests | Profile `dev`: `ddl-auto: update`, Flyway disabled, `show-sql: true` |
| `test` | CI integration tests | Profile `test`: Testcontainers, `create-drop` |
| `qa` | Functional/regression/security/perf campaigns | Profile `qa`: Flyway `validate` ON, Prometheus ON, Redis ON |
| `staging` | Pre-production rehearsal (full data) | Profile `prod`: `ddl-auto: validate`, WARN logging, mail health disabled |
| `prod` | Live | Profile `prod`; monitoring via `/actuator/health`, `/actuator/metrics`, `/actuator/prometheus` |

---

## 3. Modules Under Test (Reference Model)

| # | Module | Controller / Class | Key Endpoints |
|---|---|---|---|
| 1 | Authentication | `AuthController` | `POST /api/v1/auth/login`, `/refresh`, `/logout`, `/logout-all`, `/forgot-password`, `/reset-password`, `/change-password` |
| 2 | RBAC / Users / Roles / Permissions | `RoleController`, `PermissionController` | `GET /api/v1/roles`, `GET /roles/{name}`, `POST /roles`, `PUT /roles/{name}`, `GET /permissions`, `GET /permissions/{name}` |
| 3 | Employees | `EmployeeController` | `GET/POST /api/v1/employees`, `GET/PUT/DELETE /employees/{id}`, `GET /employees/code/{code}`, `GET /employees/search`, `PATCH /employees/{id}/status`, `/deactivate`, `/reactivate`, `GET /employees/managers`, `/exists/code/{code}`, `/exists/email/{email}` |
| 4 | Employee Documents | `EmployeeController` (document sub-resource) | `GET/POST /employees/{id}/documents`, `DELETE /documents/{docId}`, `GET /documents/{docId}/download` |
| 5 | Departments | `DepartmentController` | `GET/POST /api/v1/departments`, `GET/PUT/DELETE /departments/{id}`, `GET /departments/exists/code/{code}` |
| 6 | Designations | `DesignationController` | `GET/POST /api/v1/designations`, `GET/PUT/DELETE /designations/{id}`, `GET /designations/exists/code/{code}` |
| 7 | Attendance | `AttendanceController` | `GET/POST /api/v1/attendance`, `GET /attendance/my-summary`, `GET /attendance/analytics` |
| 8 | Leave | `LeaveRequestController` | `GET/POST /api/v1/leave/requests`, `GET /leave/requests/team`, `/pending`, `PUT /leave/requests/{id}/approve`, `/reject`, `/cancel`, `GET /leave/requests/balance`, `/calendar` |
| 9 | Face Recognition | `FaceRecognitionController` | `GET /api/v1/face/{employeeId}`, `POST /face/enroll/{employeeId}`, `DELETE /face/{employeeId}`, `POST /face/match` |
| 10 | Holidays | `HolidayController` | `GET /api/v1/holidays`, `GET /holidays/all`, `GET/PUT/DELETE /holidays/{id}`, `POST /holidays` |
| 11 | Notifications | `NotificationController` | `GET /api/v1/notifications`, `GET /notifications/unread-count`, `PATCH /notifications/{id}/read`, `PATCH /notifications/read-all` |
| 12 | Dashboard | `DashboardController` | `GET /api/v1/dashboard/stats`, `/manager/stats`, `/my-stats`, `/recent-activity`, `/leave-analytics` |
| 13 | Reports | `ReportController` | `GET /api/v1/reports/leave/summary`, `/by-department`, `/by-employee` |
| 14 | AI Face Service | FastAPI `faces.py`, `verify.py` | `POST /api/v1/faces/detect`, `/align`, `/embed`, `/match`, `/register`, `GET/DELETE /faces/{person_id}`, `POST /api/v1/verify/attendance` |
| 15 | DB Integrity | Flyway migrations, `V8__Functions_Views_Triggers.sql` | Triggers, functions, views (Section 8) |

---

## 4. Test Levels

### 4.1 Unit Testing

**Backend (JUnit 5 + Mockito + JaCoCo 0.8.12, SpotBugs 4.8.6 gate)**

| Class | Focus |
|---|---|
| `AuthServiceImpl` | lockout counting, `locked_until` expiry, token rotation, Redis blacklist |
| `JwtService` | HS256 signature, claim construction (`type`, `roles`, `permissions`), 15-min access / 7-day refresh |
| `EmployeeServiceImpl` | duplicate code/email guards, temp password provisioning, cache eviction |
| `LeaveRequestServiceImpl` | working-day counting (excl. Sat/Sun), half-day validation, balance math, approver resolution |
| `AttendanceServiceImpl` | late detection vs 9:00 shift, check-out, scope resolution |
| `FaceRecognitionService` (mock `FaceClient`) | enrollment, status, delete, threshold pass/fail |

**Frontend (Vitest)** — `TokenManager` (expiry decode), `apiClient` request/refresh-on-401 retry, `qs()` builder, Zustand auth store transitions.

**AI (pytest + `FakeFaceEngine`)** — `BlinkLivenessDetector` state machine (OPEN → CLOSED → OPEN with hysteresis thresholds `EAR <= 0.23` closed / `>= 0.26` recovered), blur variance floor `100.0`, face-size floor `40px`, `FaceService.match` cosine threshold.

### 4.2 Integration Testing

| Scenario | Technique |
|---|---|
| Flyway V1–V11 apply cleanly on PG16 | Testcontainers + `flyway:migrate` (profile `test`) |
| JPA mappings match DDL (`ddl-auto: validate`) | Prod profile boot against migrated schema |
| Triggers: dept count, leave-type sync, overlap rejection | Direct SQL via `JdbcTemplate` |
| Redis session/token store | `@DataRedisTest` + embedded/test Redis |
| AI client timeout/error mapping | `MockRestServiceServer` |
| Kafka-less cross-service flows | REST-assured chain tests against `test` profile |

### 4.3 System Testing

Full API + UI functional pass per `TEST_CASES.md` on the `qa` environment.

### 4.4 Acceptance / E2E

Playwright journeys in Section 6.4, executed against `staging` after each release candidate.

---

## 5. Entry / Exit / Suspension Criteria

### 5.1 Entry Criteria (for system test phase)

- [x] All Flyway migrations V1–V11 apply cleanly; `ddl-auto: validate` passes in prod profile.
- [x] `mvn -pl apps/backend verify` (Surefire + Failsafe) green; JaCoCo ≥ 80% line.
- [x] Frontend builds with `tsc -b && vite build`; no ESLint errors.
- [x] AI service unit tests green with `FakeFaceEngine`.
- [x] QA environment provisioned with `V9__Seed_Master_Data.sql` seed data.
- [x] Known high-risk defects from prior release fixed and re-tested.

### 5.2 Exit Criteria

| Criterion | Threshold |
|---|---|
| Functional pass rate | 100% of Priority 1 (Critical) + 95% of Priority 2 (High) |
| Open Critical/High defects | 0 (must-fix) |
| Medium defects | ≤ 5 with documented workarounds |
| API contract | 100% of documented endpoints respond per OpenAPI for valid requests |
| Security | No Critical/High OWASP findings; medium accepted with risk note |
| Performance | 50 concurrent users at steady state, error rate < 1%, P95 < SLO |
| Face accuracy | FRR/FAR targets in `FACE_TEST_DATASET.md` §7 met on holdout set |
| Regression | Full smoke suite green in final regression window |

### 5.3 Suspension Criteria

- A P1/P2 defect blocks a module such that < 50% of its planned cases can execute.
- Environment failure (DB, Redis, AI service) persists > 1 working day.
- A security vulnerability permitting unauthorized data access is discovered and not immediately mitigable.

Resume when the blocker is fixed, verified, and documented in the Defect Register.

---

## 6. Test Execution & Risk-Based Prioritization

### 6.1 Risk Classification

| Priority | Definition | Modules |
|---|---|---|
| **P1 Critical** | Financial/HR correctness, security boundary, data loss | Auth, RBAC, Leave, Attendance, Face, DB integrity |
| **P2 High** | Core CRUD correctness, cross-module flows | Employees, Departments, Designations, Reports |
| **P3 Medium** | UX, minor validation, informational | Dashboard, Holidays, Notifications |
| **P4 Low** | Cosmetic, localization | UI polish |

### 6.2 Risk-Based Order of Execution

1. **Auth + RBAC** (security boundary) — run first; every later test depends on a valid session.
2. **Leave + Attendance** (business-critical, DB triggers) — highest financial impact.
3. **Face recognition** (novel algorithm, anti-spoof) — longest execution, start early in parallel.
4. **Employees + org structure** (foundation data).
5. **Reports + Dashboard** (aggregations over the above).
6. **Holidays + Notifications** (peripheral).
7. **Non-functional** (security, performance) — in parallel with functional smoke.

### 6.3 Regression Strategy

- **Smoke (every commit):** `AuthController.login → EmployeeController.getEmployees → LeaveRequestController.getLeaveBalance → AttendanceController.getAttendances → FaceRecognitionController.getFaceStatus`. ~10 min.
- **Full regression (each sprint / RC):** `TEST_CASES.md` full suite (~1,600 assertions) + security scan + k6 smoke.
- **Selected regression (bug fix):** impacted module + upstream dependents per traceability matrix (Section 11).
- **Automation:** CI runs smoke on every merge; nightly runs full regression on `qa`.

### 6.4 Critical User Journeys (E2E)

| ID | Journey | Modules | Roles |
|---|---|---|---|
| E2E-01 | HR onboards employee → user provisioned → temp password login → forced change | Employees, Auth | HR |
| E2E-02 | Employee applies leave → manager approves → balance adjusts | Leave | EMPLOYEE, MANAGER |
| E2E-03 | Employee check-in via face → attendance recorded LATE | Attendance, Face | EMPLOYEE |
| E2E-04 | Admin creates role with permissions → assigns to user → permission takes effect | RBAC | ADMIN |
| E2E-05 | Manager views team dashboard + leave report → exports | Dashboard, Reports | MANAGER |

---

## 7. Automation Strategy

### 7.1 Tools Matrix

| Layer | Tool | Version / Config | Purpose |
|---|---|---|---|
| Backend unit | JUnit 5 + Mockito | Surefire 3.3.1 | Unit tests |
| Backend integration | Testcontainers | 1.20.1 (`postgres:16`) | DB-integrated tests |
| Backend contract | Spring MockMvc + REST-assured | Failsafe 3.3.1 | API contract |
| Backend coverage | JaCoCo | 0.8.12 | Coverage gate (≥80% line) |
| Static analysis | SpotBugs | 4.8.6 | Bug patterns gate |
| Frontend | Vitest + React Testing Library | vite 6 | Component/unit |
| E2E | Playwright | latest | Browser journeys |
| AI | pytest + `FakeFaceEngine` | — | Engine unit tests |
| Performance | k6 | v0.49+ | Scripts in `PERFORMANCE_TEST_PLAN.md` |
| Security | OWASP ZAP + Semgrep | — | DAST/SAST |
| API docs | springdoc | swagger-ui `/swagger-ui.html` | Contract baseline |

### 7.2 CI/CD Integration (`.github/workflows`)

| Pipeline | Triggers | Stages | Gates |
|---|---|---|---|
| `backend-ci` | PR + push to main | compile → unit → integration (Testcontainers) → JaCoCo → SpotBugs → `verify` | coverage ≥80%, SpotBugs fail-on-error, all tests green |
| `frontend-ci` | PR + push to main | `npm ci` → `tsc -b` → `vite build` → lint → vitest → (deploy preview) | build + lint + tests green |
| `ai-service-ci` | PR + push to main | lint (ruff) → pytest (fake engine) → Docker build → Trivy scan | tests green, no critical CVEs |
| `e2e-nightly` | nightly / on RC | boot stack (docker-compose) → Playwright journeys → screenshot + trace artifact | E2E-01..05 green |
| `perf-nightly` | nightly | k6 smoke on `qa` → metrics to Prometheus | error rate <1% |
| `security-weekly` | weekly | ZAP active scan + Semgrep + dependency audit (`mvn dependency:check`) | no new Critical/High |

---

## 8. Database Integrity Test Scope

All invariants are enforced in DDL (`V1`–`V11`) and functions/triggers (`V8`):

| Invariant | Mechanism | Verification |
|---|---|---|
| One attendance row per employee/day | `uq_attendance_employee_date` UNIQUE | Attempt duplicate insert → 23505 |
| Attendance status whitelist | `ck_attendance_status` CHECK | Invalid status → 23514 |
| Shift time-range sanity | `ck_shifts_time_range`, `ck_shifts_grace`, `ck_shifts_break` | Overnight vs same-time validation |
| Designation salary range | `ck_designations_salary_range` | Inverted band → 23514 |
| Department employee count accuracy | `trg_emp_dept_count` (AFTER INSERT/UPDATE OF `department_id, is_deleted`/DELETE) | Create/move/soft-delete employee → count matches |
| Leave type denormalized sync | `trg_lr_sync_leave_type`, `trg_lb_sync_leave_type` | Insert with `leave_type_id` → `leave_type` populated |
| No overlapping PENDING/APPROVED leave | `trg_lr_no_overlap` (`check_overlapping_leaves()`) | Overlapping insert → exception `P0001` |
| Leave balance ledger | `update_leave_balance()`; `available = opening + credited + carried_forward − used − pending − encashed`, clamped ≥ 0 | Column math verified after each mutation |
| Code uniqueness | UNIQUE on `employee_code`, `department_code`, `designation_code` | Duplicate → 23505 |
| Refresh-token rotation chain | `refresh_tokens.replaced_by` self-FK; `token_hash` UNIQUE CHAR(64) | Rotation inserts successor, revokes predecessor |
| Read-model views | `vw_active_employees`, `vw_attendance_summary`, `vw_leave_summary` | Row counts match source-table aggregates |
| Audit archival | `partition_audit_logs(p_retention_months)` | Rows older than cutoff move to `audit_logs_archive_YYYY_MM` |

---

## 9. Defect Workflow

1. **Discovery** — Tester or automation records defect with environment, `X-Request-ID`, request/response payload, steps, expected vs actual, severity/priority.
2. **Classification** — Severity (Blocker/Critical/Major/Minor/Trivial) × Priority (P1–P4).
3. **Triage (daily)** — QA lead + dev lead assign owner, confirm reproducibility, link traceability.
4. **Fix & verify** — Dev fixes → unit test added → CI green → QA re-runs the originating case + selected regression.
5. **Closure** — Actual result updated to Pass, defect closed with verification evidence.

Defect states: `NEW → ASSIGNED → FIXED → VERIFIED → CLOSED`; reopens return to `ASSIGNED`.

---

## 10. Defect Severity Definitions

| Severity | Definition | SLA |
|---|---|---|
| Blocker | System unusable; data loss/corruption; security breach | Immediate |
| Critical | Major feature broken, no workaround; financial/HR data wrong | < 1 business day |
| Major | Feature partially broken, reasonable workaround exists | < 1 sprint |
| Minor | Non-blocking cosmetic or edge case | Deferred with note |
| Trivial | Polish, documentation | Backlog |

---

## 11. Traceability Matrix (Requirement → Test)

| Module / Requirement | Test Plan Section | TEST_CASES.md IDs | Security Plan | Perf Plan |
|---|---|---|---|---|
| Auth: login/lockout/rotation | §4.1, §6.2 | AUTH-001…AUTH-022 | SEC-01…SEC-12 | PERF-LOGIN |
| RBAC: roles/permissions/deny-by-default | §4.1, §6.2 | RBAC-001…RBAC-015 | SEC-13…SEC-24 | — |
| Employees: CRUD/status/PII | §3, §8 | EMP-001…EMP-022 | SEC-25…SEC-31 | PERF-EMP |
| Departments/Designations | §3 | ORG-001…ORG-010 | SEC-32 | — |
| Attendance: check-in/out/late/scope | §3, §8 | ATT-001…ATT-015 | SEC-33…SEC-35 | PERF-ATT |
| Leave: apply/approve/balance/overlap | §3, §8 | LV-001…LV-022 | SEC-36…SEC-39 | — |
| Face recognition: enroll/match/liveness | §3 | FACE-001…FACE-015 | SEC-40…SEC-46 | PERF-FACE |
| Dashboard | §3 | DASH-001…DASH-005 | SEC-47 | — |
| Reports | §3 | REP-001…REP-005 | SEC-48 | PERF-REPORT |
| Notifications | §3 | NOT-001…NOT-005 | SEC-49 | — |
| DB integrity | §8 | DBI-001…DBI-010 | SEC-50…SEC-53 | PERF-DB |
| API contract & errors | §4.2, §4.3 | API-001…API-010 | SEC-54…SEC-60 | — |

---

## 12. Test Schedule & Deliverables

| Phase | Duration (indicative) | Deliverable |
|---|---|---|
| Test planning & environment | Day 1 | This plan; env checklist |
| Functional execution (P1/P2) | Days 2–6 | `TEST_CASES.md` populated results |
| Face dataset + accuracy | Days 2–8 (parallel) | `FACE_TEST_DATASET.md` v1.0 datasets |
| Security campaign | Days 4–8 | `SECURITY_TEST_PLAN.md` report |
| Performance campaign | Days 6–9 | `PERFORMANCE_TEST_PLAN.md` report |
| Full regression + exit review | Days 10–12 | Sign-off summary, defect register |
