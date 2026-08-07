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

### Running with Docker

```bash
# Clone the repository
git clone https://github.com/thdc/sems.git
cd sems

# Start all services
docker-compose up -d

# View logs
docker-compose logs -f backend
```

### Running Locally

#### Backend
```bash
cd apps/backend

# Start PostgreSQL and Redis
docker-compose up -d postgres redis

# Run the application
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
│   │   ├── Dockerfile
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
│   │   ├── Dockerfile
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
├── .github/
│   └── workflows/               # GitHub Actions
│       ├── backend.yml
│       ├── frontend.yml
│       └── ai.yml
│
├── docker-compose.yml           # Docker Compose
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

### Backend
```env
# Database
DB_HOST=localhost
DB_PORT=5432
DB_NAME=sems_db
DB_USERNAME=sems_user
DB_PASSWORD=sems_password

# Redis
REDIS_HOST=localhost
REDIS_PORT=6379
REDIS_PASSWORD=

# JWT
JWT_SECRET=your-256-bit-secret-key

# Mail
MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_USERNAME=your-email@gmail.com
MAIL_PASSWORD=your-app-password
```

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
# Build production images
docker-compose -f docker-compose.prod.yml build

# Deploy to production
docker-compose -f docker-compose.prod.yml up -d
```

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
