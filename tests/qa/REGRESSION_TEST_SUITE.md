# SEMS Regression Test Suite

## Overview

The regression test suite ensures that existing functionality remains intact after code changes. This document defines the regression scope, execution strategy, and automation approach.

## Regression Scope

### Priority 1 — Core Business Critical (Run on every PR)

| ID | Module | Test Area | Automated | Estimated Time |
|----|--------|-----------|-----------|---------------|
| REG-100 | Auth | Login with valid credentials | ✅ | 5s |
| REG-101 | Auth | Login with invalid credentials | ✅ | 3s |
| REG-102 | Auth | Token refresh flow | ✅ | 5s |
| REG-103 | Auth | Account lockout after 5 failed attempts | ✅ | 10s |
| REG-104 | Auth | Logout and token invalidation | ✅ | 5s |
| REG-105 | Auth | Password change | ✅ | 5s |
| REG-106 | Auth | Password reset flow | ✅ | 8s |
| REG-110 | RBAC | ADMIN access to all endpoints | ✅ | 10s |
| REG-111 | RBAC | EMPLOYEE role restricted access | ✅ | 8s |
| REG-112 | RBAC | Unauthenticated access returns 401 | ✅ | 3s |
| REG-113 | RBAC | Forbidden access returns 403 | ✅ | 3s |
| REG-120 | Employee | Create employee with valid data | ✅ | 5s |
| REG-121 | Employee | Update employee details | ✅ | 5s |
| REG-122 | Employee | Soft delete employee | ✅ | 5s |
| REG-123 | Employee | Search employees by name | ✅ | 3s |
| REG-124 | Employee | Filter employees by department | ✅ | 3s |
| REG-125 | Employee | Employee code uniqueness validation | ✅ | 3s |
| REG-126 | Employee | Email uniqueness validation | ✅ | 3s |
| REG-130 | Attendance | Mark attendance (check-in) | ✅ | 5s |
| REG-131 | Attendance | Mark attendance (check-out) | ✅ | 5s |
| REG-132 | Attendance | Duplicate check-in prevention | ✅ | 5s |
| REG-133 | Attendance | Get attendance summary | ✅ | 3s |
| REG-140 | Leave | Apply for leave | ✅ | 5s |
| REG-141 | Leave | Approve leave request | ✅ | 5s |
| REG-142 | Leave | Reject leave request | ✅ | 5s |
| REG-143 | Leave | Cancel leave request | ✅ | 5s |
| REG-144 | Leave | Leave overlap prevention | ✅ | 5s |
| REG-145 | Leave | Leave balance deduction on approval | ✅ | 5s |
| REG-150 | Face | Enroll face for employee | ✅ | 10s |
| REG-151 | Face | Match face against gallery | ✅ | 5s |
| REG-152 | Face | Anti-spoof liveness check | ✅ | 8s |

**Priority 1 Total: 28 tests | Estimated: ~2.5 minutes**

### Priority 2 — Feature Verification (Run on release branches)

| ID | Module | Test Area | Automated | Estimated Time |
|----|--------|-----------|-----------|---------------|
| REG-200 | Employee | Status transition ACTIVE → INACTIVE | ✅ | 5s |
| REG-201 | Employee | Status transition ACTIVE → TERMINATED | ✅ | 5s |
| REG-202 | Employee | Reactivate inactive employee | ✅ | 5s |
| REG-203 | Employee | Pagination of employee list | ✅ | 3s |
| REG-204 | Employee | Get managers list | ✅ | 3s |
| REG-210 | Department | Create department | ✅ | 3s |
| REG-211 | Department | Update department | ✅ | 3s |
| REG-212 | Department | Delete department | ✅ | 3s |
| REG-213 | Department | Department code uniqueness | ✅ | 3s |
| REG-214 | Department | Employee count trigger accuracy | ✅ | 8s |
| REG-220 | Designation | Create designation | ✅ | 3s |
| REG-221 | Designation | Salary range validation | ✅ | 3s |
| REG-230 | Holiday | Create holiday | ✅ | 3s |
| REG-231 | Holiday | Holiday date uniqueness | ✅ | 3s |
| REG-232 | Holiday | Get holidays by year | ✅ | 3s |
| REG-240 | Notification | Mark notification as read | ✅ | 3s |
| REG-241 | Notification | Mark all as read | ✅ | 3s |
| REG-242 | Notification | Unread count accuracy | ✅ | 3s |
| REG-250 | Dashboard | Admin dashboard stats | ✅ | 5s |
| REG-251 | Dashboard | Manager dashboard stats | ✅ | 5s |
| REG-252 | Dashboard | My dashboard stats | ✅ | 5s |
| REG-260 | Reports | Leave summary report | ✅ | 3s |
| REG-261 | Reports | Leave by department report | ✅ | 3s |
| REG-270 | Roles | Create role | ✅ | 3s |
| REG-271 | Roles | Update role | ✅ | 3s |
| REG-272 | Roles | Assign permissions to role | ✅ | 5s |

**Priority 2 Total: 26 tests | Estimated: ~2 minutes**

### Priority 3 — Edge Cases & Database Integrity (Run nightly)

| ID | Module | Test Area | Automated | Estimated Time |
|----|--------|-----------|-----------|---------------|
| REG-300 | DB | Employee gender CHECK constraint | ✅ | 2s |
| REG-301 | DB | Employee status CHECK constraint | ✅ | 2s |
| REG-302 | DB | Attendance status CHECK constraint | ✅ | 2s |
| REG-303 | DB | Leave request date ordering CHECK | ✅ | 2s |
| REG-304 | DB | Leave balance non-negative CHECK | ✅ | 2s |
| REG-305 | DB | Attendance unique constraint (employee, date) | ✅ | 3s |
| REG-306 | DB | Leave overlap trigger blocks conflicts | ✅ | 5s |
| REG-307 | DB | Department employee count trigger on INSERT | ✅ | 3s |
| REG-308 | DB | Department employee count trigger on UPDATE | ✅ | 5s |
| REG-309 | DB | Department employee count trigger on soft DELETE | ✅ | 5s |
| REG-310 | DB | Leave type sync trigger | ✅ | 3s |
| REG-311 | DB | Employee code sequence generates unique codes | ✅ | 3s |
| REG-312 | DB | Years of service calculation | ✅ | 2s |
| REG-313 | DB | Leave balance ledger calculation | ✅ | 3s |
| REG-314 | DB | FK cascade on employee document delete | ✅ | 3s |
| REG-315 | DB | Face profile cascade on employee delete | ✅ | 3s |
| REG-320 | Auth | Concurrent login attempts | ✅ | 10s |
| REG-321 | Auth | Token expiry enforcement | ✅ | 5s |
| REG-322 | Auth | Refresh token rotation security | ✅ | 8s |
| REG-330 | Leave | Half-day leave first half | ✅ | 3s |
| REG-331 | Leave | Half-day leave second half | ✅ | 3s |
| REG-332 | Leave | Multi-day leave spanning weekend | ✅ | 3s |
| REG-333 | Leave | Leave on holiday exclusion | ✅ | 3s |
| REG-340 | Face | Empty gallery match attempt | ✅ | 3s |
| REG-341 | Face | Multiple faces in single frame | ✅ | 3s |
| REG-342 | Face | No face in frame | ✅ | 3s |

**Priority 3 Total: 26 tests | Estimated: ~2 minutes**

## Execution Strategy

### Automated Regression Pipeline

```bash
# Priority 1 — Every PR (blocking)
mvn test -pl apps/backend -Dgroups="regression-p1"
npm test --workspace=apps/frontend -- --grep="P1"
pytest apps/ai-service/tests/ -m "regression_p1"

# Priority 2 — Release branches
mvn test -pl apps/backend -Dgroups="regression-p1,regression-p2"
npm test --workspace=apps/frontend -- --grep="P1|P2"
pytest apps/ai-service/tests/ -m "regression_p1 or regression_p2"

# Priority 3 — Nightly
mvn test -pl apps/backend -Dgroups="regression-p1,regression-p2,regression-p3"
npm test --workspace=apps/frontend -- --grep="P1|P2|P3"
pytest apps/ai-service/tests/ -m "regression"
```

### Regression Suite Execution Flow

```
┌─────────────────────────────────────────────────────────┐
│                    PR / Merge to master                  │
└─────────────────────────┬───────────────────────────────┘
                          │
              ┌───────────▼───────────┐
              │   Priority 1 Tests    │
              │   (Core Critical)     │
              │   28 tests, ~2.5 min  │
              └───────────┬───────────┘
                          │ PASS
              ┌───────────▼───────────┐
              │   Merge / Deploy      │
              └───────────────────────┘

┌─────────────────────────────────────────────────────────┐
│                    Release Branch                        │
└─────────────────────────┬───────────────────────────────┘
                          │
              ┌───────────▼───────────┐
              │  Priority 1 + 2       │
              │  54 tests, ~4.5 min   │
              └───────────┬───────────┘
                          │ PASS
              ┌───────────▼───────────┐
              │   Release Candidate   │
              └───────────────────────┘

┌─────────────────────────────────────────────────────────┐
│                    Nightly (02:00 UTC)                   │
└─────────────────────────┬───────────────────────────────┘
                          │
              ┌───────────▼───────────┐
              │  Priority 1 + 2 + 3   │
              │  80 tests, ~7 min     │
              └───────────┬───────────┘
                          │ PASS / FAIL → Slack notification
              ┌───────────▼───────────┐
              │  Regression Report    │
              └───────────────────────┘
```

## Regression Test Tags

### Backend (JUnit 5)
```java
@Tag("regression-p1")   // Core critical
@Tag("regression-p2")   // Feature verification
@Tag("regression-p3")   // Edge cases & DB integrity
```

### Frontend (Vitest)
```typescript
describe('REG-P1: Auth', () => { ... })    // Priority 1
describe('REG-P2: Employees', () => { ... }) // Priority 2
```

### AI Service (Pytest)
```python
@pytest.mark.regression_p1
def test_login_flow(): ...

@pytest.mark.regression_p2
def test_face_enrollment(): ...

@pytest.mark.regression_p3
def test_empty_gallery(): ...
```

## Flaky Test Management

| Action | Threshold |
|--------|-----------|
| Auto-retry on failure | 1 retry for P2/P3 tests |
| Quarantine flaky test | After 3 intermittent failures in 5 runs |
| Block merge | Any P1 test failure |
| Alert team | Any test quarantined |

## Coverage Requirements

| Module | Minimum Line Coverage |
|--------|-----------------------|
| Auth | 90% |
| Employee | 85% |
| Attendance | 85% |
| Leave | 85% |
| Face Recognition | 80% |
| Dashboard | 80% |
| Reports | 75% |
| Notifications | 75% |
| RBAC/Security | 90% |
| **Overall** | **80%** |

## Data Cleanup Between Runs

Each regression run uses a clean database state:
- Backend integration tests: `@Transactional` with rollback
- AI service tests: Temporary JSON file via `tmp_path` fixture
- E2E tests: API-driven setup/teardown in `beforeEach`/`afterEach`
- Performance tests: Dedicated test database, truncated before run

## Reporting

- **JUnit XML**: Published to CI dashboard
- **JaCoCo HTML**: Uploaded as build artifact
- **Playwright HTML**: Generated after E2E runs
- **pytest HTML**: `--html=report.html --self-contained-html`
- **Slack notification**: On regression failure (nightly builds)
