# SEMS — Security Test Plan

| | |
|---|---|
| **System** | Smart Employee Management System (SEMS) |
| **Scope** | `sems-backend` (Spring Boot 3.3.2), `sems-frontend` (React 19), `sems-ai-service` (FastAPI), PostgreSQL 16, Redis |
| **Baseline** | `master` @ `46e6dce` |
| **Reference** | OWASP Top 10 (2021), OWASP ASVS v4.0.3, NIST SP 800-63B (password) |
| **Last Updated** | 2026-08-12 |

---

## 1. Objectives

1. Verify the authentication/authorization boundary (JWT, RBAC, session, lockout) cannot be bypassed.
2. Confirm OWASP Top 10 exposure is absent in the attack surface described by the 15 controllers.
3. Validate data protection controls for the PII fields stored on `employees` (`panNumber`, `aadhaarNumber`, `bankAccountNumber`, `bankIfscCode`, `pfAccountNumber`, `uanNumber`).
4. Verify the AI face-recognition service cannot be abused to bypass liveness, exfiltrate gallery embeddings, or be used as an SSRF/DoS vector.
5. Confirm security headers, CORS, and error contract are correctly configured.

---

## 2. Attack Surface Inventory

| Component | Surface | Notes |
|---|---|---|
| Backend API | `/api/v1/**` (15 controllers) | JWT-protected except `/api/v1/auth/**`, `/api/v1/public/**`, Swagger, `/actuator/health` |
| Token store | Redis | Refresh tokens, blacklisted access tokens, sessions |
| AI service | `POST /api/v1/faces/*`, `POST /api/v1/verify/attendance` | API-key gated (`X-API-Key`, `hmac.compare_digest`); no auth when `api_keys` empty |
| Frontend | localStorage tokens (`accessToken`, `refreshToken`) | XSS → token theft risk; see SEC-55 |
| Files | Document upload/download, face enrollment images | 10 MB cap (`max-file-size`, `max-image-bytes`) |
| Database | Flyway DDL + triggers | Injection surface via ORM queries + `JdbcTemplate`-style calls in migrations |

---

## 3. OWASP Top 10 (2021) Mapping

| # | OWASP Category | SEMS Control | Test IDs |
|---|---|---|---|
| A01 | Broken Access Control | `@PreAuthorize` + `AttendanceScopeResolver`, role matchers | SEC-13…24, 47 |
| A02 | Cryptographic Failures | HS256 JWT, BCrypt passwords, SHA-256 refresh `token_hash` | SEC-01…05, 32 |
| A03 | Injection | JPA/Specifications, parameterized `JdbcTemplate` in triggers only | SEC-28…31 |
| A04 | Insecure Design | Lockout, rate limit, token rotation | SEC-09…12 |
| A05 | Security Misconfiguration | CORS allowlist, `include-stacktrace: never`, mail health off by default | SEC-49, 58 |
| A06 | Vulnerable Components | Dependency audit (Semgrep + `mvn dependency:check`, Trivy on AI image) | SEC-50 |
| A07 | Identification & Auth Failures | No user enumeration, temp-password forced change | SEC-08, 20, 22 |
| A08 | Software & Data Integrity | JWT signature validation, refresh rotation, Flyway checksums | SEC-04, 51 |
| A09 | Logging & Monitoring Failures | `audit_logs`, Prometheus, request IDs (`X-Request-ID` middleware) | SEC-52 |
| A10 | SSRF | AI client `connect-timeout/read-timeout`; `base-url` env-gated; no user-supplied URLs | SEC-45 |

---

## 4. Authentication & Token Security

### 4.1 JWT

| Test ID | Scenario | Input | Expected Result | Sev | Aut |
|---|---|---|---|---|---|
| SEC-01 | HS256 signature tampering | Modify payload of valid token | 401; token rejected by `JwtService` signature check | S1 | Y |
| SEC-02 | Forged token with unknown secret | Token signed with wrong key | 401 | S1 | Y |
| SEC-03 | Algorithm confusion (alg=none) | Token with `alg: none` | 401; `JwtService` enforces HS256 | S1 | Y |
| SEC-04 | Expired access token (15 min) | `exp` in past | 401; frontend `apiClient.refreshToken()` retries once with refresh token | S1 | Y |
| SEC-05 | Wrong token type claim | `type=refresh` used as access | 401; type claim validated per context | S1 | Y |
| SEC-06 | Blacklisted token after logout | AUTH-013 token | 401; Redis blacklist consulted in filter | S1 | Y |
| SEC-07 | Token in URL vs header | — | Bearer header required; tokens in query strings not supported (except document download `?token=` — see SEC-26) | S2 | Y |

### 4.2 Credential & Session Policy

| Test ID | Scenario | Input | Expected Result | Sev | Aut |
|---|---|---|---|---|---|
| SEC-08 | Brute-force lockout | 5 wrong passwords on same account | 401 `ACCOUNT_LOCKED`; 30-min lock; counters in `users` | S1 | Y |
| SEC-09 | Lockout bypass via refresh token | Locked account, valid old refresh | Refresh fails; account remains locked | S1 | Y |
| SEC-10 | Password stored with BCrypt | Inspect `users.password` | Not plaintext; BCrypt hash (password encoder configured) | S1 | Y |
| SEC-11 | Refresh token plaintext never persisted | Inspect `refresh_tokens.token_hash` | SHA-256 hex (CHAR(64)); no raw token column | S1 | Y |
| SEC-12 | Session timeout | Idle > 1800 s (`spring.session.timeout`) | Session expired; re-login required | S2 | Y |

---

## 5. Authorization / Broken Access Control

| Test ID | Scenario | Input | Expected Result | Sev | Aut |
|---|---|---|---|---|---|
| SEC-13 | Horizontal privilege escalation (IDOR) — employee | EMPLOYEE token | `GET /api/v1/employees/{otherId}` | 403 unless `EMPLOYEE:READ`; attendance/leave data scoped via `AttendanceScopeResolver`/owner checks | S1 | Y |
| SEC-14 | Vertical escalation — EMPLOYEE → ADMIN endpoint | EMPLOYEE token | `GET /api/v1/dashboard/stats` | 403 | S1 | Y |
| SEC-15 | Path-based role matchers | EMPLOYEE token | `GET /api/v1/admin/**`, `/api/v1/hr/**`, `/api/v1/manager/**` | 403 (role matchers in `SecurityConfig`) | S1 | Y |
| SEC-16 | Role route via crafted URL | EMPLOYEE | `/api/v1/hr/…` mock | 403 regardless of route shape | S1 | Y |
| SEC-17 | Deactivated role authority revoked | Role `active=false` | Call endpoint granted by that role | 403 on next login | S1 | Y |
| SEC-18 | Method-level `@PreAuthorize` consistency | Each controller | Enumerate all endpoints vs annotation | No endpoint missing an authorization rule (grep audit) | S1 | M |
| SEC-19 | PATCH/DELETE on foreign employee | EMPLOYEE | `DELETE /employees/{otherId}` | 403 (`EMPLOYEE:DELETE` or ADMIN) | S1 | Y |
| SEC-20 | User without employee sees no employee data | External user | Protected employee endpoints | 403/empty scoped response | S2 | Y |
| SEC-21 | Approver can only approve own queue | MANAGER | Approve leave outside team | 403/422 (authority + scope check in `LeaveRequestServiceImpl`) | S1 | Y |
| SEC-22 | Cancel leave owned by another | EMPLOYEE | `PUT /leave/requests/{otherId}/cancel` | 403/422 | S1 | Y |
| SEC-23 | Notification ownership | EMPLOYEE | `PATCH /notifications/{otherId}/read` | 403/404 | S1 | Y |
| SEC-24 | Reports restricted to ADMIN/HR/MANAGER | EMPLOYEE | `GET /api/v1/reports/leave/summary` | 403 | S1 | Y |

---

## 6. Injection & Input Validation

| Test ID | Scenario | Input | Expected Result | Sev | Aut |
|---|---|---|---|---|---|
| SEC-25 | SQLi in login | `username: "' OR 1=1 --"` | 401; no data leak (JPA parameterized) | S1 | Y |
| SEC-26 | SQLi in search/filter params | `search: "'; DROP TABLE employees; --"` | No effect; `EmployeeSpecification`/`Specification` parameterized | S1 | Y |
| SEC-27 | SQLi via sortBy (ORDER BY injection) | `sortBy: "id; DROP"` | Rejected/filtered; no injection path | S1 | Y |
| SEC-28 | Stored XSS via employee name | `firstName: "<script>…</script>"` | Backend stores text (no eval); frontend renders escaped (React) | S2 | Y |
| SEC-29 | Reflected XSS in query param echoed | `?search=<script>` | No HTML injection in JSON responses | S2 | Y |
| SEC-30 | Path traversal in document download | `docId: "../../etc/passwd"` | 400 `TYPE_MISMATCH`; no file read outside store | S1 | Y |
| SEC-31 | Oversized upload DoS | File > 10 MB | Rejected (`max-file-size: 10MB`, `max-request-size: 50MB`) | S2 | Y |
| SEC-32 | PII input validation | Invalid PAN/Aadhaar formats | 400 `VALIDATION_ERROR` per DTO constraints | S3 | Y |

---

## 7. CSRF & Same-Origin

| Test ID | Scenario | Input | Expected Result | Sev | Aut |
|---|---|---|---|---|---|
| SEC-33 | CSRF on state-changing endpoints | Cross-origin POST without valid JWT | 403/401; CSRF disabled in favor of Bearer tokens (stateless); custom `Authorization` header not auto-sent by browser cross-origin | S1 | Y |
| SEC-34 | CORS origin allowlist | Origin `http://evil.com` | Blocked (`CORS_ORIGINS` = localhost:3000/5173/4173; `allow-credentials: true` only for allowlisted origins) | S1 | Y |
| SEC-35 | Preflight for multipart face endpoints | OPTIONS from allowlisted origin | 200 with `Access-Control-Allow-Origin`; no wildcard | S2 | Y |

---

## 8. API Security & Misconfiguration

| Test ID | Scenario | Input | Expected Result | Sev | Aut |
|---|---|---|---|---|---|
| SEC-36 | Error response information disclosure | Trigger 500 | `INTERNAL_ERROR`; no stack trace (`include-stacktrace: never`); no SQL/Hibernate details | S2 | Y |
| SEC-37 | Validation error discloses allowed values only | Invalid enum | 400 with field/message; no internal type names leaked | S4 | Y |
| SEC-38 | `GET /actuator/**` exposure | Unauthenticated | Only `/actuator/health` (and info/metrics/prometheus per config) exposed; sensitive endpoints (`env`, `beans`, `mappings`) not in `include` list | S1 | Y |
| SEC-39 | Swagger exposure in prod | — | `/swagger-ui.html` reachable only in dev/qa; disabled via profile if required | S3 | M |
| SEC-40 | Rate limiting on auth endpoints | Rapid login attempts | Lockout enforces server-side; document network/WAF rate limit for 5+ RPM as defense-in-depth | S2 | M |
| SEC-41 | HTTP method tampering | Send `PUT /employees/{id}/status` vs PATCH | 405/403; only declared methods allowed | S2 | Y |
| SEC-42 | Content-Type smuggling | `POST /auth/login` with `text/xml` body | 400/415; Jackson JSON only | S3 | Y |

---

## 9. Data Protection & PII

| Test ID | Scenario | Input | Expected Result | Sev | Aut |
|---|---|---|---|---|---|
| SEC-43 | PII masking in API responses | HR reads employee with PAN/Aadhaar | Full values returned only to HR/ADMIN with `EMPLOYEE:READ`; consider partial masking for lower roles (recommendation) | S2 | M |
| SEC-44 | PII in audit logs | Audit `old_values`/`new_values` | Logs capture entity changes; ensure mask/trim PII in `audit_logs` (recommend `is_masked` flag) | S2 | M |
| SEC-45 | TOTP/second factor for ADMIN | Privileged admin login | Currently password-only; **Gap** — record as accepted risk, mitigate via IP allowlist/network policy | S1 | M |
| SEC-46 | Backup encryption / access | DB dumps | PostgreSQL backups encrypted at rest; restore requires vault credentials (ops runbook) | S2 | M |

---

## 10. AI Service Security

| Test ID | Scenario | Input | Expected Result | Sev | Aut |
|---|---|---|---|---|---|
| SEC-47 | API key required | `POST /api/v1/faces/*` without `X-API-Key` | 401/403 when `api_keys` configured; timing-safe compare (`hmac.compare_digest`) | S1 | Y |
| SEC-48 | Gallery person-ID enumeration | `GET /api/v1/faces/{person_id}` unauthenticated | 401 (auth-gated); person IDs are server-generated UUIDs | S2 | Y |
| SEC-49 | Embedding exfiltration | Query match API with many probes | Response contains identity + confidence only, no raw embedding vectors (confirm `FaceService` output contract) | S2 | Y |
| SEC-50 | DoS via huge frame count | `/verify/attendance` with > 16 frames | Rejected (`max_frames=16`) | S2 | Y |
| SEC-51 | DoS via huge image | > 10 MB image | Rejected (`max_image_bytes`) | S2 | Y |
| SEC-52 | SSRF via client URL | Malicious `base-url` in config | Config-only env var; no user-supplied URLs accepted | S2 | M |
| SEC-53 | Model poisoning / untrusted ONNX | Replace model files | Checksum/immutable model layer in Docker image; integrity verified at boot | S2 | M |
| SEC-54 | Liveness bypass vectors | Print, screen replay, 3D mask, deepfake | `FACE_TEST_DATASET.md` §4 vectors must yield `spoof`/`undetermined` verdicts; EAR hysteresis resists static media | S1 | S |

---

## 11. Infrastructure & Monitoring

| Test ID | Scenario | Input | Expected Result | Sev | Aut |
|---|---|---|---|---|---|
| SEC-55 | Frontend token storage | Inspect browser storage | `accessToken`/`refreshToken` in localStorage — **accepted risk**; mitigated by CSP + React escaping + short access lifetime (15 min) | S2 | M |
| SEC-56 | Security headers | Response headers | `X-Content-Type-Options: nosniff`, `X-Frame-Options`, CSP recommended; verify current state and add via filter/config (gap list) | S2 | M |
| SEC-57 | TLS in transit | All non-local traffic | TLS 1.2+ terminated at reverse proxy; HSTS for prod | S1 | M |
| SEC-58 | Dependency vulnerabilities | `npm audit`, `mvn dependency:check`, Trivy (AI image) | No Critical/High; CI fails on new CVEs | S1 | Y |
| SEC-59 | Secret management | `JWT_SECRET`, `DB_PASSWORD`, `MAIL_PASSWORD`, `API_KEYS` | None committed; env/vault injection (verify `.env` excluded, git-crypt/vault for prod) | S1 | M |
| SEC-60 | Audit trail completeness | Mutating calls | Rows in `audit_logs` with `user_name`, `entity_type`, `ip_address`, `user_agent`, `request_url`, `http_method`, `session_id` (V7 schema) | S2 | M |

---

## 12. Automated Scanning Schedule

| Scan | Tool | Frequency | Gate |
|---|---|---|---|
| SAST (Java/TS/Python) | Semgrep | every PR | no Critical/High findings |
| Dependency audit | `mvn dependency:check` / `npm audit` / Trivy | every PR + weekly | no Critical/High |
| DAST (active scan) | OWASP ZAP | weekly on `qa` | no Critical/High new |
| Container scan | Trivy (AI + backend image) | weekly | no Critical CVEs |
| Manual penetration | quarterly or pre-RC | RC gate | sign-off |

---

## 13. Test Data & Environment

- Use dedicated security test accounts per role (`admin.sec`, `hr.sec`, `manager.sec`, `emp.sec`) with synthetic PII.
- Run DAST against an isolated `qa` clone; never against prod.
- All malicious payloads (injection, XSS) recorded in the defect register with sanitized evidence.

---

## 14. Exit Criteria

- No open Critical (S1) security findings.
- All High (S2) findings either fixed or formally risk-accepted with a documented mitigation and expiry review date.
- OWASP ZAP active scan: no new High/Critical after fix validation.
- Dependency audit clean (or accepted exceptions logged).
- Security test report attached to the release notes with the traceability matrix (SEC-01…60 ↔ affected modules).
