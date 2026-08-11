# Smart Employee Management System (SEMS)

Enterprise-grade Employee Management System for THDC India Limited.

## Overview

SEMS is a production-ready, full-stack employee management system featuring:
- Employee lifecycle management
- Attendance tracking with biometric & face recognition
- Leave management with approval workflow
- Role-based access control (RBAC)
- Comprehensive audit logging
- Real-time notifications

## Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                        Frontend (React)                      │
│                    http://localhost:5173                     │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                   API Gateway (Nginx)                        │
│                      http://localhost                        │
└─────────────────────────────────────────────────────────────┘
                              │
                ┌─────────────┼─────────────┐
                ▼             ▼             ▼
        ┌───────────┐  ┌───────────┐  ┌───────────┐
        │  Backend  │  │ AI Service│  │   Redis   │
        │  (Spring) │  │ (FastAPI) │  │   Cache   │
        │   :8080   │  │   :8000   │  │   :6379   │
        └───────────┘  └───────────┘  └───────────┘
                │                               │
                └───────────────┬───────────────┘
                                ▼
                        ┌───────────┐
                        │ PostgreSQL│
                        │   :5432   │
                        └───────────┘
```

## Technology Stack

### Backend
- **Java 21** - Latest LTS version
- **Spring Boot 3.3** - Application framework
- **Spring Security** - Authentication & authorization
- **Spring Data JPA** - Data persistence
- **PostgreSQL 16** - Primary database
- **Redis 7** - Caching & session management
- **Flyway** - Database migrations
- **JWT** - Token-based authentication
- **MapStruct** - Object mapping
- **Lombok** - Code generation

### Frontend
- **React 19** - UI framework
- **TypeScript** - Type-safe JavaScript
- **Vite** - Build tool
- **Tailwind CSS** - Styling
- **shadcn/ui** - Component library
- **TanStack Query** - Data fetching
- **React Hook Form** - Form handling
- **Zod** - Schema validation

### AI Service
- **Python 3.11** - Runtime
- **FastAPI** - API framework
- **InsightFace** - Face recognition
- **OpenCV** - Image processing
- **ONNX Runtime** - Model inference

## Quick Start

### Prerequisites
- Docker & Docker Compose
- JDK 21+
- Node.js 20+
- Python 3.11+

### Running with Docker (recommended)

```bash
# Clone the repository
git clone https://github.com/thdc/sems.git
cd sems

# Copy and configure environment variables (defaults work for local dev)
cp .env.example .env

# Start all services
docker compose up -d --build

# View logs
docker compose logs -f backend

# Check service health
docker compose ps
```

This starts PostgreSQL, Redis, Spring Boot backend, React frontend (Vite),
and the AI face-recognition service. The seed script creates a default
admin user — login with `admin` / `Admin@123`.

### Running services individually (without Docker)

#### Backend
```bash
cd apps/backend

# Start PostgreSQL and Redis via Docker
docker compose up -d postgres redis

# Run the application (requires JDK 21)
./mvnw spring-boot:run
```

#### Frontend
```bash
cd apps/frontend

# Install dependencies
npm install

# Run development server
npm run dev
```

#### AI Service
```bash
cd apps/ai-service

# Create virtual environment
python -m venv venv
source venv/bin/activate  # Linux/Mac
# or: .\venv\Scripts\activate  # Windows

# Install dependencies
pip install -r requirements.txt

# Run the service
uvicorn main:app --reload
```

## API Documentation

Once the backend is running, access the Swagger UI at:
- Swagger UI: http://localhost:8080/api/swagger-ui.html
- API Docs: http://localhost:8080/api/v3/api-docs

## Project Structure

```
sems/
├── apps/
│   ├── backend/                 # Spring Boot Backend
│   │   ├── src/
│   │   │   ├── main/
│   │   │   │   ├── java/com/thdc/sems/
│   │   │   │   │   ├── application/    # Application Layer
│   │   │   │   │   │   ├── controller/ # REST Controllers
│   │   │   │   │   │   ├── dto/        # Data Transfer Objects
│   │   │   │   │   │   └── mapper/     # MapStruct Mappers
│   │   │   │   │   ├── domain/         # Domain Layer
│   │   │   │   │   │   ├── employee/   # Employee Module
│   │   │   │   │   │   ├── attendance/ # Attendance Module
│   │   │   │   │   │   ├── leave/      # Leave Module
│   │   │   │   │   │   ├── notification/# Notification Module
│   │   │   │   │   │   ├── report/     # Report Module
│   │   │   │   │   │   ├── user/       # User Module
│   │   │   │   │   │   └── auth/       # Auth Module
│   │   │   │   │   └── infrastructure/ # Infrastructure Layer
│   │   │   │   │       ├── config/     # Configuration
│   │   │   │   │       ├── security/   # Security Components
│   │   │   │   │       ├── exception/  # Exception Handling
│   │   │   │   │       └── audit/      # Audit Logging
│   │   │   │   └── resources/
│   │   │   │       ├── db/migration/   # Flyway Migrations
│   │   │   │       └── application.yml # Configuration
│   │   │   └── test/                   # Tests
│   │   ├── Dockerfile                  # Prod (multi-stage)
│   │   ├── .dockerignore
│   │   └── pom.xml
│   │
│   ├── frontend/                # React Frontend
│   │   ├── src/
│   │   │   ├── components/      # Reusable Components
│   │   │   ├── pages/           # Page Components
│   │   │   ├── hooks/           # Custom Hooks
│   │   │   ├── services/        # API Services
│   │   │   ├── stores/          # State Management
│   │   │   ├── types/           # TypeScript Types
│   │   │   └── utils/           # Utility Functions
│   │   ├── Dockerfile           # Prod (multi-stage: node → nginx)
│   │   ├── Dockerfile.dev       # Dev (Vite dev server + HMR)
│   │   ├── nginx.conf           # SPA static-server config
│   │   ├── .dockerignore
│   │   └── package.json
│   │
│   └── ai-service/              # Python AI Service
│       ├── app/
│       │   ├── api/             # API Endpoints
│       │   ├── services/        # Business Logic
│       │   ├── models/          # ML Models
│       │   └── utils/           # Utilities
│       ├── Dockerfile
│       └── requirements.txt
│
├── infrastructure/
│   ├── nginx/
│   │   ├── nginx.conf           # API gateway (edge) config
│   │   └── ssl/                 # TLS certs (git-ignored)
│   ├── postgres/
│   │   └── init.sql             # Idempotent DB init script
│   └── redis/
│       └── redis.conf           # AOF + maxmemory + eviction
│
├── docs/
│   └── deployment/
│       └── DOCKER.md            # Full deployment guide
│
├── .github/
│   └── workflows/               # GitHub Actions
│       ├── backend.yml
│       ├── frontend.yml
│       └── ai.yml
│
├── .env.example                 # All deployment env vars (copy → .env)
├── docker-compose.yml           # Local development
├── docker-compose.prod.yml      # Production (nginx gateway, secrets required)
└── README.md
```

## Features

### Employee Management
- Employee onboarding and lifecycle management
- Document management
- Salary and compensation tracking
- Emergency contact management

### Attendance Tracking
- Biometric check-in/out
- Face recognition integration
- GPS location tracking
- Working hours calculation
- Late and early departure tracking

### Leave Management
- Leave application workflow
- Multi-level approval process
- Leave balance tracking
- Leave calendar view
- Leave type management (CL, PL, SL, etc.)

### Notifications
- In-app notifications
- Email notifications
- SMS notifications
- Push notifications
- Configurable notification preferences

### Reports
- Attendance reports
- Leave reports
- Employee reports
- Custom report generation
- Export to PDF/Excel

### Security
- JWT-based authentication
- Role-based access control (RBAC)
- Permission-based authorization
- Audit logging
- Session management

## Environment Variables

See [`.env.example`](.env.example) for the full reference. Copy it to `.env`
and fill in real values before starting Docker:

```bash
cp .env.example .env
```

Key variables:

| Variable | Purpose |
|---|---|
| `POSTGRES_PASSWORD` | Database password (required in prod) |
| `REDIS_PASSWORD` | Cache/session auth (required in prod) |
| `JWT_SECRET` | ≥ 32 random bytes for HS256 (`openssl rand -base64 48`) |
| `CORS_ORIGINS` | Public frontend origin(s) |
| `VITE_API_BASE_URL` | API path baked into frontend build (default `/api/v1`) |

## Testing

### Backend Tests
```bash
cd apps/backend

# Run unit tests
./mvnw test

# Run integration tests
./mvnw verify -Pintegration-test

# Generate coverage report
./mvnw jacoco:report
```

## Deployment

### Production Deployment
```bash
# 1. Configure secrets
cp .env.example .env
nano .env   # fill in all REQUIRED values

# 2. Build and start the full stack
docker compose -f docker-compose.prod.yml up -d --build

# 3. Verify all services are healthy
docker compose -f docker-compose.prod.yml ps

# 4. View logs
docker compose -f docker-compose.prod.yml logs -f
```

For TLS setup, data backups, resource tuning, and troubleshooting see
[docs/deployment/DOCKER.md](docs/deployment/DOCKER.md).

## Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

## License

Copyright © 2026 THDC India Limited. All rights reserved.

## Support

For support, email support@thdc.co.in or create an issue in the repository.
