#!/usr/bin/env python3
"""Build the SEMS Database Architecture HTML design doc.
Reads base64-encoded IBM Plex fonts and assembles the complete artifact.
"""
import os, pathlib

FONTS_DIR = pathlib.Path("C:/Users/shaka/AppData/Local/Temp/sems-b64")
OUTPUT = pathlib.Path("C:/Users/shaka/OneDrive/Desktop/smart-employee-management-system/docs/database-design.html")

def load_b64(name):
    return (FONTS_DIR / f"{name}.b64").read_text().strip()

# ── CSS @font-face rules with embedded data URIs ──────────────────────
FONT_CSS = f"""
@font-face{{font-family:'IBM Plex Sans';font-weight:400;font-style:normal;font-display:swap;src:url(data:font/woff2;base64,{load_b64('PLEX_SANS_400')}) format('woff2')}}
@font-face{{font-family:'IBM Plex Sans';font-weight:500;font-style:normal;font-display:swap;src:url(data:font/woff2;base64,{load_b64('PLEX_SANS_500')}) format('woff2')}}
@font-face{{font-family:'IBM Plex Sans';font-weight:600;font-style:normal;font-display:swap;src:url(data:font/woff2;base64,{load_b64('PLEX_SANS_600')}) format('woff2')}}
@font-face{{font-family:'IBM Plex Sans Condensed';font-weight:500;font-style:normal;font-display:swap;src:url(data:font/woff2;base64,{load_b64('PLEX_CON_500')}) format('woff2')}}
@font-face{{font-family:'IBM Plex Sans Condensed';font-weight:600;font-style:normal;font-display:swap;src:url(data:font/woff2;base64,{load_b64('PLEX_CON_600')}) format('woff2')}}
@font-face{{font-family:'IBM Plex Mono';font-weight:400;font-style:normal;font-display:swap;src:url(data:font/woff2;base64,{load_b64('PLEX_MONO_400')}) format('woff2')}}
@font-face{{font-family:'IBM Plex Mono';font-weight:600;font-style:normal;font-display:swap;src:url(data:font/woff2;base64,{load_b64('PLEX_MONO_600')}) format('woff2')}}
""".strip()

# ── Full HTML ──────────────────────────────────────────────────────────
HTML = f"""<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>SEMS — Database Architecture</title>
<style>
/* ── IBM Plex embedded ──────────────────────────────────────────── */
{FONT_CSS}

/* ── Design tokens ──────────────────────────────────────────────── */
:root{{
  --bg:#0B0D10;--surface:#13161B;--surface-2:#1A1E24;--border:#22272E;
  --text:#E4E6EB;--text-2:#8B9099;--text-3:#5C6170;
  --amber:#F5A623;--amber-dim:#B8831A;--amber-light:#FDE68A;
  --emerald:#34D399;--rose:#F43F5E;--blue:#60A5FA;--violet:#A78BFA;
  --code-bg:#0E1014;--code-border:#1A1E24;
  --mono:'IBM Plex Mono',monospace;--sans:'IBM Plex Sans',sans-serif;
  --condensed:'IBM Plex Sans Condensed',sans-serif;
}}
@media(prefers-color-scheme:light){{:root:not([data-theme="dark"]){{
  --bg:#F7F8FA;--surface:#FFFFFF;--surface-2:#F0F1F4;--border:#D1D5DB;
  --text:#111827;--text-2:#4B5563;--text-3:#9CA3AF;
  --code-bg:#F5F5F5;--code-border:#E5E7EB;
}}}}
:root[data-theme="light"]{{
  --bg:#F7F8FA;--surface:#FFFFFF;--surface-2:#F0F1F4;--border:#D1D5DB;
  --text:#111827;--text-2:#4B5563;--text-3:#9CA3AF;
  --code-bg:#F5F5F5;--code-border:#E5E7EB;
}}

/* ── Base ───────────────────────────────────────────────────────── */
*,*::before,*::after{{box-sizing:border-box;margin:0;padding:0}}
html{{font-size:16px;scroll-behavior:smooth}}
body{{font-family:var(--sans);background:var(--bg);color:var(--text);
  line-height:1.65;max-width:980px;margin:0 auto;padding:3rem 1.5rem 6rem}}
a{{color:var(--amber);text-decoration:none}}
a:hover{{text-decoration:underline}}
h1,h2,h3,h4{{font-family:var(--condensed);font-weight:600;
  line-height:1.2;letter-spacing:-0.01em;text-wrap:balance}}
h1{{font-size:2.25rem;margin-bottom:0.25rem}}
h2{{font-size:1.55rem;margin-top:3rem;margin-bottom:0.75rem;
  padding-bottom:0.5rem;border-bottom:1px solid var(--border);color:var(--amber)}}
h3{{font-size:1.15rem;margin-top:2rem;margin-bottom:0.5rem;color:var(--text)}}
h4{{font-size:0.95rem;font-weight:500;margin-top:1.5rem;
  margin-bottom:0.4rem;color:var(--text-2);text-wrap:balance}}
p,li{{color:var(--text-2);font-size:0.93rem}}
ul,ol{{padding-left:1.5rem;margin:0.5rem 0 1rem}}
li{{margin-bottom:0.3rem}}
.subtitle{{color:var(--text-3);font-size:0.82rem;margin-bottom:2.5rem;font-family:var(--mono)}}

/* ── Table of contents ─────────────────────────────────────────── */
.toc{{background:var(--surface);border:1px solid var(--border);
  border-radius:8px;padding:1.25rem 1.5rem;margin-bottom:2.5rem}}
.toc h3{{font-size:0.82rem;text-transform:uppercase;letter-spacing:0.08em;
  color:var(--amber);margin-bottom:0.75rem;margin-top:0}}
.toc ol{{list-style:none;padding:0;counter-reset:toc}}
.toc li{{counter-increment:toc;margin-bottom:0.2rem}}
.toc li::before{{content:counter(toc,decimal-leading-zero);
  font-family:var(--mono);color:var(--amber-dim);font-size:0.78rem;margin-right:0.5rem}}
.toc a{{font-size:0.86rem}}

/* ── Cards ──────────────────────────────────────────────────────── */
.card{{background:var(--surface);border:1px solid var(--border);
  border-radius:8px;padding:1.25rem 1.5rem;margin:1.25rem 0}}
.card.hl{{border-left:3px solid var(--amber)}}
.card.info{{border-left:3px solid var(--blue)}}
.card.ok{{border-left:3px solid var(--emerald)}}
.card>p,.card>p:first-child{{margin-top:0}}

/* ── Code & SQL ─────────────────────────────────────────────────── */
code{{font-family:var(--mono);font-size:0.83em;background:var(--surface-2);
  padding:0.12em 0.35em;border-radius:3px;color:var(--amber-light)}}
pre{{background:var(--code-bg);border:1px solid var(--code-border);
  border-radius:6px;padding:1rem;overflow-x:auto;font-size:0.78rem;
  line-height:1.5;font-family:var(--mono);color:var(--text);margin:1rem 0}}
pre code{{background:transparent;padding:0}}

/* ── Tables ─────────────────────────────────────────────────────── */
table{{width:100%;border-collapse:collapse;font-size:0.85rem;margin:1rem 0}}
th,td{{text-align:left;padding:0.5rem 0.75rem;border-bottom:1px solid var(--border)}}
th{{font-family:var(--condensed);font-weight:500;color:var(--text-2);
  font-size:0.78rem;text-transform:uppercase;letter-spacing:0.04em;
  background:var(--surface);position:sticky;top:0}}
td{{color:var(--text-2)}}
tr:hover td{{background:var(--surface-2)}}
table.wrap{{display:block;overflow-x:auto}}
.badge{{display:inline-block;font-family:var(--mono);font-size:0.7rem;
  padding:0.1em 0.45em;border-radius:3px;font-weight:500}}
.badge.pk{{background:rgba(245,166,35,0.15);color:var(--amber)}}
.badge.fk{{background:rgba(96,165,250,0.15);color:var(--blue)}}
.badge.chk{{background:rgba(167,139,250,0.15);color:var(--violet)}}
.badge.idx{{background:rgba(52,211,153,0.15);color:var(--emerald)}}

/* ── Mermaid ────────────────────────────────────────────────────── */
.mermaid-wrap{{background:var(--surface);border:1px solid var(--border);
  border-radius:8px;padding:1.25rem;margin:1.25rem 0;overflow-x:auto}}
.mermaid-wrap p{{font-size:0.78rem;color:var(--text-3);margin-top:0.75rem;
  font-style:italic}}

/* ── Responsive ─────────────────────────────────────────────────── */
@media(max-width:640px){{body{{padding:1.5rem 1rem}}h1{{font-size:1.5rem}}h2{{font-size:1.2rem}}}}

/* ── Theme toggle ───────────────────────────────────────────────── */
.theme-toggle{{position:fixed;top:1rem;right:1.5rem;background:var(--surface);
  border:1px solid var(--border);border-radius:6px;padding:0.4rem 0.65rem;
  cursor:pointer;font-size:0.85rem;z-index:10;color:var(--text)}}
.theme-toggle:hover{{border-color:var(--amber)}}
</style>
</head>
<body>
<button class="theme-toggle" onclick="toggleTheme()" aria-label="Toggle theme">&#9684;</button>
<script>
function toggleTheme(){{const r=document.documentElement;const d=r.getAttribute('data-theme');
if(d==='dark'){{r.removeAttribute('data-theme');localStorage.theme='light';}}
else if(d==='light'){{r.removeAttribute('data-theme');localStorage.theme='system';}}
else{{r.setAttribute('data-theme','dark');localStorage.theme='dark';}}
}}
(function(){{const t=localStorage.theme;if(t==='dark'||t==='light')
document.documentElement.setAttribute('data-theme',t);}})();
</script>
"""

# ── Now append the body content sections ───────────────────────────────
BODY = """
<!-- ══════════════════════════════════════════════════════════════════ -->
<h1>SEMS Database Architecture</h1>
<p class="subtitle">PostgreSQL 16 · pgvector · Flyway V1–V9 · 42 Tables · 125 Indexes · 437 Constraints</p>

<div class="toc">
<h3>Contents</h3>
<ol>
  <li><a href="#overview">Architecture Overview</a></li>
  <li><a href="#core">Core Domain</a></li>
  <li><a href="#rbac">RBAC &amp; Authentication</a></li>
  <li><a href="#attendance">Attendance Tracking</a></li>
  <li><a href="#leave">Leave Management</a></li>
  <li><a href="#face">AI Face Recognition</a></li>
  <li><a href="#notifications">Notifications</a></li>
  <li><a href="#audit">Audit Trail</a></li>
  <li><a href="#functions">Database Logic</a></li>
  <li><a href="#seed">Seed Data</a></li>
  <li><a href="#rationale">Design Rationale</a></li>
</ol>
</div>

<!-- ══════════════════════════════════════════════════════════════════ -->
<!-- 1. OVERVIEW                                                       -->
<!-- ══════════════════════════════════════════════════════════════════ -->
<section id="overview">
<h2>1. Architecture Overview</h2>

<div class="card hl">
<p><strong>Stack:</strong> Java 21, Spring Boot 3.3, Spring Data JPA,
Hibernate 6, PostgreSQL 16, pgvector, Flyway, Docker.</p>
</div>

<h3>Core Design Decisions</h3>
<ul>
  <li><strong>VARCHAR + CHECK</strong> over PG enums — Hibernate
  <code>EnumType.STRING</code> creates VARCHAR; PG enums cause
  <code>ddl-auto: validate</code> mismatches.</li>
  <li><strong>Deferred FKs</strong> for circular deps (dept↔emp,
  attendance↔regularization) via <code>ALTER TABLE</code> after both
  tables exist.</li>
  <li><strong>Two-tier attendance:</strong> daily aggregate
  (<code>attendance</code>) + immutable punch log
  (<code>attendance_events</code>), supporting multiple check-ins.</li>
  <li><strong>pgvector HNSW</strong> for cosine-nearest-neighbor face
  search — replacing the current JSON-file storage.</li>
  <li><strong>SHA-256 hashed refresh tokens</strong> — plaintext JWTs
  never persisted.</li>
  <li><strong>Optimistic locking</strong> (<code>@Version</code>) on
  all entity-backed tables.</li>
  <li><strong>Soft-delete</strong> on employees and users.</li>
  <li><strong>BRIN index</strong> on <code>audit_logs.timestamp</code>
  — 64× smaller than B-tree for append-heavy tables.</li>
</ul>

<h3>Migration Sequence</h3>
<div class="card">
<table class="wrap">
<tr><th>File</th><th>Domain</th><th>Tables</th></tr>
<tr><td><code>V1</code></td><td>Core</td><td>departments, designations, employees, employee_documents</td></tr>
<tr><td><code>V2</code></td><td>RBAC</td><td>permissions, roles, role_permissions, users, user_roles, password_reset_tokens, refresh_tokens</td></tr>
<tr><td><code>V3</code></td><td>Attendance</td><td>shifts, attendance_devices, attendance, attendance_events, attendance_regularizations</td></tr>
<tr><td><code>V4</code></td><td>Leave</td><td>leave_types, holidays, leave_balances, leave_requests, leave_request_approvals</td></tr>
<tr><td><code>V5</code></td><td>Face</td><td>face_profiles, face_embeddings, face_verification_attempts</td></tr>
<tr><td><code>V6</code></td><td>Notifications</td><td>notification_templates, notifications, notification_preferences, notification_device_tokens</td></tr>
<tr><td><code>V7</code></td><td>Audit</td><td>audit_logs, audit_logs_archive (+ 12 monthly partitions)</td></tr>
<tr><td><code>V8</code></td><td>Logic</td><td>8 functions, 3 views, 5 triggers</td></tr>
<tr><td><code>V9</code></td><td>Seed</td><td>75 permissions, 5 roles, 8 depts, 15 designations, 8 leave types, 6 templates, admin user</td></tr>
</table>
</div>
</section>

<!-- ══════════════════════════════════════════════════════════════════ -->
<!-- 2. CORE DOMAIN                                                    -->
<!-- ══════════════════════════════════════════════════════════════════ -->
<section id="core">
<h2>2. Core Domain</h2>

<div class="mermaid-wrap">
<pre class="mermaid">
erDiagram
    departments {
        bigint id PK
        varchar department_code UK
        varchar name UK
        varchar description
        bigint parent_department_id FK "self-ref"
        bigint department_head_id FK "→ employees"
        varchar location
        varchar cost_center
        boolean is_active
        int employee_count "denormalized"
    }
    designations {
        bigint id PK
        varchar designation_code UK
        varchar name UK
        varchar description
        bigint department_id FK
        varchar grade
        int level
        decimal min_salary
        decimal max_salary
        boolean is_active
        boolean is_managerial
    }
    employees {
        bigint id PK
        varchar employee_code UK "THDC01000"
        varchar first_name
        varchar last_name
        varchar middle_name
        varchar email UK
        varchar phone
        date date_of_birth
        varchar gender "CHECK"
        bigint department_id FK
        bigint designation_id FK
        bigint reporting_manager_id FK "self-ref"
        date date_of_joining
        date date_of_leaving
        varchar status "CHECK"
        varchar employment_type "CHECK"
        decimal basic_salary
        varchar face_embedding_id "→ face_profiles"
        boolean face_registered
        boolean is_deleted "soft-delete"
        timestamp deleted_at
        varchar deleted_by
        bigint version "optimistic lock"
    }
    employee_documents {
        bigint id PK
        bigint employee_id FK
        varchar document_type
        varchar document_name
        varchar stored_filename
        varchar file_path
        bigint file_size
        varchar mime_type
    }
    departments ||--o{ departments : "parent"
    departments ||--o{ employees : "head"
    departments ||--o{ designations : "owns"
    designations ||--o{ employees : "holds"
    employees ||--o{ employees : "reports to"
    employees ||--o{ employee_documents : "owns"
</pre>
<p>Core org structure: self-referencing departments, employees with soft-delete, and denormalized employee_count maintained by trigger.</p>
</div>

<h3>Key Columns</h3>
<div class="card">
<table class="wrap">
<tr><th>Table</th><th>Column</th><th>Notes</th></tr>
<tr><td><code>departments</code></td><td><code>parent_department_id</code></td><td>Self-ref FK — enables org trees (division → dept → team)</td></tr>
<tr><td><code>departments</code></td><td><code>department_head_id</code></td><td>Deferred FK to employees (circular dependency)</td></tr>
<tr><td><code>departments</code></td><td><code>employee_count</code></td><td>Denormalized — maintained by <code>trg_emp_dept_count</code> trigger</td></tr>
<tr><td><code>designations</code></td><td><code>min_salary</code> / <code>max_salary</code></td><td>CHECK: <code>max_salary &gt;= min_salary</code></td></tr>
<tr><td><code>employees</code></td><td><code>status</code></td><td>CHECK: ACTIVE, INACTIVE, ON_LEAVE, SUSPENDED, TERMINATED, RESIGNED</td></tr>
<tr><td><code>employees</code></td><td><code>gender</code></td><td>CHECK: MALE, FEMALE, OTHER</td></tr>
<tr><td><code>employees</code></td><td><code>employment_type</code></td><td>CHECK: PERMANENT, CONTRACT, TEMPORARY, INTERN, CONSULTANT</td></tr>
<tr><td><code>employees</code></td><td><code>face_embedding_id</code></td><td>Cross-ref to face_profiles.person_id (V5)</td></tr>
<tr><td><code>employees</code></td><td><code>is_deleted</code></td><td>Soft-delete flag — preserves FK integrity</td></tr>
<tr><td><code>employees</code></td><td><code>version</code></td><td>Optimistic locking via JPA @Version</td></tr>
</table>
</div>

<div class="card info">
<p><strong>Deferred FK pattern.</strong> <code>departments</code> →
<code>employees</code> is circular. V1 creates both tables without the
FK, then adds it via <code>ALTER TABLE</code> after both exist.</p>
</div>
</section>

<!-- ══════════════════════════════════════════════════════════════════ -->
<!-- 3. RBAC & AUTH                                                    -->
<!-- ══════════════════════════════════════════════════════════════════ -->
<section id="rbac">
<h2>3. RBAC &amp; Authentication</h2>

<div class="mermaid-wrap">
<pre class="mermaid">
erDiagram
    permissions {
        bigint id PK
        varchar name UK "RESOURCE:ACTION"
        varchar description
        varchar resource_name
        varchar action
    }
    roles {
        bigint id PK
        varchar name UK
        varchar description
        boolean is_active
    }
    role_permissions {
        bigint role_id FK
        bigint permission_id FK
    }
    users {
        bigint id PK
        varchar username UK
        varchar password "bcrypt"
        varchar email UK
        bigint employee_id FK
        boolean is_enabled
        int failed_login_attempts
        timestamp locked_until
        boolean must_change_password
        boolean is_deleted
    }
    user_roles {
        bigint user_id FK
        bigint role_id FK
    }
    password_reset_tokens {
        bigint id PK
        varchar token UK
        bigint user_id FK
        timestamp expiry_date
        boolean used
    }
    refresh_tokens {
        bigint id PK
        bigint user_id FK
        char token_hash UK "SHA-256"
        varchar jti UK "JWT correlation"
        timestamp expires_at
        timestamp revoked_at
        bigint replaced_by FK "self-ref"
    }
    permissions ||--o{ role_permissions : ""
    roles ||--o{ role_permissions : ""
    users ||--o{ user_roles : ""
    roles ||--o{ user_roles : ""
    users ||--o{ password_reset_tokens : ""
    users ||--o{ refresh_tokens : ""
    refresh_tokens ||--o{ refresh_tokens : "rotation chain"
</pre>
<p>M:N permission model. Users ↔ roles ↔ permissions. Refresh tokens use SHA-256 hashes with self-referencing rotation chain.</p>
</div>

<h3>Design Notes</h3>
<div class="card">
<ul>
  <li><strong>Users ≠ employees.</strong> An employee may not yet have a
  user account (onboarding); a user may have no employee (external auditor).</li>
  <li><strong>Refresh tokens:</strong> <code>token_hash</code> is a
  SHA-256 hex digest — never store plaintext JWTs. <code>jti</code>
  correlates DB rows with JWT claims for audit.</li>
  <li><strong>Partial index:</strong> <code>idx_prt_expiry</code> on
  <code>password_reset_tokens</code> only covers unused tokens.</li>
  <li><strong>Token rotation:</strong> <code>replaced_by</code> self-ref
  chains old→new tokens for revocation audit.</li>
  <li><strong>Permission format:</strong> <code>RESOURCE:ACTION</code>
  (e.g. <code>EMPLOYEE:READ</code>). <code>resource_name</code> and
  <code>action</code> columns avoid string-splitting at query time.</li>
</ul>
</div>
</section>

<!-- ══════════════════════════════════════════════════════════════════ -->
<!-- 4. ATTENDANCE                                                    -->
<!-- ══════════════════════════════════════════════════════════════════ -->
<section id="attendance">
<h2>4. Attendance Tracking</h2>

<div class="mermaid-wrap">
<pre class="mermaid">
erDiagram
    shifts {
        bigint id PK
        varchar shift_code UK
        varchar name
        time start_time
        time end_time
        boolean is_overnight
        int grace_period_minutes
        int late_threshold_minutes
        int early_departure_threshold_minutes
        int break_duration_minutes
        boolean is_active
    }
    attendance_devices {
        bigint id PK
        varchar device_code UK
        varchar name
        varchar device_type "CHECK"
        varchar location
        boolean is_active
        timestamp last_heartbeat_at
    }
    attendance {
        bigint id PK
        bigint employee_id FK
        date attendance_date "UNIQUE(emp,date)"
        bigint shift_id FK
        time check_in_time
        time check_out_time
        varchar check_in_method "CHECK"
        varchar check_out_method "CHECK"
        varchar status "CHECK"
        double working_hours
        double overtime_hours
        boolean is_late
        int late_minutes
        boolean is_early_departure
        int early_departure_minutes
        boolean is_holiday
        boolean is_weekend
        boolean is_regularized
        bigint regularization_id FK "deferred"
        varchar device_id
        double face_confidence_score
    }
    attendance_events {
        bigint id PK
        bigint attendance_id FK
        bigint employee_id FK
        timestamp event_time
        varchar event_type "CHECK"
        varchar method "CHECK"
        bigint device_id FK
        boolean face_verified
        double face_confidence
        varchar source "CHECK"
    }
    attendance_regularizations {
        bigint id PK
        bigint attendance_id FK
        bigint employee_id FK
        varchar requested_status "CHECK"
        varchar reason
        varchar status "CHECK"
        bigint approver_id FK
    }
    shifts ||--o{ attendance : "assigned"
    attendance ||--o{ attendance_events : "punch log"
    attendance ||--o{ attendance_regularizations : "corrections"
    attendance_events }o--|| attendance_devices : "recorded on"
</pre>
<p>Two-tier design: <strong>attendance</strong> is the daily aggregate
(one row per employee per day), <strong>attendance_events</strong> are
immutable punches supporting multi-check-in, breaks, and re-entries.</p>
</div>

<h3>Shift Definitions</h3>
<div class="card">
<table class="wrap">
<tr><th>Column</th><th>Purpose</th></tr>
<tr><td><code>start_time</code> / <code>end_time</code></td><td>Expected working window. <code>is_overnight</code> handles 22:00–06:00 crosses.</td></tr>
<tr><td><code>grace_period_minutes</code></td><td>Late tolerance window (default 15 min).</td></tr>
<tr><td><code>late_threshold_minutes</code></td><td>Threshold for status = LATE vs PRESENT.</td></tr>
<tr><td><code>break_duration_minutes</code></td><td>Deducted from working-hours calculation.</td></tr>
</table>
</div>

<h3>Attendance Status Values</h3>
<div class="card ok">
<p>PRESENT, ABSENT, HALF_DAY, LATE, EARLY_DEPARTURE, ON_LEAVE,
HOLIDAY, WEEKEND, WORK_FROM_HOME — all enforced via CHECK constraints.
GPS coordinates validated with <code>BETWEEN -90/90</code> (lat) and
<code>-180/180</code> (lon).</p>
</div>

<h3>Regularization Workflow</h3>
<div class="card info">
<p>Requests to correct missing check-ins or wrong status go through
an approval chain. The <code>attendance.regularization_id</code> FK is
deferred (circular dependency). Status: PENDING → APPROVED/REJECTED/CANCELLED.</p>
</div>
</section>

<!-- ══════════════════════════════════════════════════════════════════ -->
<!-- 5. LEAVE MANAGEMENT                                              -->
<!-- ══════════════════════════════════════════════════════════════════ -->
<section id="leave">
<h2>5. Leave Management</h2>

<div class="mermaid-wrap">
<pre class="mermaid">
erDiagram
    leave_types {
        bigint id PK
        varchar code UK "CL,PL,SL,..."
        varchar name
        boolean is_paid
        int default_balance
        int max_consecutive_days
        int carry_forward_limit
        decimal accrual_rate
        boolean requires_approval
        int min_notice_days
        boolean is_active
        varchar color "UI hint"
        int sort_order
    }
    holidays {
        bigint id PK
        varchar name
        date holiday_date UK
        varchar holiday_type "CHECK"
        boolean is_recurring
        int year
        boolean active
    }
    leave_balances {
        bigint id PK
        bigint employee_id FK
        bigint leave_type_id FK
        varchar leave_type "denormalized"
        int year
        int opening_balance
        int credited
        int used
        int pending
        int available "derived"
        int carried_forward
        int encashed
        int lapsed
    }
    leave_requests {
        bigint id PK
        bigint employee_id FK
        bigint leave_type_id FK
        varchar leave_type "denormalized"
        date start_date
        date end_date
        int total_days
        varchar reason
        varchar status "CHECK"
        bigint approver_id FK
        varchar rejection_reason
        boolean is_half_day
        varchar half_day_type "CHECK"
    }
    leave_request_approvals {
        bigint id PK
        bigint leave_request_id FK
        bigint approver_id FK
        int level
        varchar action "CHECK"
        varchar remarks
        timestamp action_at
    }
    leave_types ||--o{ leave_balances : "has balance"
    leave_types ||--o{ leave_requests : "requested as"
    employees ||--o{ leave_balances : "owns"
    employees ||--o{ leave_requests : "applies"
    leave_requests ||--o{ leave_request_approvals : "approval chain"
</pre>
<p><code>leave_types</code> is a configurable lookup table — not a PG
enum. Leave codes are synced via triggers (V8) into denormalized
<code>leave_type</code> columns for read-model compatibility.</p>
</div>

<h3>Leave Types Seeded</h3>
<div class="card">
<table class="wrap">
<tr><th>Code</th><th>Name</th><th>Paid</th><th>Default</th><th>Carry Forward</th><th>Accrual Rate</th></tr>
<tr><td><code>CL</code></td><td>Casual Leave</td><td>Yes</td><td>8 days</td><td>0</td><td>—</td></tr>
<tr><td><code>PL</code></td><td>Privilege Leave</td><td>Yes</td><td>30 days</td><td>45</td><td>1.00/month</td></tr>
<tr><td><code>SL</code></td><td>Sick Leave</td><td>Yes</td><td>12 days</td><td>0</td><td>—</td></tr>
<tr><td><code>EL</code></td><td>Earned Leave</td><td>Yes</td><td>15 days</td><td>30</td><td>0.83/month</td></tr>
<tr><td><code>ML</code></td><td>Maternity Leave</td><td>Yes</td><td>180 days</td><td>0</td><td>—</td></tr>
<tr><td><code>LWP</code></td><td>Leave Without Pay</td><td>No</td><td>0</td><td>0</td><td>—</td></tr>
<tr><td><code>RH</code></td><td>Restricted Holiday</td><td>Yes</td><td>2 days</td><td>0</td><td>—</td></tr>
<tr><td><code>OPTIONAL</code></td><td>Optional Holiday</td><td>Yes</td><td>2 days</td><td>0</td><td>—</td></tr>
</table>
</div>

<h3>Balance Ledger</h3>
<div class="card info">
<p><strong>available</strong> = opening + credited + carried_forward
− used − pending − encashed. Maintained atomically by
<code>update_leave_balance()</code>. CHECK constraints enforce non-negative
on all components.</p>
</div>

<h3>Multi-Level Approval</h3>
<div class="card">
<p><code>leave_request_approvals</code> tracks an append-only chain of
approval steps (level 1, 2, 3…). The current/final approver is
denormalized in <code>leave_requests.approver_id</code> for read-model
convenience.</p>
</div>
</section>

<!-- ══════════════════════════════════════════════════════════════════ -->
<!-- 6. FACE RECOGNITION                                              -->
<!-- ══════════════════════════════════════════════════════════════════ -->
<section id="face">
<h2>6. AI Face Recognition</h2>

<div class="mermaid-wrap">
<pre class="mermaid">
erDiagram
    face_profiles {
        bigint id PK
        bigint employee_id UK FK
        varchar person_id UK
        varchar status "CHECK"
        vector512 embedding "pgvector"
        int embedding_dim
        varchar registration_source "CHECK"
        varchar model_version
        double quality_score
        double det_score
        timestamp enrolled_at
        timestamp last_verified_at
    }
    face_embeddings {
        bigint id PK
        bigint face_profile_id FK
        bigint employee_id FK
        vector512 embedding "pgvector"
        varchar model_version
        varchar image_url
        varchar reason "CHECK"
        timestamp captured_at
    }
    face_verification_attempts {
        bigint id PK
        bigint employee_id FK
        bigint attendance_id FK
        varchar matched_person_id
        double match_score
        double threshold
        boolean accepted
        boolean liveness_passed
        double liveness_score
        varchar liveness_verdict "CHECK"
        varchar method "CHECK"
        varchar device_id
        varchar ip_address
        timestamp attempted_at
    }
    employees ||--|| face_profiles : "one profile"
    face_profiles ||--o{ face_embeddings : "enrollment history"
    employees ||--o{ face_verification_attempts : "attempts"
</pre>
<p>pgvector <code>vector(512)</code> column with HNSW cosine index for
approximate nearest-neighbor search. L2-normalized embeddings from
InsightFace ArcFace (512-dim float32).</p>
</div>

<h3>HNSW Index Parameters</h3>
<div class="card hl">
<pre><code>CREATE INDEX idx_fp_embedding_hnsw ON face_profiles
    USING hnsw (embedding vector_cosine_ops)
    WITH (m = 16, ef_construction = 64);</code></pre>
<p><code>m=16</code> connects per node; <code>ef_construction=64</code>
build-time accuracy. Tunable — increase <code>m</code> for galleries
above ~10k faces. <code>vector_cosine_ops</code> selects the cosine
distance family for the HNSW graph.</p>
</div>

<h3>Enrollment History</h3>
<div class="card">
<p><code>face_embeddings</code> is append-only — every enrollment or
re-enrollment is recorded with its model version and reason. This supports
model migration (e.g. upgrading InsightFace versions) and forensic review
of false positives/negatives.</p>
</div>

<h3>Liveness Detection</h3>
<div class="card info">
<p><code>face_verification_attempts</code> records every match attempt
with liveness verdict (REAL, SPOOFED, REPLAY_ATTACK, SCREEN_ATTACK).
Acceptance requires <code>match_score ≥ threshold AND liveness_passed</code>.</p>
</div>
</section>

<!-- ══════════════════════════════════════════════════════════════════ -->
<!-- 7. NOTIFICATIONS                                                 -->
<!-- ══════════════════════════════════════════════════════════════════ -->
<section id="notifications">
<h2>7. Notifications</h2>

<div class="mermaid-wrap">
<pre class="mermaid">
erDiagram
    notification_templates {
        bigint id PK
        varchar code UK
        varchar name
        varchar channel "CHECK"
        varchar subject
        text body
        boolean is_active
    }
    notifications {
        bigint id PK
        bigint user_id FK
        bigint employee_id FK
        varchar title
        text message
        varchar type "CHECK"
        varchar status "CHECK"
        varchar reference_type "polymorphic"
        bigint reference_id
        varchar action_url
        varchar delivery_channel "CHECK"
        boolean email_sent
        boolean sms_sent
        boolean push_sent
        varchar priority "CHECK"
        timestamp expires_at
    }
    notification_preferences {
        bigint id PK
        bigint user_id FK
        varchar type
        varchar channel
        boolean enabled
    }
    notification_device_tokens {
        bigint id PK
        bigint user_id FK
        varchar device_id
        varchar platform "CHECK"
        text push_token
        boolean is_active
    }
    users ||--o{ notifications : "receives"
    users ||--o{ notification_preferences : "opt-in/out"
    users ||--o{ notification_device_tokens : "devices"
</pre>
<p>Multi-channel delivery log. Composite index on
<code>(user_id, status, created_at DESC)</code> covers the hottest
"fetch my unread" API query.</p>
</div>

<h3>Notification Types</h3>
<div class="card">
<p>LEAVE_REQUEST, LEAVE_APPROVED, LEAVE_REJECTED,
ATTENDANCE_REGULARIZATION, ATTENDANCE_MARKED, PAYSLIP_GENERATED,
POLICY_UPDATE, SYSTEM, ANNOUNCEMENT, REMINDER, ALERT.</p>
</div>

<h3>Templates</h3>
<div class="card">
<p>6 seed templates with <code>{placeholder}</code> syntax. Content
owners can edit wording via DB without a code release. Separate from
delivery logic.</p>
</div>

<h3>Device Tokens</h3>
<div class="card info">
<p>Partial unique index: <code>CREATE UNIQUE INDEX ... WHERE is_active =
true</code> — only one active push token per device. Supports token
rotation and de-registration without deleting history.</p>
</div>
</section>

<!-- ══════════════════════════════════════════════════════════════════ -->
<!-- 8. AUDIT TRAIL                                                   -->
<!-- ══════════════════════════════════════════════════════════════════ -->
<section id="audit">
<h2>8. Audit Trail</h2>

<div class="mermaid-wrap">
<pre class="mermaid">
erDiagram
    audit_logs {
        bigint id PK
        bigint user_id
        varchar user_name
        bigint employee_id
        varchar employee_code
        varchar action "CHECK"
        varchar entity_type
        bigint entity_id
        text old_values
        text new_values
        varchar ip_address
        varchar user_agent
        varchar request_url
        varchar http_method
        varchar session_id
        varchar module
        varchar sub_module
        varchar description
        varchar status
        text error_message
        bigint duration_ms
        timestamp timestamp "BRIN index"
    }
    audit_logs_archive {
        bigint id PK
        timestamp archived_at PK
        varchar action
        varchar entity_type
        bigint entity_id
        text old_values
        text new_values
        timestamp timestamp
    }
</pre>
<p>Append-only audit trail. BRIN index on <code>timestamp</code> for
time-slice scans. Monthly range-partitioned archive for compliance
retention.</p>
</div>

<h3>BRIN Index</h3>
<div class="card hl">
<pre><code>CREATE INDEX idx_audit_timestamp ON audit_logs
    USING brin (timestamp);</code></pre>
<p>BRIN (Block Range INdex) stores one summary per 128-page block.
For append-only tables where data is naturally ordered by time, this
gives ~MB-scale index overhead vs. ~GB-scale for a B-tree on millions
of rows.</p>
</div>

<h3>Archive Partitioning</h3>
<div class="card">
<p><code>audit_logs_archive</code> is partitioned by RANGE on
<code>archived_at</code>. Initial 12 monthly partitions (2026-08 through
2027-07). <code>partition_audit_logs(retention_months)</code> moves rows
older than the retention window and ensures the next month's partition
exists. PK is <code>(id, archived_at)</code> because PG requires the
partition key in all unique constraints.</p>
</div>

<h3>Audit Action Values</h3>
<div class="card ok">
<p>CREATE, READ, UPDATE, DELETE, LOGIN, LOGOUT, LOGIN_FAILED,
PASSWORD_CHANGE, PASSWORD_RESET, ACCESS_DENIED, EXPORT, IMPORT,
APPROVE, REJECT, CANCEL — matching the <code>AuditLog.AuditAction</code>
Java enum.</p>
</div>
</section>

<!-- ══════════════════════════════════════════════════════════════════ -->
<!-- 9. FUNCTIONS / VIEWS / TRIGGERS                                  -->
<!-- ══════════════════════════════════════════════════════════════════ -->
<section id="functions">
<h2>9. Database Logic</h2>

<h3>Functions</h3>
<div class="card wrap">
<table class="wrap">
<tr><th>Function</th><th>Returns</th><th>Purpose</th></tr>
<tr><td><code>generate_employee_code()</code></td><td>VARCHAR(20)</td><td>THDC + zero-padded sequence (THDC01000…). Loop checks uniqueness.</td></tr>
<tr><td><code>calculate_years_of_service(emp_id)</code></td><td>NUMERIC(5,2)</td><td>Decimal years between date_of_joining and now (or date_of_leaving).</td></tr>
<tr><td><code>calculate_leave_balance(balance_id)</code></td><td>INTEGER</td><td>Recomputes available = opening+credited+cf−used−pending−encashed.</td></tr>
<tr><td><code>update_leave_balance(balance_id, …)</code></td><td>leave_balances</td><td>Atomic adjustment: COALESCE(each param, current). Clamps available ≥ 0.</td></tr>
<tr><td><code>get_employee_attendance_summary(emp_id, from, to)</code></td><td>TABLE</td><td>Aggregated attendance stats for a date range.</td></tr>
<tr><td><code>partition_audit_logs(months)</code></td><td>INTEGER</td><td>Archives expired audit rows. Creates next monthly partition. Returns count moved.</td></tr>
</table>
</div>

<h3>Trigger Functions</h3>
<div class="card wrap">
<table class="wrap">
<tr><th>Trigger</th><th>Event</th><th>Purpose</th></tr>
<tr><td><code>trg_emp_dept_count</code></td><td>INSERT / UPDATE OF department_id, is_deleted / DELETE</td><td>Maintains <code>departments.employee_count</code>. Handles soft-delete and transfers.</td></tr>
<tr><td><code>trg_lr_sync_leave_type</code></td><td>BEFORE INSERT OR UPDATE OF leave_type_id ON leave_requests</td><td>Copies <code>leave_types.code</code> → denormalized <code>leave_type</code>.</td></tr>
<tr><td><code>trg_lb_sync_leave_type</code></td><td>BEFORE INSERT OR UPDATE OF leave_type_id ON leave_balances</td><td>Same sync for the balance ledger.</td></tr>
<tr><td><code>trg_lr_no_overlap</code></td><td>BEFORE INSERT OR UPDATE OF start_date, end_date, status</td><td>Rejects overlapping PENDING/APPROVED leave requests.</td></tr>
</table>
</div>

<h3>Views</h3>
<div class="card wrap">
<table class="wrap">
<tr><th>View</th><th>Purpose</th></tr>
<tr><td><code>vw_active_employees</code></td><td>Non-deleted employees with department/designation names and computed full_name.</td></tr>
<tr><td><code>vw_attendance_summary</code></td><td>Per-employee monthly rollup: present, late, absent, hours, overtime.</td></tr>
<tr><td><code>vw_leave_summary</code></td><td>Per-employee per-type annual rollup: total, pending, approved, rejected.</td></tr>
</table>
</div>
</section>

<!-- ══════════════════════════════════════════════════════════════════ -->
<!-- 10. SEED DATA                                                    -->
<!-- ══════════════════════════════════════════════════════════════════ -->
<section id="seed">
<h2>10. Seed Data</h2>

<h3>Roles &amp; Permission Counts</h3>
<div class="card">
<table class="wrap">
<tr><th>Role</th><th>Permissions</th><th>Scope</th></tr>
<tr><td><code>SUPER_ADMIN</code></td><td>75</td><td>Everything — including settings and audit export</td></tr>
<tr><td><code>ADMIN</code></td><td>73</td><td>All minus SETTINGS:UPDATE, AUDIT:EXPORT</td></tr>
<tr><td><code>HR</code></td><td>48</td><td>Employee lifecycle, attendance, leave admin, face enrollment</td></tr>
<tr><td><code>MANAGER</code></td><td>14</td><td>Read own team, approve attendance &amp; leave</td></tr>
<tr><td><code>EMPLOYEE</code></td><td>13</td><td>Self-service: mark attendance, apply leave, view payslips</td></tr>
</table>
</div>

<h3>Departments</h3>
<div class="card">
<table class="wrap">
<tr><th>Code</th><th>Name</th><th>Location</th><th>Cost Center</th></tr>
<tr><td>HRD</td><td>Human Resources</td><td>Rishikesh</td><td>CC-HRD</td></tr>
<tr><td>FIN</td><td>Finance &amp; Accounts</td><td>Rishikesh</td><td>CC-FIN</td></tr>
<tr><td>ENG</td><td>Engineering</td><td>Rishikesh</td><td>CC-ENG</td></tr>
<tr><td>OPS</td><td>Operations</td><td>Rishikesh</td><td>CC-OPS</td></tr>
<tr><td>IT</td><td>Information Technology</td><td>Rishikesh</td><td>CC-IT</td></tr>
<tr><td>ADM</td><td>Administration</td><td>Rishikesh</td><td>CC-ADM</td></tr>
<tr><td>SAF</td><td>Safety &amp; Security</td><td>Rishikesh</td><td>CC-SAF</td></tr>
<tr><td>LEG</td><td>Legal &amp; Compliance</td><td>Rishikesh</td><td>CC-LEG</td></tr>
</table>
</div>

<h3>Designations</h3>
<div class="card">
<table class="wrap">
<tr><th>Code</th><th>Name</th><th>Grade</th><th>Level</th><th>Salary Range (₹)</th><th>Managerial</th></tr>
<tr><td>GM</td><td>General Manager</td><td>A</td><td>8</td><td>2,50,000 – 4,00,000</td><td>Yes</td></tr>
<tr><td>DGM</td><td>Deputy General Manager</td><td>B</td><td>7</td><td>1,80,000 – 2,80,000</td><td>Yes</td></tr>
<tr><td>CHM</td><td>Chief Manager</td><td>C</td><td>6</td><td>1,30,000 – 2,00,000</td><td>Yes</td></tr>
<tr><td>SM</td><td>Senior Manager</td><td>C</td><td>6</td><td>1,10,000 – 1,70,000</td><td>Yes</td></tr>
<tr><td>MGR</td><td>Manager</td><td>D</td><td>5</td><td>90,000 – 1,40,000</td><td>Yes</td></tr>
<tr><td>DM</td><td>Deputy Manager</td><td>D</td><td>5</td><td>75,000 – 1,15,000</td><td>Yes</td></tr>
<tr><td>AM</td><td>Assistant Manager</td><td>D</td><td>4</td><td>60,000 – 95,000</td><td>No</td></tr>
<tr><td>SE</td><td>Senior Engineer</td><td>E</td><td>4</td><td>55,000 – 85,000</td><td>No</td></tr>
<tr><td>ENGG</td><td>Engineer</td><td>E</td><td>3</td><td>45,000 – 70,000</td><td>No</td></tr>
<tr><td>AE</td><td>Assistant Engineer</td><td>E</td><td>3</td><td>40,000 – 60,000</td><td>No</td></tr>
<tr><td>EXEC</td><td>Executive</td><td>F</td><td>2</td><td>35,000 – 55,000</td><td>No</td></tr>
<tr><td>SO</td><td>Senior Officer</td><td>F</td><td>2</td><td>30,000 – 45,000</td><td>No</td></tr>
<tr><td>OFF</td><td>Officer</td><td>F</td><td>2</td><td>25,000 – 40,000</td><td>No</td></tr>
<tr><td>TA</td><td>Technical Assistant</td><td>F</td><td>1</td><td>22,000 – 35,000</td><td>No</td></tr>
<tr><td>AST</td><td>Assistant</td><td>F</td><td>1</td><td>20,000 – 32,000</td><td>No</td></tr>
</table>
</div>

<h3>Default Shift</h3>
<div class="card ok">
<p><strong>GENERAL</strong> — 09:00 to 18:00, 60-min break, 15-min
grace. All employees default to this until a department-specific roster
is configured.</p>
</div>

<h3>Bootstrap Admin</h3>
<div class="card info">
<p><code>admin / admin123</code> — <code>must_change_password = true</code>.
Password stored as bcrypt <code>$2b$</code> hash. Assigned SUPER_ADMIN role.
<code>employee_id</code> is NULL (no HR record needed for system admin).</p>
</div>
</section>

<!-- ══════════════════════════════════════════════════════════════════ -->
<!-- 11. DESIGN RATIONALE                                             -->
<!-- ══════════════════════════════════════════════════════════════════ -->
<section id="rationale">
<h2>11. Design Rationale</h2>

<h3>Why VARCHAR + CHECK, Not PG Enums</h3>
<div class="card">
<p>The original V1 used <code>CREATE TYPE leave_type AS ENUM(...)</code>.
This failed in two ways:</p>
<ol>
  <li><strong>Duplicate label bug:</strong> <code>'PL'</code> appeared
  twice, making the migration unrecoverable.</li>
  <li><strong>Hibernate mismatch:</strong> <code>@Enumerated(EnumType.STRING)</code>
  tells Hibernate the column is VARCHAR. With <code>ddl-auto: update</code>,
  Hibernate creates VARCHAR — but <code>ddl-auto: validate</code> expects
  PG enum types. Dev and prod schemas diverge.</li>
</ol>
<p>VARCHAR + CHECK is semantically identical (string constraints),
simpler to migrate (no <code>ALTER TYPE</code>), and matches Hibernate's
actual DDL.</p>
</div>

<h3>Why Two-Tier Attendance</h3>
<div class="card">
<p>The entity model expects one attendance row per employee per day.
Real-world check-in scenarios require multiple punches (lunch breaks,
re-entry). The <code>attendance</code> daily aggregate captures the
summary; <code>attendance_events</code> preserves every punch with
timestamp, method, and face verification data. This keeps the entity
contract simple while maintaining full auditability.</p>
</div>

<h3>Why pgvector Over JSON/Redis</h3>
<div class="card">
<p>The AI service's <code>json_repository.py</code> explicitly notes
"swap for a Redis/pgvector repository when scaling past that." pgvector
gives us:</p>
<ul>
  <li>Persistent vector storage co-located with the relational schema.</li>
  <li>HNSW index for sub-millisecond approximate nearest-neighbor search.</li>
  <li>No additional infrastructure (Redis) for the face gallery.</li>
  <li>ACID transactions — face enrollment and employee creation are in
  the same DB.</li>
</ul>
</div>

<h3>Why SHA-256 for Refresh Tokens</h3>
<div class="card">
<p>JWT refresh tokens are bearer credentials. If the DB is compromised,
plaintext tokens would allow session hijacking. SHA-256 hashes are
irreversible — an attacker needs the original token (from the client's
Secure cookie) to authenticate. The <code>jti</code> claim provides
audit correlation without storing the token itself.</p>
</div>

<h3>Why BRIN on Audit Logs</h3>
<div class="card">
<p><code>audit_logs</code> is append-only — new rows always have the
latest timestamp. BRIN indexes store one min/max summary per data block.
For time-ordered inserts, this means the index is essentially free
(~128 blocks per summary entry) compared to a B-tree that stores one
entry per row. Time-range queries ("show me what happened last week")
scan only the relevant blocks.</p>
</div>

<h3>Why Deferred Foreign Keys</h3>
<div class="card">
<p>Two circular dependencies exist:</p>
<ol>
  <li><code>departments.department_head_id</code> → <code>employees</code>
  and <code>employees.department_id</code> → <code>departments</code>.</li>
  <li><code>attendance.regularization_id</code> →
  <code>attendance_regularizations</code> and
  <code>attendance_regularizations.attendance_id</code> →
  <code>attendance</code>.</li>
</ol>
<p>PostgreSQL cannot create FK references before the target table exists.
The pattern: create both tables without the circular FK, then
<code>ALTER TABLE ... ADD CONSTRAINT</code> once both exist.</p>
</div>

<h3>Why Leave Types Are Configurable</h3>
<div class="card">
<p>The original design used a hardcoded PG enum for leave types. Making
<code>leave_types</code> a proper lookup table with policy defaults
(default_balance, carry_forward_limit, accrual_rate, requires_approval)
makes the system extensible. New leave categories (comp-off, bereavement,
work-from-home) can be added via the admin UI without a migration. The
denormalized <code>leave_type</code> columns in leave_requests/leave_balances
are synced by triggers to maintain read-model compatibility with the
JPA entity enum.</p>
</div>

<h3>Why Partitioned Archive</h3>
<div class="card">
<p><code>audit_logs</code> cannot be range-partitioned directly because
the entity uses a single-column BIGSERIAL PK (PG requires the partition
key in all unique constraints). The archive table uses
<code>(id, archived_at)</code> as PK. Monthly partitions enable cheap
retention management — dropping a partition is instant vs. deleting
millions of rows. The <code>partition_audit_logs()</code> function is
designed to be called by a scheduled job (pg_cron or application
scheduler).</p>
</div>

<div class="card hl" style="margin-top:2.5rem">
<p><strong>Summary.</strong> 42 tables, 125 indexes, 437 constraints
across 9 migrations — all validated against PostgreSQL 16 with pgvector.
The schema is designed to match Hibernate's actual DDL behavior, enforce
invariants at the database level, and support the full employee lifecycle
from onboarding to face-recognition-powered attendance.</p>
</div>
</section>

</body>
</html>
"""

OUTPUT.write_text(HTML + BODY, encoding="utf-8")
print(f"Written to {OUTPUT} — {OUTPUT.stat().st_size:,} bytes")

# ── Content-only variant for Artifact publishing ─────────────────────
# The Artifact tool wraps the file in its own <head>/<body> skeleton,
# so strip the outer document tags but keep <style>/<script>/sections.
import re
content = re.sub(r'(?is)^\s*<!doctype html>\s*<html[^>]*>\s*<head>', '', HTML + BODY)
content = content.replace('</head>', '')
content = content.replace('<body>', '').replace('</body>', '')
content = re.sub(r'(?is)</html>\s*$', '', content)
ART_OUTPUT = OUTPUT.with_name("database-design-artifact.html")
ART_OUTPUT.write_text(content.strip() + "\n", encoding="utf-8")
print("Artifact variant -> {} ({} bytes)".format(ART_OUTPUT, ART_OUTPUT.stat().st_size))
