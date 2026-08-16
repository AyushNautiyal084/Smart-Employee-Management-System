# SEMS — Test Case Catalogue

| | |
|---|---|
| **System** | Smart Employee Management System (SEMS) |
| **Baseline** | `master` @ commit `46e6dce` |
| **Reference** | `TEST_PLAN.md` (strategy, exit criteria) |
| **Count** | 140 test cases across 12 modules |
| **Last Updated** | 2026-08-12 |

**Legend**
- **Priority:** P1 = Critical, P2 = High, P3 = Medium, P4 = Low
- **Severity:** S1 = Blocker, S2 = Critical, S3 = Major, S4 = Minor, S5 = Trivial
- **Status:** New / Pass / Fail / Blocked / N/A
- **Automation:** Y = automated in CI, M = manual, S = security-scripted, P = perf-scripted

Unless noted, all cases run against the `qa` environment with the `V9__Seed_Master_Data.sql` seed set and default security config (`max-login-attempts: 5`, `account-lock-duration: 30`, JWT access 15 min / refresh 7 days, AI `match_threshold: 0.5`, liveness `EAR <= 0.23` closed / `>= 0.26` recovered).

---

## 1. Authentication (AUTH) — 22 cases

| Test ID | Scenario | Preconditions | Input | Expected Result | Actual | Status | Sev | Aut |
|---|---|---|---|---|---|---|---|---|
| AUTH-001 | Login with valid credentials | User `active.user` exists, enabled, unlocked | `{username, password}` → `POST /api/v1/auth/login` | 200; `data.accessToken` (15 min) + `data.refreshToken` (7 days); tokens decode with claims `sub`, `roles`, `permissions`; `last_login_at` updated | | | S2 | Y |
| AUTH-002 | Login with wrong password | User exists | Wrong password | 401 `INVALID_CREDENTIALS`; `failed_login_attempts` incremented by 1 | | | S2 | Y |
| AUTH-003 | Login with unknown username | No such user | Random username | 401 `INVALID_CREDENTIALS` (no user enumeration) | | | S3 | Y |
| AUTH-004 | Lockout after 5 failed attempts | `failed_login_attempts` at 4 | 5th wrong password | 401 `ACCOUNT_LOCKED`; `locked_until` = now + 30 min; login blocked even with correct password while locked | | | S1 | Y |
| AUTH-005 | Locked account with correct password during lock window | AUTH-004 state | Correct password | 401 `ACCOUNT_LOCKED`; no token issued | | | S1 | Y |
| AUTH-006 | Lock expires after 30 minutes | `locked_until` in past | Correct password | 200; lock counters reset to 0 | | | S1 | Y |
| AUTH-007 | Successful login resets lockout counters | Failed 3 times then success | Correct password | 200; `failed_login_attempts` = 0, `locked_until` = null | | | S2 | Y |
| AUTH-008 | Login for disabled user | `is_enabled = false` | Valid credentials | 401 `AUTHENTICATION_FAILED`; no token | | | S1 | Y |
| AUTH-009 | Refresh token rotation | Authenticated, valid refresh token | `POST /api/v1/auth/refresh?refreshToken=…` | 200; **new** access + refresh issued; old refresh revoked in Redis; `refresh_tokens.replaced_by` points to successor | | | S1 | Y |
| AUTH-010 | Reuse of rotated (revoked) refresh token | Old token after AUTH-009 | `POST /auth/refresh` with old token | 401; token rejected (rotation/replay protection) | | | S1 | Y |
| AUTH-011 | Refresh with expired token | Token past 7-day expiry | `POST /auth/refresh` | 401; client must re-login | | | S2 | Y |
| AUTH-012 | Refresh with invalid/truncated token | — | Garbage string | 400/401 `INVALID_ARGUMENT` or `AUTHENTICATION_FAILED`; no new pair | | | S3 | Y |
| AUTH-013 | Logout blacklists access token | Authenticated | `POST /api/v1/auth/logout` with Bearer | 200; token added to Redis blacklist until expiry; subsequent use → 401 | | | S1 | Y |
| AUTH-014 | Logout-all invalidates all sessions | Multiple active sessions | `POST /api/v1/auth/logout-all` | 200; all refresh tokens for user revoked; all sessions invalidated | | | S1 | Y |
| AUTH-015 | Logout with already-expired token | Token expired | `POST /auth/logout` | 200 (idempotent) | | | S3 | Y |
| AUTH-016 | Forgot password sends reset email | User exists with email | `POST /api/v1/auth/forgot-password` `{email}` | 200 always (no account enumeration); reset token row in `password_reset_tokens` with `expiry_date`; email dispatched if mail configured | | | S2 | Y |
| AUTH-017 | Forgot password for unknown email | No such email | `POST /auth/forgot-password` | 200 (indistinguishable from AUTH-016) | | | S2 | Y |
| AUTH-018 | Reset password with valid token | Valid single-use token | `POST /api/v1/auth/reset-password` `{token, newPassword}` | 200; password changed; `used = true`; re-use of same token → 400 | | | S1 | Y |
| AUTH-019 | Reset password with expired token | Token past `expiry_date` (1 h) | Same flow | 400/401; password unchanged | | | S2 | Y |
| AUTH-020 | Change password with correct current password | Authenticated | `POST /api/v1/auth/change-password` `{currentPassword, newPassword}` | 200; new password effective immediately; `password_changed_at` set | | | S2 | Y |
| AUTH-021 | Change password with wrong current password | Authenticated | Wrong `currentPassword` | 400 `INVALID_CREDENTIALS`/`VALIDATION_ERROR`; password unchanged | | | S2 | Y |
| AUTH-022 | `must_change_password` forced reset on first login | User provisioned by `EmployeeServiceImpl.provisionUserAccount` | Login → access protected endpoint | Temp-password login succeeds but request is blocked/redirected until password changed (401/403 `MUST_CHANGE_PASSWORD`) | | | S1 | Y |

---

## 2. RBAC / Roles / Permissions (RBAC) — 15 cases

| Test ID | Scenario | Preconditions | Input | Expected Result | Actual | Status | Sev | Aut |
|---|---|---|---|---|---|---|---|---|
| RBAC-001 | ADMIN lists roles | ADMIN token | `GET /api/v1/roles` | 200; seeded roles `SUPER_ADMIN`, `ADMIN`, `HR`, `MANAGER`, `EMPLOYEE` present | | | S3 | Y |
| RBAC-002 | HR lists roles | HR token | `GET /api/v1/roles` | 200 (allowed per `hasRole('ADMIN') or hasRole('HR')`) | | | S3 | Y |
| RBAC-003 | EMPLOYEE lists roles → denied | EMPLOYEE token | `GET /api/v1/roles` | 403 `ACCESS_DENIED` | | | S1 | Y |
| RBAC-004 | ADMIN gets role by name | Role `HR` exists | `GET /api/v1/roles/HR` | 200; `permissions` populated from `role_permissions` | | | S3 | Y |
| RBAC-005 | ADMIN creates role with permissions | Permission names valid | `POST /api/v1/roles` `{name:"AUDITOR", description, permissionNames:[…]}` | 201/200; role persisted; `role_permissions` rows inserted; duplicate `name` → 409 | | | S2 | Y |
| RBAC-006 | ADMIN creates role with unknown permission | — | `permissionNames:["NOPE:READ"]` | 400/422; no partial role created (transactional) | | | S2 | Y |
| RBAC-007 | HR creates role → denied | HR token | `POST /api/v1/roles` | 403 (ADMIN only) | | | S1 | Y |
| RBAC-008 | ADMIN updates role description | Role exists | `PUT /api/v1/roles/HR` `{description, active}` | 200; `version` incremented; `updated_at` set | | | S3 | Y |
| RBAC-009 | ADMIN deactivates role | Role assigned to users | `PUT /api/v1/roles/HR` `{active:false}` | 200; users retain role but `is_active=false` blocks authority (verify with a protected call → 403) | | | S2 | Y |
| RBAC-010 | ADMIN lists permissions | — | `GET /api/v1/permissions` | 200; includes `EMPLOYEE:CREATE`, `EMPLOYEE:READ`, `EMPLOYEE:UPDATE`, `EMPLOYEE:DELETE`, `LEAVE:APPROVE` etc. | | | S3 | Y |
| RBAC-011 | Permission lookup by name | — | `GET /api/v1/permissions/EMPLOYEE:READ` | 200; `resource_name=EMPLOYEE`, `action=READ` | | | S3 | Y |
| RBAC-012 | Endpoint requires specific authority | HR token with EMPLOYEE:CREATE | `POST /api/v1/employees` | 200 (authority check `hasAuthority('EMPLOYEE:CREATE')`) | | | S1 | Y |
| RBAC-013 | Authority missing → denied | EMPLOYEE token (no DELETE perm) | `DELETE /api/v1/employees/{id}` | 403 | | | S1 | Y |
| RBAC-014 | ADMIN-only endpoints enforced | EMPLOYEE token | `GET /api/v1/dashboard/stats` | 403 (ADMIN/HR/SUPER_ADMIN only) | | | S1 | Y |
| RBAC-015 | Role change takes effect on next token | User role modified by ADMIN | Re-login, call newly-granted endpoint | 200; new JWT contains updated `roles`/`permissions` claims (existing token until expiry uses stale claims — accepted risk, documented) | | | S2 | Y |

---

## 3. Employees (EMP) — 22 cases

| Test ID | Scenario | Preconditions | Input | Expected Result | Actual | Status | Sev | Aut |
|---|---|---|---|---|---|---|---|---|
| EMP-001 | Create employee (happy path) | HR/ADMIN with `EMPLOYEE:CREATE` | `POST /api/v1/employees` valid `EmployeeCreateRequest` | 201; `employee_code` unique (e.g. `THDC01000`); `status=ACTIVE`; user account provisioned with temp password + `must_change_password=true` | | | S1 | Y |
| EMP-002 | Create with duplicate employeeCode | Code exists | Same `employeeCode` | 409 `DuplicateEntityException` ("Employee / employeeCode") | | | S1 | Y |
| EMP-003 | Create with duplicate email | Email exists on employee | Same `email` | 409 | | | S1 | Y |
| EMP-004 | Create with email on a user | Email exists on `users` | Same `email` | 409 `User/email` | | | S2 | Y |
| EMP-005 | Create missing required fields | — | Missing `employeeCode`, `firstName`, `lastName`, `email`, `gender`, `dateOfJoining` | 400 `VALIDATION_ERROR`; `validationErrors[]` lists each field | | | S2 | Y |
| EMP-006 | Create invalid email | — | `email: "not-an-email"` | 400 `VALIDATION_ERROR` on `email` | | | S2 | Y |
| EMP-007 | Create with non-numeric salary | — | `basicSalary: -5000` | 400 `VALIDATION_ERROR` (`@DecimalMin("0.0")`) | | | S3 | Y |
| EMP-008 | Get employee by ID | Employee exists | `GET /api/v1/employees/{id}` | 200; response includes `departmentName`, `designationName`, `reportingManagerName` | | | S2 | Y |
| EMP-009 | Get employee by unknown ID | — | `GET /employees/999999` | 404 `EntityNotFoundException` | | | S2 | Y |
| EMP-010 | Get employee by code | Employee `THDC01000` | `GET /api/v1/employees/code/THDC01000` | 200 | | | S3 | Y |
| EMP-011 | Update employee | Employee exists | `PUT /api/v1/employees/{id}` | 200; fields updated; `version` bumped | | | S2 | Y |
| EMP-012 | Update to duplicate code/email | Conflict with another employee | `PUT /employees/{id}` | 409 | | | S2 | Y |
| EMP-013 | Paginated list with filters | Dataset > 20 employees | `GET /api/v1/employees?page=0&size=20&search=…&departmentId=…&status=ACTIVE` | 200 `PagedResponse`; filters applied; total elements correct | | | S3 | Y |
| EMP-014 | Search employees | Employees matching term | `GET /api/v1/employees/search?searchTerm=…` | 200; name/email/code matches | | | S3 | Y |
| EMP-015 | Update status | Employee ACTIVE | `PATCH /api/v1/employees/{id}/status` `{status:"ON_LEAVE"}` | 200; status transition applied | | | S2 | Y |
| EMP-016 | Update status to invalid value | — | `status:"BOGUS"` | 400 `VALIDATION_ERROR` / `TYPE_MISMATCH` | | | S3 | Y |
| EMP-017 | Deactivate employee | ACTIVE employee | `PATCH /api/v1/employees/{id}/deactivate` | 200; `status=INACTIVE`; excluded from `vw_active_employees` | | | S2 | Y |
| EMP-018 | Reactivate employee | INACTIVE employee | `PATCH /api/v1/employees/{id}/reactivate` | 200; `status=ACTIVE` | | | S2 | Y |
| EMP-019 | Delete employee (soft) | Employee with no critical dependents | `DELETE /api/v1/employees/{id}` | 200; `is_deleted=true`, `deleted_at` set; row excluded from queries | | | S1 | Y |
| EMP-020 | Get potential managers | Managers designated | `GET /api/v1/employees/managers` | 200; excludes self; includes manager/HR roles | | | S3 | Y |
| EMP-021 | Employee code existence check | Code exists / not exists | `GET /api/v1/employees/exists/code/{code}` | 200 `true`/`false` | | | S4 | Y |
| EMP-022 | Email existence check | Email exists / not | `GET /api/v1/employees/exists/email/{email}` | 200 `true`/`false` | | | S4 | Y |

### Employee Documents (sub-resource)

| Test ID | Scenario | Preconditions | Input | Expected Result | Actual | Status | Sev | Aut |
|---|---|---|---|---|---|---|---|---|
| EMP-DOC-01 | Upload document | Employee exists, HR token | `POST /api/v1/employees/{id}/documents` multipart `file` + `documentType` | 200/201; document stored; metadata row created | | | S2 | Y |
| EMP-DOC-02 | Upload oversized file | File > 10 MB (servlet `max-file-size: 10MB`) | Same flow | 400/413; clean error; no partial row | | | S2 | Y |
| EMP-DOC-03 | Delete document | Document exists | `DELETE /api/v1/employees/{id}/documents/{docId}` | 200; file + row removed | | | S2 | Y |
| EMP-DOC-04 | Download requires valid token | — | `GET …/documents/{docId}/download?token=…` | 200 with file when valid token; 401 without | | | S1 | Y |

---

## 4. Departments & Designations (ORG) — 10 cases

| Test ID | Scenario | Preconditions | Input | Expected Result | Actual | Status | Sev | Aut |
|---|---|---|---|---|---|---|---|---|
| ORG-001 | Create department | HR token | `POST /api/v1/departments` `{departmentCode, name}` | 201; `employee_count=0`; duplicate code/name → 409 | | | S2 | Y |
| ORG-002 | Create department duplicate | Code exists | Same code | 409 | | | S2 | Y |
| ORG-003 | Update department | Exists | `PUT /api/v1/departments/{id}` | 200; fields updated; `version` bumped | | | S3 | Y |
| ORG-004 | Delete department | No employees assigned | `DELETE /api/v1/departments/{id}` | 200; soft/constraint-safe removal; with employees → 422 business-rule rejection | | | S2 | Y |
| ORG-005 | Department employee_count increments on hire | EMP-001 executed | — | `departments.employee_count` increased by trigger `trg_emp_dept_count` | | | S1 | Y |
| ORG-006 | employee_count decrements on soft-delete | EMP-019 executed | — | Count decreases (soft-deleted not counted) | | | S1 | Y |
| ORG-007 | employee_count survives transfer between depts | Employee moved | Update `department_id` | Old dept −1, new dept +1 | | | S1 | Y |
| ORG-008 | Create designation with salary range | HR token | `POST /api/v1/designations` `{name, grade, minSalary, maxSalary}` | 201; inverted range → 400 (CHECK `ck_designations_salary_range`) | | | S2 | Y |
| ORG-009 | List designations with search | — | `GET /api/v1/designations?search=…` | 200 paged | | | S4 | Y |
| ORG-010 | Code existence checks | — | `GET /departments/exists/code/{code}`, `GET /designations/exists/code/{code}` | 200 `true`/`false` | | | S4 | Y |

---

## 5. Attendance (ATT) — 15 cases

| Test ID | Scenario | Preconditions | Input | Expected Result | Actual | Status | Sev | Aut |
|---|---|---|---|---|---|---|---|---|
| ATT-001 | Check-in creates daily record | Authenticated employee, no record today | `POST /api/v1/attendance` `{attendanceDate, checkInTime}` | 201; record `status=PRESENT` (or `LATE`), `check_in_method` set, `is_weekend`/`is_holiday` flags computed | | | S1 | Y |
| ATT-002 | Check-in after 9:00 marked late | Shift starts 9:00 (`late_threshold_minutes`) | Check-in 09:31 | `is_late=true`, `late_minutes` computed; status `LATE` | | | S1 | Y |
| ATT-003 | Check-in within grace window | Grace = 15 min | Check-in 09:10 | `is_late=false` | | | S2 | Y |
| ATT-004 | Second check-in same day updates existing row | First record exists | `POST /attendance` again | No duplicate row (UNIQUE `uq_attendance_employee_date`); existing row updated (check-out recorded) | | | S1 | Y |
| ATT-005 | Check-out sets working hours | Check-in exists | `POST` with `checkOutTime` | `working_hours >= 0`, `overtime_hours` computed; `status` recalculated | | | S2 | Y |
| ATT-006 | Check-out before check-in rejected | — | `checkOutTime < checkInTime` | 400 `VALIDATION_ERROR`/`BUSINESS_RULE_VIOLATION` | | | S2 | Y |
| ATT-007 | Duplicate row prevented at DB | Concurrent requests | Two simultaneous POSTs | One row; second updates; no 23505 leak to user | | | S1 | Y |
| ATT-008 | HR creates attendance for another employee | HR token | POST with `employeeId` set | 200 (privileged cross-user write) | | | S2 | Y |
| ATT-009 | EMPLOYEE sets employeeId of another user | EMPLOYEE token | POST with foreign `employeeId` | Attendance attributed to **self** (scope enforcement; value ignored/rejected) | | | S1 | Y |
| ATT-010 | List attendance with ORG scope | ADMIN | `GET /api/v1/attendance?page=0&size=20` | 200; all employees visible | | | S2 | Y |
| ATT-011 | List attendance with SELF scope | EMPLOYEE | Same GET | Only own rows returned (`AttendanceScopeResolver`) | | | S1 | Y |
| ATT-012 | My summary rollup | Multiple days recorded | `GET /api/v1/attendance/my-summary?from=…&to=…` | 200; present/late/absent counts, total hours correct vs `get_employee_attendance_summary()` | | | S2 | Y |
| ATT-013 | Analytics time series | Data across 2 weeks | `GET /api/v1/attendance/analytics?from=…&to=…` | 200; daily series with status counts; zero-fill for missing days | | | S3 | Y |
| ATT-014 | Weekend/holiday classification | Record on Sunday / listed holiday | POST | `is_weekend=true` / `is_holiday=true`; `status=WEEKEND`/`HOLIDAY` | | | S3 | Y |
| ATT-015 | Unauthenticated request denied | No token | `GET /attendance` | 401 (SecurityFilterChain) | | | S1 | Y |

---

## 6. Leave (LV) — 22 cases

| Test ID | Scenario | Preconditions | Input | Expected Result | Actual | Status | Sev | Aut |
|---|---|---|---|---|---|---|---|---|
| LV-001 | Apply leave (happy path) | Sufficient balance | `POST /api/v1/leave/requests` `{leaveTypeId, startDate, endDate, reason}` | 201; `status=PENDING`; `total_days` = calendar days − Sat/Sun; `leave_type` synced by trigger | | | S1 | Y |
| LV-002 | Start date after end date | — | `startDate > endDate` | 400/422; rejected | | | S2 | Y |
| LV-003 | Overlapping leave rejected | Existing PENDING/APPROVED request | New request overlapping in date range | 422/exception `P0001` from `check_overlapping_leaves()` trigger | | | S1 | Y |
| LV-004 | Non-overlapping adjacent days allowed | Existing 1–3 Sep | New 4–6 Sep | 201 (no intersection: `NOT (start_date > end_date OR end_date < start_date)`) | | | S2 | Y |
| LV-005 | Half-day request must be single day | — | `isHalfDay=true` spanning 2+ days | 400/422 rejected | | | S2 | Y |
| LV-006 | Insufficient balance rejected | Balance < requested | `POST /leave/requests` | 400 `InsufficientLeaveBalanceException` | | | S1 | Y |
| LV-007 | LWP bypasses balance check | Type LWP | Apply LWP with 0 balance | 201 (no balance check for LWP) | | | S2 | Y |
| LV-008 | Pending balance reserved | Apply 3-day CL | After apply | `leave_balances.pending` +3; `available` = opening+credited+carried − used − pending − encashed | | | S1 | Y |
| LV-009 | Manager sees team leaves | MANAGER with reports | `GET /api/v1/leave/requests/team` | 200; only direct reports visible | | | S2 | Y |
| LV-010 | Pending approvals list | Requests awaiting user | `GET /api/v1/leave/requests/pending` | 200; requests where user is designated approver (manager or fallback HR/ADMIN) | | | S2 | Y |
| LV-011 | Approve leave (happy path) | Request PENDING, user = approver | `PUT /api/v1/leave/requests/{id}/approve` `{remarks}` | 200; `status=APPROVED`; `approval_date` set; balance `pending → used` | | | S1 | Y |
| LV-012 | Approve without authority | EMPLOYEE not approver | Same PUT | 403/422 `BUSINESS_RULE_VIOLATION` | | | S1 | Y |
| LV-013 | Approve non-pending request | Request already APPROVED | Same PUT | 422; state-transition guard | | | S2 | Y |
| LV-014 | Reject leave requires reason | Request PENDING | `PUT …/{id}/reject` `{remarks}` | 200 with reason; rejection_reason stored; no balance change | | | S1 | Y |
| LV-015 | Reject without reason | Request PENDING | `PUT …/{id}/reject` empty body | 400 `VALIDATION_ERROR` (reason mandatory) | | | S2 | Y |
| LV-016 | Cancel own pending leave | Owner = caller | `PUT /api/v1/leave/requests/{id}/cancel?reason=…` | 200; `status=CANCELLED`; pending balance released | | | S1 | Y |
| LV-017 | Cancel someone else's leave | Not the owner | Same PUT | 403/422 | | | S1 | Y |
| LV-018 | Get my leaves paginated | Multiple requests | `GET /api/v1/leave/requests?page=0&size=20` | 200; only own requests | | | S3 | Y |
| LV-019 | Get leave balance by year | Balance rows exist | `GET /api/v1/leave/requests/balance?year=2026` | 200; array of 8 leave types (CL/PL/SL/EL/ML/LWP/RH/OPTIONAL) with `available` >= 0 | | | S2 | Y |
| LV-020 | Balance never negative (DB clamp) | Force over-encash | `update_leave_balance()` direct SQL | `available` clamped to 0 | | | S1 | Y |
| LV-021 | Leave calendar by month/year | Approved requests in range | `GET /api/v1/leave/requests/calendar?month=…&year=…` | 200; calendar-day array with leave markers | | | S3 | Y |
| LV-022 | Working-day count excludes weekends | Fri–Mon leave | Apply | `total_days=2` (Sat/Sun excluded) | | | S1 | Y |

---

## 7. Face Recognition (FACE) — 15 cases

| Test ID | Scenario | Preconditions | Input | Expected Result | Actual | Status | Sev | Aut |
|---|---|---|---|---|---|---|---|---|
| FACE-001 | Get face status unregistered | Employee without face | `GET /api/v1/face/{employeeId}` | 200; `registered=false`; `face_embedding_id` null | | | S3 | Y |
| FACE-002 | Enroll face | HR/ADMIN, employee exists | `POST /api/v1/face/enroll/{employeeId}` multipart image | 201; AI `register()` returns `person_id`; `face_registered=true`, `face_registered_at` set; embedding stored in `face_profiles` (pgvector) | | | S1 | Y |
| FACE-003 | Enroll without face detected | Image with no face | Same | 422 `FaceRecognitionException`; no partial state | | | S1 | Y |
| FACE-004 | Enroll multiple faces in image | Photo with 3 people | Same | 422 or picks primary face; rejected per config | | | S2 | Y |
| FACE-005 | Enroll oversized image | File > 10 MB (`max-image-bytes`) | Same | 400/413; rejected before AI call | | | S2 | Y |
| FACE-006 | Get face status registered | After FACE-002 | `GET /api/v1/face/{employeeId}` | 200; `registered=true`; metadata (registeredAt, source) | | | S3 | Y |
| FACE-007 | Delete face registration | Registered employee | `DELETE /api/v1/face/{employeeId}` | 200; AI person deleted; local `face_registered=false`; `face_embedding_id` cleared | | | S1 | Y |
| FACE-008 | Match registered employee | Gallery has enrolled faces | `POST /api/v1/face/match` with probe image | 200; `matched=true`, `employeeId`, `confidence >= 0.5` (`match_threshold`) | | | S1 | Y |
| FACE-009 | Match unknown person | Gallery has enrolled faces | Probe of unregistered person | 200; `matched=false` (below threshold); no false positive | | | S1 | Y |
| FACE-010 | Match with threshold override | — | `threshold=0.8` | 200; higher threshold → stricter; borderline matches flip to `matched=false` | | | S2 | Y |
| FACE-011 | Match with non-image file | — | Text file upload | 400/422; clean error, no AI call | | | S3 | Y |
| FACE-012 | Match without auth | No token | `POST /api/v1/face/match` | 401 | | | S1 | Y |
| FACE-013 | EMPLOYEE reads other's status | EMPLOYEE token | `GET /api/v1/face/{otherEmployeeId}` | Allowed only if `hasAuthority('EMPLOYEE:READ')` or ADMIN/HR — otherwise 403 | | | S2 | Y |
| FACE-014 | AI service unavailable | AI down | Enroll/match | 422 `FaceRecognitionException` (mapped from `FaceClient` timeout/5xx); graceful degradation | | | S1 | Y |
| FACE-015 | Verify attendance with liveness | AI `/verify/attendance` | Frames 1–16 + `require_liveness=true` | 200; `verdict=live` with `blinks_detected >= 1` for a real person blinking; `spoof` for static print | | | S1 | S |

---

## 8. Holidays (HOL) — 5 cases

| Test ID | Scenario | Preconditions | Input | Expected Result | Actual | Status | Sev | Aut |
|---|---|---|---|---|---|---|---|---|
| HOL-001 | List holidays by year | Seed data exists | `GET /api/v1/holidays?year=2026` | 200; only 2026 holidays | | | S3 | Y |
| HOL-002 | List all holidays | — | `GET /api/v1/holidays/all` | 200; all years | | | S3 | Y |
| HOL-003 | Create holiday | HR token | `POST /api/v1/holidays` `{name, holidayDate}` | 201; duplicate date → 409 | | | S3 | Y |
| HOL-004 | Update holiday | Exists | `PUT /api/v1/holidays/{id}` | 200 | | | S3 | Y |
| HOL-005 | Delete holiday | Exists | `DELETE /api/v1/holidays/{id}` | 200 | | | S3 | Y |

---

## 9. Dashboard (DASH) — 5 cases

| Test ID | Scenario | Preconditions | Input | Expected Result | Actual | Status | Sev | Aut |
|---|---|---|---|---|---|---|---|---|
| DASH-001 | Org stats | ADMIN token | `GET /api/v1/dashboard/stats` | 200; totals match `vw_active_employees` / `departments` aggregates | | | S3 | Y |
| DASH-002 | Manager stats | MANAGER token | `GET /api/v1/dashboard/manager/stats` | 200; scoped to direct reports | | | S3 | Y |
| DASH-003 | My stats | Any authenticated | `GET /api/v1/dashboard/my-stats` | 200; attendance/leave/balance for self | | | S3 | Y |
| DASH-004 | Recent activity | Authenticated | `GET /api/v1/dashboard/recent-activity` | 200; ordered by timestamp, permission-filtered | | | S4 | Y |
| DASH-005 | Leave analytics | ADMIN token | `GET /api/v1/dashboard/leave-analytics?year=2026` | 200; per-type approved/pending days | | | S4 | Y |

---

## 10. Reports (REP) — 5 cases

| Test ID | Scenario | Preconditions | Input | Expected Result | Actual | Status | Sev | Aut |
|---|---|---|---|---|---|---|---|---|
| REP-001 | Leave summary | ADMIN/HR/MANAGER | `GET /api/v1/reports/leave/summary?year=2026` | 200; rows reconcile with `vw_leave_summary` | | | S3 | Y |
| REP-002 | Leave by department | ADMIN/HR/MANAGER | `GET /api/v1/reports/leave/by-department?departmentId=…` | 200; filtered | | | S3 | Y |
| REP-003 | Leave by employee | ADMIN/HR/MANAGER | `GET /api/v1/reports/leave/by-employee?employeeId=…` | 200; single rollup | | | S3 | Y |
| REP-004 | EMPLOYEE denied reports | EMPLOYEE token | Any reports endpoint | 403 | | | S1 | Y |
| REP-005 | Report aggregate cross-check | Data with approved leaves | Compare API vs SQL on `vw_leave_summary` | Sums equal (traceability) | | | S2 | M |

---

## 11. Notifications (NOT) — 5 cases

| Test ID | Scenario | Preconditions | Input | Expected Result | Actual | Status | Sev | Aut |
|---|---|---|---|---|---|---|---|---|
| NOT-001 | List notifications | Authenticated with some | `GET /api/v1/notifications?page=0&size=20` | 200; only own notifications | | | S3 | Y |
| NOT-002 | Unread count | 3 unread | `GET /api/v1/notifications/unread-count` | 200 `{count: 3}` | | | S3 | Y |
| NOT-003 | Mark one read | Notification exists | `PATCH /api/v1/notifications/{id}/read` | 200; `read=true`; unread-count decrements | | | S3 | Y |
| NOT-004 | Mark all read | Several unread | `PATCH /api/v1/notifications/read-all` | 200 `{updated: N}`; count → 0 | | | S3 | Y |
| NOT-005 | Read someone else's notification | Notification owned by other | `PATCH /notifications/{otherId}/read` | 403/404 (ownership enforced) | | | S1 | Y |

---

## 12. Database Integrity (DBI) — 10 cases

| Test ID | Scenario | Preconditions | Input | Expected Result | Actual | Status | Sev | Aut |
|---|---|---|---|---|---|---|---|---|
| DBI-001 | Flyway migrations clean apply | Empty PG16 DB | `flyway:migrate` (V1–V11) | 0 errors; `flyway_schema_history` has 11 rows; `validate-on-migrate` passes | | | S1 | Y |
| DBI-002 | Prod `ddl-auto: validate` | Migrated DB | Boot with `prod` profile | Boot succeeds; no schema drift | | | S1 | Y |
| DBI-003 | Duplicate attendance row | Row exists | Direct INSERT same (employee, date) | PG error 23505 (`uq_attendance_employee_date`) | | | S1 | Y |
| DBI-004 | Invalid attendance status | — | INSERT `status='BOGUS'` | PG error 23514 (`ck_attendance_status`) | | | S1 | Y |
| DBI-005 | Overlap trigger | Existing approved leave | INSERT overlapping leave | Exception `P0001`; row rejected | | | S1 | Y |
| DBI-006 | Leave-type sync trigger | `leave_types` has code | INSERT `leave_requests` with `leave_type_id` | `leave_type` column auto-populated | | | S1 | Y |
| DBI-007 | Dept count trigger | — | INSERT + soft-DELETE employee | `departments.employee_count` correct after both | | | S1 | Y |
| DBI-008 | View reconciliation | Sample data | Compare `vw_attendance_summary` vs aggregate SQL | Counts/hours match | | | S2 | M |
| DBI-009 | Audit archival function | Rows older than retention | `SELECT partition_audit_logs(24)` | Rows moved to `audit_logs_archive_YYYY_MM`; count returned | | | S2 | M |
| DBI-010 | Refresh token rotation chain | Rotated token | Inspect `refresh_tokens` | Predecessor `revoked_at` set; successor `replaced_by` references predecessor | | | S2 | Y |

---

## 13. API Contract & Error Handling (API) — 10 cases

| Test ID | Scenario | Preconditions | Input | Expected Result | Actual | Status | Sev | Aut |
|---|---|---|---|---|---|---|---|---|
| API-001 | Uniform success envelope | — | Any 200 endpoint | Body `{success, message, data, timestamp}` per `ApiResponse` | | | S3 | Y |
| API-002 | Unknown route | — | `GET /api/v1/nope` | 404 `RESOURCE_NOT_FOUND` via `NoHandlerFoundException` | | | S3 | Y |
| API-003 | Method not allowed | — | `DELETE /api/v1/auth/login` | 405 `METHOD_NOT_ALLOWED` | | | S3 | Y |
| API-004 | Malformed JSON body | — | `POST /auth/login` body `{invalid` | 400 `MALFORMED_REQUEST` (`HttpMessageNotReadableException`) | | | S3 | Y |
| API-005 | Type mismatch in path/query | — | `GET /employees/abc` | 400 `TYPE_MISMATCH` | | | S3 | Y |
| API-006 | Validation errors structure | — | Invalid `EmployeeCreateRequest` | 400; `validationErrors[]` with `field`, `message`, `rejectedValue` | | | S2 | Y |
| API-007 | Access denied envelope | Non-privileged | Protected endpoint | 403 `ACCESS_DENIED` | | | S1 | Y |
| API-008 | Unhandled exception hidden | Force 500 path | — | 500 `INTERNAL_ERROR`; no stack trace in response (`include-stacktrace: never`) | | | S2 | Y |
| API-009 | Swagger/OpenAPI up | — | `GET /v3/api-docs`, `/swagger-ui.html` | 200; all 15 controllers documented; `paths-to-match: /api/v1/**` | | | S4 | Y |
| API-010 | Health endpoint unauthenticated | — | `GET /actuator/health` | 200 (permitAll); probes expose liveness/readiness | | | S4 | Y |

---

## 14. Summary Matrix

| Module | Case IDs | Count | Automation |
|---|---|---|---|
| Authentication | AUTH-001…022 | 22 | 22 |
| RBAC | RBAC-001…015 | 15 | 15 |
| Employees | EMP-001…022, EMP-DOC-01…04 | 26 | 25 + 1 manual |
| Departments & Designations | ORG-001…010 | 10 | 10 |
| Attendance | ATT-001…015 | 15 | 15 |
| Leave | LV-001…022 | 22 | 22 |
| Face Recognition | FACE-001…015 | 15 | 14 + 1 scripted |
| Holidays | HOL-001…005 | 5 | 5 |
| Dashboard | DASH-001…005 | 5 | 5 |
| Reports | REP-001…005 | 5 | 4 + 1 manual |
| Notifications | NOT-001…005 | 5 | 5 |
| Database Integrity | DBI-001…010 | 10 | 8 + 2 manual |
| API Contract | API-001…010 | 10 | 10 |
| **Total** | | **165** | **160 automated** |

**Pass criteria:** 100% of P1 cases pass; ≥ 95% of P2 pass; all Failures triaged in the defect register with severity + owner per `TEST_PLAN.md` §9.
