<title>Deployment Guide — Smart Employee Management System</title>

## 1 Production Stack Overview

```
nginx:443 (TLS) ─────────────────────────────────────────────────────────┐
  └── /api/    → http://backend:8080          (Spring Boot)               │
  └── /faces/  → http://ai-service:8000      (FastAPI)                   │
  └── /        → mounted static/             (React build)               │
                                                                         │
   Services (Docker network "sems"):                                      │
  ┌─ backend       Java 21 / Spring Boot 3.3 (JAR)                        │
  ├─ ai-service   Python 3.11 / FastAPI / Uvicorn                        │
  ├─ postgres     PostgreSQL 16 + pgvector                                 │
  ├─ redis        Redis 7 (session + JWT blacklist + cache)              │
  └─ nginx        Reverse proxy + TLS + rate limiting                     │
```

## 2 Prerequisites

- **Server**: Ubuntu 22.04 LTS, 4+ vCPU, 16 GB RAM, 50 GB SSD
- **Docker Engine 24+** and **Docker Compose v2** installed
- **Domain name** pointed to server IP (optional; for TLS)
- **SSH access** to the server
- **GitHub CLI** authenticated (`gh auth login`) for CI/CD

## 3 Initial Server Setup

```bash
# Update system
sudo apt update && sudo apt upgrade -y

# Install Docker
curl -fsSL https://get.docker.com | sh
sudo usermod -aG docker $USER

# Install Docker Compose
sudo apt install docker-compose-v2

# Create app directory
sudo mkdir -p /opt/sems && sudo chown $USER /opt/sems
```

## 4 Environment Configuration

Copy `.env.example` to `/opt/sems/.env` and configure:

```bash
cp .env.example /opt/sems/.env
nano /opt/sems/.env   # fill in all values
```

### Critical Environment Variables

| Variable | Description | Example |
|---|---|---|
| `POSTGRES_PASSWORD` | DB root password | `S3cur3P@ssw0rd!` |
| `POSTGRES_DB` | Database name | `sems_db` |
| `REDIS_PASSWORD` | Cache auth | `R3d1sP@ss!` |
| `JWT_SECRET` | Token signing key (≥ 32 random bytes) | `openssl rand -base64 48` |
| `CORS_ORIGINS` | Frontend domain(s) | `https://sems.thdc.co.in` |
| `VITE_API_BASE_URL` | Frontend → API path | `/api/v1` |
| `BACKEND_URL` | AI → backend URL | `http://backend:8080` |
| `DOMAIN` | Your domain | `sems.thdc.co.in` |

### Generate JWT Secret
```bash
openssl rand -base64 48
```

## 5 TLS/SSL Setup

### Option A — Let's Encrypt (recommended)

```bash
sudo apt install -y certbot python3-certbot-nginx
sudo certbot --nginx -d sems.thdc.co.in
```

### Option B — Self-signed (dev/staging only)

```bash
openssl req -x509 -nodes -days 365 -newkey rsa:2048 \
  -keyout infrastructure/nginx/ssl/server.key \
  -out infrastructure/nginx/ssl/server.crt
```

Update nginx config to reference these files, then:
```bash
sudo cp infrastructure/nginx/ssl/server.crt /etc/ssl/certs/sems.crt
sudo cp infrastructure/nginx/ssl/server.key /etc/ssl/private/sems.key
```

## 6 Deployment Steps

### 6.1 Clone Repository
```bash
cd /opt/sems
git clone https://github.com/thdc/sems.git .
git checkout main
```

### 6.2 Build Docker Images (CI/CD)
Push to `main` triggers GitHub Actions → images pushed to `ghcr.io/thdc/sems-{service}`. On the server, pull latest:
```bash
cd /opt/sems
docker compose -f docker-compose.prod.yml pull
```

### 6.3 Start Services
```bash
# Build from Dockerfile (first time or after code changes)
docker compose -f docker-compose.prod.yml up -d --build

# Pull pre-built images only (faster updates)
docker compose -f docker-compose.prod.yml up -d
```

### 6.4 Verify Health
```bash
docker compose -f docker-compose.prod.yml ps
curl https://sems.thdc.co.in/_health   # should return 200
docker compose -f docker-compose.prod.yml logs --tail=20 backend
```

## 7 Database Setup

Flyway runs automatically on backend startup. Verify migrations:
```bash
docker compose -f docker-compose.prod.yml logs backend | grep "Successfully applied"
```

### Manual Migration (if needed)
```bash
docker compose -f docker-compose.prod.yml exec backend \
  java -cp app.jar org.flywaydb.core.Flyway migrate
```

### Connect to Postgres
```bash
docker compose -f docker-compose.prod.yml exec postgres psql \
  -U sems_user -d sems_db
```

## 8 Backup & Restore

### Backup
```bash
# Database
docker compose -f docker-compose.prod.yml exec postgres \
  pg_dump -U sems_user sems_db > backup_$(date +%Y%m%d_%H%M%S).sql

# File uploads (if any)
tar -czf uploads_backup_$(date +%Y%m%d).tar.gz /var/sems/uploads/
```

### Restore
```bash
docker compose -f docker-compose.prod.yml exec -T postgres \
  psql -U sems_user -d sems_db < backup_FILE.sql
```

### Automated Backups (cron)
```cron
# Daily DB backup at 2 AM
0 2 * * * docker exec sems_postgres_1 pg_dump -U sems_user sems_db > /backups/sems_$(date +\%Y\%m\%d).sql
```

## 9 Nginx Configuration

The production Nginx config (`infrastructure/nginx/nginx.nginx`) handles:
- TLS termination
- `/api/` → backend upstream
- `/faces/` → AI service upstream
- All other paths → React static build
- `/_health` → internal health check (no auth)
- Rate limiting by IP and by user
- Gzip compression on JSON/CSS/JS
- Client max body: 10 MB (document uploads)

To update:
```bash
docker cp infrastructure/nginx/nginx.nginx sems_nginx_1:/etc/nginx/conf.d/default.conf
docker compose -f docker-compose.prod.yml exec nginx nginx -s reload
```

## 10 Monitoring & Health Checks

| Endpoint | Purpose | Expected Response |
|---|---|---|
| `/_health` | Nginx + service reachability | `200 OK` |
| `http://localhost:8080/actuator/health` | Backend health | `{"status":"UP"}` |
| `http://localhost:8000/health/ready` | AI service ready | `{"status":"ok"}` |
| `http://localhost:5432` | PostgreSQL | (connection OK) |
| `http://localhost:6379` | Redis | `+PONG` |

Set up monitoring with:
```bash
# Watch all service logs
docker compose -f docker-compose.prod.yml logs -f

# Resource usage
docker stats
```

## 11 Troubleshooting

### Backend won't start
```bash
docker compose -f docker-compose.prod.yml logs backend
# Check POSTGRES_HOST, REDIS_HOST, JWT_SECRET in .env
```

### AI face service errors
```bash
docker compose -f docker-compose.prod.yml logs ai-service
# Verify INSIGHTFACE_MODEL_DIR has downloaded ONNX models
```

### Frontend returns 502
```bash
# Nginx can't reach backend — check backend is running
docker compose -f docker-compose.prod.yml ps
# Check nginx logs:
docker compose -f docker-compose.prod.yml logs nginx
```

### DB migration fails
```bash
# Check Flyway history
docker compose -f docker-compose.prod.yml exec backend \
  java -cp app.jar org.flywaydb.core.Flyway info
```

### Redis connection refused
```bash
# Ensure Redis password matches in .env
docker compose -f docker-compose.prod.yml logs redis
```

## 12 Upgrading

```bash
cd /opt/sems
git pull origin main
docker compose -f docker-compose.prod.yml pull
docker compose -f docker-compose.prod.yml up -d --build
# Flyway runs automatically on backend restart
```

## 13 Resource Tuning

| Service | Memory Limit | CPU |
|---|---|---|
| backend | 2 GB | 2 cores |
| ai-service | 2 GB | 1 core |
| postgres | 1 GB | 1 core |
| redis | 256 MB | 0.5 core |

Adjust in `docker-compose.prod.yml` `deploy.resources` section.

## 14 Disaster Recovery

1. **Database down**: Restore from latest backup; verify with `pg_restore --list`
2. **Volume lost**: Docker named volumes persist; never delete `sems_postgres_data` and `sems_redis_data`
3. **Complete rebuild**: `docker compose -f docker-compose.prod.yml down -v` (WARNING: deletes all data) then restore from backup