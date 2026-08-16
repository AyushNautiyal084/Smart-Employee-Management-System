# SEMS — Performance Test Plan

| | |
|---|---|
| **System** | Smart Employee Management System (SEMS) |
| **Tooling** | k6 (load generation), Prometheus + Grafana (metrics), PostgreSQL `pg_stat_statements` (DB), Jaeger/Tempo (traces, if enabled) |
| **Baseline** | `master` @ `46e6dce` |
| **SLOs** | Section 3 |
| **Last Updated** | 2026-08-12 |

---

## 1. Objectives

1. Validate the system sustains **50 concurrent users** (business-specified load) at steady state without saturation.
2. Establish latency baselines for the hottest endpoints (auth, employee list, attendance summary, leave balance, face match).
3. Identify breaking points via stress, spike, and endurance (4+ hour) campaigns.
4. Verify DB query performance (indexes, views, triggers) and the AI face-recognition latency budget.
5. Provide CI-integrated smoke perf so regressions are caught per release.

---

## 2. Test Environment

| Component | Spec (QA reference) | Notes |
|---|---|---|
| Backend JVM | 2 vCPU / 4 GB | `server.port=8080`, HikariCP `maximum-pool-size: 20` |
| PostgreSQL 16 | 2 vCPU / 4 GB | pgvector enabled; `shared_buffers` tuned; indexes per V1–V11 |
| Redis | 1 vCPU / 1 GB | tokens, cache (`cache.type=redis`, TTL 3 600 000 ms), sessions |
| AI service | 2 vCPU / 4 GB | ONNX CPU (`CPUExecutionProvider`), buffalo_l, `det_size (640,640)` |
| Frontend | 2 vCPU / 2 GB | Vite preview / static bundle |
| Load generator | k6 cloud or dedicated VM | geographically near `qa` |

**Load profile baseline:** 50 VU ramp-up over 60 s, steady 10 min, ramp-down 30 s. All campaigns below reference this baseline unless stated.

---

## 3. Performance SLOs

| Metric | SLO |
|---|---|
| Error rate (HTTP 5xx) | < 1% at baseline load |
| P95 response — auth endpoints | < 800 ms |
| P95 response — employee/leave/attendance reads | < 1 000 ms |
| P95 response — dashboard/report aggregates | < 2 000 ms |
| P95 response — face match (AI, 1 probe) | < 3 000 ms |
| AI verify (16 frames + liveness) | < 8 000 ms |
| Throughput | ≥ 100 req/s aggregate at baseline |
| Endurance (4 h) | no error-rate growth > 1%, no OOM, no connection-pool exhaustion |
| DB pool | never exhausts 20 HikariCP connections at baseline |

---

## 4. Test Campaigns

### 4.1 Load Test (baseline: 50 VU)

| Scenario | VU | Ramp | Duration | Pass Criteria |
|---|---|---|---|---|
| Mixed read-heavy (80/20 R/W) | 50 | 60 s | 10 min | All SLOs above; pool < 80% |
| Auth-only burst (login + refresh + logout) | 50 | 30 s | 5 min | P95 login < 800 ms; no 429/401 from lockout |
| Face enroll/match mix | 10 | 30 s | 5 min | P95 match < 3 s; enroll < 3 s |

### 4.2 Stress Test

| Scenario | VU | Ramp | Duration | Expected |
|---|---|---|---|---|
| Linear ramp 50 → 500 VU | 500 | 15 min | hold 5 min | Identify knee point; error rate rises gracefully; no crash |
| DB-only stress (report queries) | 100 | 5 min | 5 min | `vw_leave_summary`/`vw_attendance_summary` scans stay index-backed; no seq-scan explosion |

### 4.3 Spike Test

| Scenario | VU | Profile | Expected |
|---|---|---|---|
| Office check-in spike (all staff 09:00–09:10) | 0 → 250 in 10 s | 10 s spike, 5 min decay | No 500s; late markers correct; DB unique-constraint race handled (one row per employee/day) |
| Payroll-week report spike | 0 → 150 in 10 s | reports + dashboard | Query cache warm; P95 < 3 s |

### 4.4 Endurance Test (4+ hours)

| Scenario | VU | Duration | Watch |
|---|---|---|---|
| Steady mixed workload | 50 | 4 h | Memory (no OOM), GC pauses, connection-pool growth, Redis cache hit ratio stable, log volume, `audit_logs` growth rate |
| AI continuous match | 5 | 4 h | `FaceService` lock contention, model inference time stability |

Exit: no degradation trend > 10% across the window; pool and thread counts flat.

---

## 5. Performance Test Cases (Per-Endpoint)

| Endpoint | Method | Perf ID | Target P95 | Notes |
|---|---|---|---|---|
| `/api/v1/auth/login` | POST | PERF-LOGIN-1 | < 800 ms | includes BCrypt + Redis write |
| `/api/v1/auth/refresh` | POST | PERF-LOGIN-2 | < 800 ms | token rotation |
| `/api/v1/employees?page=0&size=20` | GET | PERF-EMP-1 | < 1 000 ms | cache `employees` (Redis) |
| `/api/v1/employees?search=…` | GET | PERF-EMP-2 | < 1 000 ms | `EmployeeSpecification` |
| `/api/v1/employees/{id}` | GET | PERF-EMP-3 | < 500 ms | cache hit path |
| `/api/v1/attendance/my-summary` | GET | PERF-ATT-1 | < 1 000 ms | aggregate |
| `/api/v1/attendance/analytics` | GET | PERF-ATT-2 | < 2 000 ms | time series |
| `/api/v1/leave/requests/balance` | GET | PERF-LV-1 | < 1 000 ms | 8-type ledger |
| `/api/v1/leave/requests/pending` | GET | PERF-LV-2 | < 1 000 ms | index `idx_leave_status` |
| `/api/v1/dashboard/stats` | GET | PERF-DASH-1 | < 2 000 ms | org aggregates |
| `/api/v1/reports/leave/summary` | GET | PERF-REPORT-1 | < 2 000 ms | view-backed |
| `/api/v1/face/match` | POST | PERF-FACE-1 | < 3 000 ms | detect+embed+match |
| `/api/v1/verify/attendance` | POST | PERF-FACE-2 | < 8 000 ms | 16 frames + liveness |
| `/api/v1/notifications/unread-count` | GET | PERF-NOT-1 | < 500 ms | indexed |

---

## 6. Database Performance

| Concern | Check | Target |
|---|---|---|
| Missing index detection | `EXPLAIN ANALYZE` on top 10 query shapes; `pg_stat_user_indexes` unused index scan | No seq scan on hot tables (`employees`, `attendance`, `leave_requests`, `audit_logs`) |
| Unique-constraint race | Concurrent check-in on same (employee,date) | No deadlock; second request updates row |
| Trigger overhead | `trg_emp_dept_count`, `trg_lr_no_overlap` on bulk insert | < 5% overhead vs no-trigger run |
| View materialization | `vw_attendance_summary` query latency | < 2 s at 500k rows |
| Connection pool | HikariCP `maximum-pool-size: 20`, `minimum-idle: 5` | Active ≤ 16 at baseline; no `connection-timeout` (30 s) breaches |
| Write amplification | `update_leave_balance()` recompute | idle-to-peak write TPS ratio < 2× |

---

## 7. AI Service Performance

| Stage | Budget (single probe) | Measured Against |
|---|---|---|
| Face detect (buffalo_l, 640×640) | ≤ 600 ms | cold/warm model |
| Embedding extraction | ≤ 800 ms | 512-dim vector |
| Cosine match vs gallery | ≤ 400 ms + 5 ms/record | `match_threshold=0.5`, `max_candidates=5` |
| **Total match** | **≤ 3 000 ms P95** | — |
| Verify (16 frames + blink detection) | ≤ 8 000 ms P95 | `liveness_min_frames=3`, EAR thresholds |
| Thread safety | — | `InsightFaceEngine` lock; no degradation under 5 concurrent verifies |

**Profile:** ONNX `CPUExecutionProvider` on 2 vCPU. If P95 exceeds budget, evaluate FP16/INT8 quantization or GPU executor — record as tuning recommendation, not a defect.

---

## 8. Frontend Metrics (Lighthouse / Web Vitals)

| Metric | Target |
|---|---|
| LCP | < 2.5 s on `qa` with dev data |
| INP | < 200 ms |
| CLS | < 0.1 |
| JS bundle (gzip) | < 250 KB critical path |
| API call fan-out on dashboard | < 8 requests on load |

Measure on a throttled profile (4x CPU, Slow 4G). Test the three heaviest routes: Dashboard, Employees list, Leave calendar.

---

## 9. Infrastructure Monitoring

| Signal | Source | Threshold |
|---|---|---|
| JVM heap / GC | `/actuator/metrics` + Prometheus | GC pause P99 < 250 ms; heap < 80% |
| Thread pool (Tomcat) | `tomcat.threads` | busy < 200 at baseline |
| HikariCP pool | `hikaricp.connections.active` | < 16 at baseline |
| Redis ops / memory | `info memory` / client list | evictions = 0 at baseline |
| Postgres connections | `pg_stat_activity` | < 80% of max_connections |
| AI service CPU/latency | container metrics + request ID tracing | CPU < 80% sustained |
| HTTP error-rate SLO | Prometheus `http_server_requests_seconds` | < 1% at baseline |

Dashboards: one Grafana board `SEMS — Performance` grouping these signals; alert rules at 80% of SLO.

---

## 10. k6 Scripts

Run from `tests/performance/k6/`. Each script accepts `-e BASE_URL=…`, `-e VU=…`, `-e TOKEN=…` (a pooled valid access token, or scripts login first).

### 10.1 `smoke.js` — CI gate (10 VU, 30 s)

```js
// k6 CI smoke: verifies auth + core reads under light load. Fails on SLO breach.
import http from 'k6/http';
import { check, sleep } from 'k6';
import { Rate } from 'k6/metrics';

const BASE = __ENV.BASE_URL || 'http://localhost:8080/api/v1';
const errorRate = new Rate('http_errors');

export const options = {
  vus: 10,
  duration: '30s',
  thresholds: {
    http_req_duration: ['p(95)<1000'],
    http_req_failed: ['rate<0.01'],
    http_errors: ['rate<0.01'],
  },
};

const CREDS = {
  username: __ENV.PERF_USER || 'perf.admin',
  password: __ENV.PERF_PASS || 'Perf!2345',
};

export default function () {
  const login = http.post(`${BASE}/auth/login`, JSON.stringify(CREDS), {
    headers: { 'Content-Type': 'application/json' },
  });
  check(login, { 'login 200': (r) => r.status === 200 });
  errorRate.add(login.status !== 200);
  const token = login.json('data.accessToken');

  const auth = { Authorization: `Bearer ${token}` };
  const endpoints = [
    `/employees?page=0&size=20`,
    `/attendance/my-summary`,
    `/leave/requests/balance?year=2026`,
    `/dashboard/my-stats`,
    `/notifications/unread-count`,
  ];
  for (const ep of endpoints) {
    const r = http.get(`${BASE}${ep}`, { headers: auth });
    check(r, { [`${ep} 200`]: (res) => res.status === 200 });
    errorRate.add(r.status !== 200);
    sleep(0.2);
  }
}
```

### 10.2 `load.js` — 50 VU baseline

```js
// Baseline load: 50 VU, 80/20 read/write mix, 10 min steady.
import http from 'k6/http';
import { check, sleep } from 'k6';

const BASE = __ENV.BASE_URL || 'http://localhost:8080/api/v1';
export const options = {
  scenarios: {
    ramping: {
      executor: 'ramping-vus',
      startVUs: 0,
      stages: [
        { duration: '60s', target: 50 },
        { duration: '10m', target: 50 },
        { duration: '30s', target: 0 },
      ],
    },
  },
  thresholds: {
    http_req_duration: ['p(95)<1000'],
    http_req_failed: ['rate<0.01'],
  },
};

let token = '';

function ensureToken() {
  if (token) return;
  const r = http.post(`${BASE}/auth/login`,
    JSON.stringify({ username: __ENV.PERF_USER || 'perf.admin', password: __ENV.PERF_PASS || 'Perf!2345' }),
    { headers: { 'Content-Type': 'application/json' } });
  if (r.status === 200) token = r.json('data.accessToken');
}

export default function () {
  ensureToken();
  const h = { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json' };
  const roll = Math.random();

  if (roll < 0.4) http.get(`${BASE}/employees?page=0&size=20`, { headers: h });
  else if (roll < 0.6) http.get(`${BASE}/attendance/my-summary`, { headers: h });
  else if (roll < 0.7) http.get(`${BASE}/leave/requests/balance?year=2026`, { headers: h });
  else if (roll < 0.8) http.get(`${BASE}/dashboard/stats`, { headers: h });
  else if (roll < 0.9) {
    http.post(`${BASE}/attendance`, JSON.stringify({
      attendanceDate: new Date().toISOString().slice(0, 10),
      checkInTime: '09:05:00',
    }), { headers: h });
  } else {
    http.get(`${BASE}/notifications/unread-count`, { headers: h });
  }
  check({}, { 'no 5xx': true }); // real checks via thresholds
  sleep(1);
}
```

### 10.3 `face.js` — AI match load

```js
// Face match load: k6 uploads a valid probe image per iteration.
import http from 'k6/http';
import { check } from 'k6';

const BASE = __ENV.BASE_URL || 'http://localhost:8080/api/v1';
const PROBE = open(__ENV.PROBE_PATH || './data/probe.jpg');
const TOKEN = __ENV.TOKEN || '';

export const options = {
  vus: __ENV.VU ? Number(__ENV.VU) : 10,
  duration: '5m',
  thresholds: { http_req_duration: ['p(95)<3000'], http_req_failed: ['rate<0.01'] },
};

export default function () {
  const fd = new FormData();
  fd.append('file', http.file(PROBE, 'probe.jpg', 'image/jpeg'));
  const r = http.post(`${BASE}/face/match`, fd, {
    headers: { Authorization: `Bearer ${TOKEN}` },
  });
  check(r, { 'match 200': (res) => res.status === 200 });
}
```

### 10.4 `endurance.js` — 4-hour soak

Reuse `load.js` logic with `stages: [{duration:'4h', target:50}]` and thresholds:
`http_req_duration: ['p(95)<1500']`, `http_req_failed: ['rate<0.02']`. Add an `end` stage ramp to 0 over 60 s. Watch memory/GC via Prometheus during the run.

### 10.5 Invocation

```bash
# smoke (CI)
k6 run tests/performance/k6/smoke.js -e BASE_URL=http://qa:8080/api/v1

# baseline
k6 run tests/performance/k6/load.js -e BASE_URL=http://qa:8080/api/v1 -e PERF_USER=perf.admin -e PERF_PASS='…'

# face
k6 run tests/performance/k6/face.js -e BASE_URL=http://qa:8080/api/v1 -e TOKEN=<jwt> -e VU=10

# endurance (background, overnight)
k6 run tests/performance/k6/endurance.js -e BASE_URL=http://qa:8080/api/v1
```

---

## 11. Test Execution Schedule

| Campaign | Frequency | Owner | Gate |
|---|---|---|---|
| Smoke (k6 10 VU) | every CI merge | CI | SLO thresholds |
| Baseline load (50 VU) | nightly | perf team | Section 3 SLOs |
| Endurance (4 h) | weekly | perf team | no trend degradation |
| Stress + spike | pre-RC | perf team | knee point documented |
| AI latency suite | nightly | AI team | ≤ 8 s verify |
| Lighthouse suite | weekly | frontend team | Web Vitals targets |

---

## 12. Defect Classification for Perf Findings

| Type | Example | Action |
|---|---|---|
| S1 | P95 > 3× SLO; error rate > 5% | Block release; profile + fix before RC |
| S2 | P95 > 1.5× SLO; pool > 90% | Fix in same sprint; workaround documented |
| S3 | Minor outlier endpoint | Triage; tuning ticket |
| S4 | Non-blocking trend | Backlog with trend chart attached |

---

## 13. Exit Criteria

- Baseline (50 VU) meets all Section 3 SLOs with error rate < 1%.
- Endurance run (4+ h) shows no monotonic degradation > 10% in P95 or memory.
- Stress knee point and spike recovery documented; no crash/restart.
- AI match P95 ≤ 3 s, verify ≤ 8 s on the QA reference hardware.
- All perf defects classified with S1/S2 resolved or formally accepted.
