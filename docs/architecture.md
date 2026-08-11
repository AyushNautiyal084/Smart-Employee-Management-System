<title>Architecture — Smart Employee Management System</title>

## 1 High-Level Architecture

```
┌─────────────────────────────────────────────────────────────────────┐
│                         CLIENT LAYER                                │
│               React 19 SPA (Vite build, served by Nginx)            │
│              http://localhost (TLS in production)                    │
└──────────────────────────┬──────────────────────────────────────────┘
                           │ HTTPS
                           ▼
┌─────────────────────────────────────────────────────────────────────┐
│                      NGINX API GATEWAY                              │
│           Reverse proxy + TLS termination + rate limiting           │
│           Routes: /api/→backend, /faces/→ai-service, /→frontend    │
│              https:// (TLS)  |  http://localhost:5173 (dev)          │
└──────────┬──────────────────┬──────────────────┬───────────────────┘
           │                  │                  │
           ▼                  ▼                  ▼
┌──────────────────┐  ┌─────────────────┐  ┌──────────────────────────┐
│  Spring Boot     │  │  FastAPI        │  │  Redis Cache             │
│  Backend :8080   │  │  AI Service:8000│  │  Session + JWT blacklist  │
│  Java 21         │  │  Python 3.11    │  │  Port 6379               │
│  Spring Security │  │  InsightFace     │  │                          │
│  JWT Auth        │  │  ONNX Runtime    │  │                          │
└────────┬─────────┘  └────────┬─────────┘  └──────────────────────────┘
         │                      │
         └──────────┬──────────┘
                    ▼
           ┌──────────────────┐
           │   PostgreSQL 16   │
           │  pgvector (512)   │
           │   Port 5432       │
           └──────────────────┘
```

## 2 Component Design

### 2.1 Backend — Spring Boot API (`apps/backend`)
Layers (clean architecture):
```
application/         ← DTOs, Controllers, Mappers
  controller/        REST endpoints (one per domain module)
  dto/request/       Inbound validation objects
  dto/response/      Outbound envelope (ApiResponse<T>)
  mapper/            MapStruct object mappings
domain/              ← Domain entities + repository interfaces
  {module}/entity/   JPA entities (one per DB table)
  {module}/repository/ Spring Data JPA repositories
infrastructure/      ← Outbound dependencies
  security/          JWT filter, UserDetailsService, SecurityConfig
  exception/          Global @RestControllerAdvice
  audit/              AuditLogAspect, AuditContext
config/              @Configuration classes (Redis, JWT, CORS, etc.)
```

Key infrastructure components:
- **JwtTokenProvider** — Issues + validates JWT access + refresh tokens; refresh tokens stored in DB with expiry
- **AuditLogAspect** — `@Around` any `@Transactional` write method in domain layer; writes to `audit_logs` synchronously within the same transaction
- **GlobalExceptionHandler** — Maps business exceptions → consistent `ApiResponse.error()` with appropriate HTTP status

### 2.2 AI Service — FastAPI (`apps/ai-service`)
```
app/
  api/routes/
    faces.py         Face enrollment, list, delete, match
    verify.py        Liveness gate + identity match → attendance verify
    health.py        Liveness + readiness probes
  services/
    face_service.py  InsightFace ArcFace12 detection + embedding
    liveness.py      MediaPipe blink + head-movement detection
  models/            ONNX model artifacts
  utils/             Image preprocessing, vector DB helpers
```

Security: Each route validates the `Authorization: Bearer <jwt>` header by calling the backend `/api/v1/auth/validate` endpoint (configured via `BACKEND_URL` env var) before processing.

### 2.3 Frontend — React SPA (`apps/frontend`)
```
src/
  components/
    ui/              shadcn/ui primitives (Button, Card, Dialog, etc.)
    forms/           react-hook-form + zod schemas per feature
    layout/          AppShell, Sidebar, Header, Footer
  pages/
    auth/            LoginPage, ForgotPasswordPage
    dashboard/       DashboardPage (stats + recent activity)
    employees/       List, Create, Edit, Detail pages
    attendance/      AttendancePage (check-in/out widget)
    leave/           LeavePage, LeaveCalendarPage, HolidaysPage
    reports/         ReportPage (charts + export)
    notifications/   NotificationsPage
    settings/        ProfilePage, ChangePasswordPage
  stores/
    authStore.ts      Zustand store: user, token, login/logout
  services/
    api.ts           Axios instance with JWT interceptor
  types/
    index.ts         Shared TypeScript interfaces
```

State management: Zustand for auth state; TanStack Query for all server state (caching, invalidation, optimistic updates).

## 3 Security Architecture

### 3.1 Authentication Flow
```
User → POST /api/v1/auth/login {username, password}
      → Backend validates BCrypt hash in DB
      → Issues access token (15 min) + stores refresh token (7 day)
      ← { accessToken, refreshToken, user: {...} }
User → All subsequent requests: Authorization: Bearer <accessToken>
      → JwtAuthenticationFilter validates signature + expiry
      → SecurityContext populated for @PreAuthorize checks
User → POST /api/v1/auth/refresh {refreshToken}
      → Validates token in DB → issues new access token
```

### 3.2 Role-Based Access Control
```
ADMIN role   → /api/v1/admin/**
ADMIN+HR     → /api/v1/hr/**
ADMIN+HR+MG  → /api/v1/manager/**
All auth     → All other paths (employees/self, notifications, etc.)
```

### 3.3 Data Protection
- Face images never persisted; only 512-dexter embeddings stored in pgvector
- Passwords BCrypt-hashed (cost factor 12)
- JWT secret ≥ 32 random bytes; never logged
- Refresh tokens stored hashed in DB; invalidated on password change
- Audit logs capture old/new values but redact sensitive fields
- Redis session keys prefixed; TTL enforced

## 4 Data Architecture

### 4.1 Entity Relationship (Core)
```
users ←user_roles→ roles ←role_permissions→ permissions
users ←employee_users→ employees ←department
employees ←employee_documents
employees ←punch_events ←attendance ←shifts
employees ←leave_balances ←leave_requests ←leave_approvals
employees ←face_profiles (embedding)
employees ←notifications
employees ←audit_logs
```

### 4.2 Ledger Pattern (Leave Balances)
DB trigger `trg_update_leave_balance_on_insert` fires on every `leave_requests` INSERT where `status = 'APPROVED'`. It atomically debits the employee's leave balance, guaranteeing consistency without application-level locking.

### 4.3 Audit Log Partitioning
Live writes go to `audit_logs`. A monthly cron runs `create_audit_archive_partition()` which creates a new `audit_logs_2026_08`-style child table and moves qualifying rows. Old child tables are retained per the 7-year data retention policy.

### 4.4 pgvector Schema
```sql
CREATE EXTENSION vector;
ALTER TABLE face_profiles ADD COLUMN embedding vector(512);
-- Vector similarity search:
SELECT id, 1 - (embedding <=> $1) AS score
FROM face_profiles
WHERE embedding <=> $1 < 0.5   -- cosine distance threshold 0.5
ORDER BY embedding <=> $1
LIMIT 1;
```

## 5 API Contracts

### 5.1 Standard Response Envelope
```json
{
  "success": true,
  "message": "Operation successful",
  "data": { ... },
  "timestamp": "2026-08-11T10:30:00Z",
  "path": "/api/v1/employees"
}
```
Error: `success: false`, `error` field present with code + message.

### 5.2 Pagination
```json
{
  "success": true,
  "data": {
    "content": [ ... ],
    "totalElements": 150,
    "totalPages": 15,
    "page": 0,
    "size": 10
  }
}
```

### 5.3 Key API Paths
| Path | Description |
|---|---|
| `POST /api/v1/auth/login` | Authenticate |
| `POST /api/v1/auth/refresh` | Refresh access token |
| `GET/POST /api/v1/employees` | List/Create employees |
| `GET/PUT/DELETE /api/v1/employees/{id}` | Employee CRUD |
| `POST /api/v1/employees/{id}/documents` | Upload document |
| `GET/POST /api/v1/attendance` | Record/List attendance |
| `GET/POST /api/v1/leave/requests` | Leave workflow |
| `PUT /api/v1/leave/requests/{id}/approve` | Approve leave |
| `GET/POST /api/v1/holidays` | Holiday management |
| `POST /api/v1/faces/enroll` | Enroll face |
| `POST /api/v1/faces/{id}/verify` | Verify identity |
| `POST /attendance/verify` | Full check-in (AI service) |
| `GET /api/v1/notifications` | List notifications |
| `GET /api/v1/roles`, `/permissions` | RBAC |
| `GET /api/v1/dashboard/stats` | Dashboard data |

## 6 Deployment Architecture

### 6.1 Docker Compose Layout (Production)
```
nginx (443 → 80)          TLS termination + upstream routing
  ├── backend:8080         Spring Boot JAR
  ├── ai-service:8000      FastAPI Uvicorn
  ├── postgres:5432        PostgreSQL 16 + pgvector
  └── redis:6379           Redis 7
```

### 6.2 Nginx Routing
- `location /api/` → `http://backend:8080`
- `location /faces/` → `http://ai-service:8000`
- `location /` → static frontend build (root mounted from `apps/frontend/dist`)
- `location /api/v1/auth/**` → permit all; all others → `auth_request /_auth`

### 6.3 CI/CD Pipeline
GitHub Actions per service (backend, frontend, ai-service):
1. Checkout + setup (Java 21 / Node 20 / Python 3.11)
2. Lint + test (`mvn test`, `npm run lint`, `flake8`)
3. Build Docker image → push to `ghcr.io/thdc/sems-{service}`
4. Deploy via SSH to production server (`docker compose pull && docker compose up -d`)

### 6.4 Environment Variables
| Variable | Purpose | Required |
|---|---|---|
| `POSTGRES_DB/PASSWORD/HOST/PORT` | DB connection | Yes |
| `REDIS_HOST/PASSWORD` | Cache/session | Yes |
| `JWT_SECRET` | Token signing | Yes (prod) |
| `CORS_ORIGINS` | Frontend origin(s) | Yes |
| `VITE_API_BASE_URL` | Frontend → API path | Yes (build-time) |
| `BACKEND_URL` | AI service → backend validation | Yes |
| `INSIGHTFACE_MODEL_DIR` | ONNX model cache | No |

## 7 Infrastructure Configuration

### 7.1 Nginx (`infrastructure/nginx/nginx.conf`)
- Worker processes: auto
- Worker connections: 1024
- Gzip compression on JSON responses
- Client max body size: 10 MB (document uploads)
- Health check endpoint: `/_health` → 200 OK
- `auth_request` module for JWT validation on protected routes

### 7.2 Redis (`infrastructure/redis/redis.conf`)
- `appendonly yes` — AOF persistence
- `maxmemory 256mb` with `allkeys-lru` eviction
- `requirepass` enforced in production

### 7.3 PostgreSQL
- `shared_buffers = 256MB`
- `effective_cache_size = 1GB`
- `pgvector` enabled at database creation
- Point-in-time recovery (PITR) via WAL archiving (production)
- Connection pooling via HikariCP (backend), max 20 connections per service