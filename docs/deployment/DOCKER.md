# Docker Deployment Guide

## Architecture

```
Internet
   │
   ▼
┌─────────────────────────────────────────────────────────────┐
│ nginx (edge gateway) — only public service   :80 / :443    │
│  ├─ /            → frontend  :80   (React SPA)             │
│  ├─ /api/        → backend   :8080 (Spring Boot)           │
│  ├─ /actuator/   → backend   :8080 (health / metrics)      │
│  └─ /ai/         → ai-service:8000 (Face recognition)      │
└─────────────────────────────────────────────────────────────┘
        │                  │                │
        ▼                  ▼                ▼
┌────────────┐   ┌──────────────┐   ┌──────────────┐
│ PostgreSQL │   │    Redis     │   │   Backend    │
│    :5432   │   │    :6379     │   │    :8080     │
│ (internal) │   │  (internal)  │   │  (internal)  │
└────────────┘   └──────────────┘   └──────────────┘
```

All services except nginx are **internal-only** — no host ports exposed in production.

---

## Prerequisites

- Docker Engine 24+ and Compose v2 (`docker compose` — not the legacy `docker-compose`)
- 4 GB RAM minimum for the full stack (2 GB for backend alone)
- 10 GB disk for Docker images

---

## Quick start (development)

```bash
# From the repo root
cp .env.example .env      # edit with real values if needed — defaults work for local dev
docker compose up -d --build

# Seed data + admin user (password: Admin@123)
# Flyway runs on first start; wait for "Started SemsBackendApplication"

# Open in browser
# Frontend : http://localhost:5173
# Backend  : http://localhost:8080/actuator/health
# AI       : http://localhost:8000/health/live
```

Logs:

```bash
docker compose logs -f backend
docker compose logs -f frontend
```

Stop and remove volumes (fresh start):

```bash
docker compose down -v
```

---

## Production deployment

### 1. Configure secrets

```bash
cp .env.example .env
nano .env   # fill in all REQUIRED values
```

| Variable | Description |
|---|---|
| `POSTGRES_PASSWORD` | **REQUIRED** — strong database password |
| `REDIS_PASSWORD` | **REQUIRED** — same value the backend uses |
| `JWT_SECRET` | **REQUIRED** — ≥ 32 random bytes (`openssl rand -base64 48`) |
| `CORS_ORIGINS` | Public frontend origin(s) |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | SMTP credentials |
| `AI_API_KEYS` | Comma-separated API keys for the face-recognition service |

### 2. Build and start

```bash
docker compose -f docker-compose.prod.yml up -d --build
```

First start runs Flyway migrations + the V2 seed script (creates roles, admin user).

### 3. Verify health

```bash
# Gateway
curl -s http://localhost/healthz
# => ok

# Backend (through gateway)
curl -s http://localhost/actuator/health | jq
# => { "status": "UP", ... }

# AI service (through gateway, strip /ai prefix)
curl -s http://localhost/ai/health/live
# => { "status": "ok" }
```

Compose also tracks health:

```bash
docker compose -f docker-compose.prod.yml ps
```

### 4. Default login

| Role | Username | Password |
|---|---|---|
| HR Admin | `admin` | `Admin@123` |

> **Change this password immediately in production.**

---

## TLS / HTTPS

1. Place your certificate in `infrastructure/nginx/ssl/`:

```
infrastructure/nginx/ssl/server.crt
infrastructure/nginx/ssl/server.key
```

Self-signed (testing only):

```bash
openssl req -x509 -nodes -newkey rsa:2048 -days 365 \
  -keyout infrastructure/nginx/ssl/server.key \
  -out    infrastructure/nginx/ssl/server.crt \
  -subj   "/CN=localhost"
```

2. Uncomment the `server 443 ssl` block in `infrastructure/nginx/nginx.conf`.

3. Restart nginx:

```bash
docker compose -f docker-compose.prod.yml restart nginx
```

---

## Container resource summary

| Service | CPU limit | Memory limit | Notes |
|---|---|---|---|
| postgres | 1.0 | 512 MB | Tune `shared_buffers` for large datasets |
| redis | 0.5 | 256 MB | 256 MB maxmemory (allkeys-lru) |
| backend | 2.0 | 1024 MB | JVM heap via `JAVA_OPTS` |
| ai-service | 2.0 | 2048 MB | Model download at build time (~1.2 GB image) |
| frontend | 0.25 | 64 MB | Static files only |
| nginx | 0.25 | 64 MB | Gateway + optional TLS termination |

---

## Logging

All services write to **stdout/stderr** and are captured by the Docker
`json-file` logging driver with rotation:

- `max-size: 10 MB`
- `max-file: 5`

View logs for any service:

```bash
docker compose -f docker-compose.prod.yml logs --tail 100 backend
```

The backend also writes to `logs/sems-backend.log` inside its container
(persisted in the `backend_logs` volume).

---

## Data persistence

| Volume | Contents | Backup? |
|---|---|---|
| `postgres_data` | PostgreSQL data directory | **Yes** — primary database |
| `redis_data` | Redis AOF snapshots | Optional — cache is rebuildable |
| `ai_models` | Pre-downloaded InsightFace models (~1.2 GB) | Optional — rebuilt by image |
| `ai_data` | Registered face embeddings (faces.json) | **Yes** — user face data |
| `backend_logs` | Spring Boot log files | Optional |

### PostgreSQL backup

```bash
# Dump
docker compose -f docker-compose.prod.yml exec postgres \
  pg_dump -U $POSTGRES_USER $POSTGRES_DB > backup_$(date +%F).sql

# Restore
docker compose -f docker-compose.prod.yml exec -T postgres \
  psql -U $POSTGRES_USER $POSTGRES_DB < backup_2026-01-01.sql
```

---

## Health checks

Every service has a health check. Use them to monitor container health:

```bash
# All containers
docker inspect --format='{{.Name}}: {{.State.Health.Status}}' $(docker ps -q)

# Actuator detail
curl http://localhost/actuator/health?details | jq
```

---

## Troubleshooting

| Symptom | Fix |
|---|---|
| Backend won't start | Check `docker compose logs backend` — common: wrong `JWT_SECRET` length (< 32 chars) |
| 502 Bad Gateway | Backend not healthy yet — `docker compose ps` and wait for healthy state |
| Flyway migration error | Check `V2__Seed_Master_Data.sql` — if running `dev` profile, Flyway is disabled |
| AI service OOM | Reduce `ONNX_PROVIDERS` to `CPUExecutionProvider` and set `EMBED_ENGINE=fake` for testing |
| nginx connection refused | Port 80 already in use — stop Apache/IIS/another nginx first |
| TLS not working | Verify cert/key paths match the `ssl_certificate`/`ssl_certificate_key` in `nginx.conf` |

---

## Updating

```bash
docker compose -f docker-compose.prod.yml pull
docker compose -f docker-compose.prod.yml up -d --build
```

Database migrations run automatically on backend start via Flyway.
