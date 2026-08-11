<title>Developer Guide — Smart Employee Management System</title>

## 1 Getting Started

### Prerequisites
- JDK 21+ (`java -version`)
- Node.js 20+ (`node -v`)
- Python 3.11+ (`python --version`)
- Docker Desktop (for PostgreSQL + Redis)
- Git

### Quick Setup (without Docker)

```bash
# 1. Clone
git clone https://github.com/thdc/sems.git
cd sems

# 2. Start infrastructure
docker compose up -d postgres redis

# 3. Backend
cd apps/backend
./mvnw spring-boot:run

# 4. Frontend (new terminal)
cd apps/frontend
npm install
npm run dev

# 5. AI Service (new terminal)
cd apps/ai-service
python -m venv venv
source venv/bin/activate   # Windows: venv\Scripts\activate
pip install -r requirements.txt
uvicorn main:app --reload

# 6. Open http://localhost:5173
# Login: admin / Admin@123
```

## 2 Project Structure

```
sems/
├── apps/
│   ├── backend/             Java 21 + Spring Boot 3.3
│   │   └── src/main/java/com/thdc/sems/
│   │       ├── application/    Controllers + DTOs + Mappers
│   │       ├── domain/         Entities + Repositories
│   │       ├── infrastructure/  Security + Exception + Audit
│   │       └── config/         @Configuration classes
│   │   └── src/main/resources/
│   │       ├── application.yml
│   │       └── db/migration/   V1__...sql through V9__...sql
│   │
│   ├── frontend/            React 19 + TypeScript + Vite
│   │   └── src/
│   │       ├── components/     Reusable UI components
│   │       ├── pages/          Route-level pages
│   │       ├── services/       Axios API client
│   │       ├── stores/         Zustand state stores
│   │       └── types/          TypeScript interfaces
│   │
│   └── ai-service/          Python 3.11 + FastAPI
│       └── app/
│           ├── api/routes/     Endpoints
│           ├── services/       Business logic
│           └── utils/          Helpers
│
├── infrastructure/          Docker configs, nginx, postgres, redis
├── docs/                     Documentation
└── .github/workflows/        CI/CD pipelines
```

## 3 Backend Conventions (Java/Spring)

### 3.1 Layer Structure
```
application/          ← HTTP layer (controllers), inbound DTOs
domain/              ← Business logic (entities, repository interfaces)
infrastructure/      ← Outbound (DB, external APIs, security)
```

### 3.2 Controller Pattern
```java
@RestController
@RequestMapping("/api/v1/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;

    @GetMapping
    public ApiResponse<Page<EmployeeResponse>> getAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(employeeService.getAll(page, size));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','HR')")
    public ApiResponse<EmployeeResponse> create(
            @Valid @RequestBody EmployeeCreateRequest request) {
        return ApiResponse.success(employeeService.create(request), HttpStatus.CREATED);
    }
}
```

### 3.3 Service Pattern
```java
@Service
@Transactional
@RequiredArgsConstructor
public class EmployeeService {
    private final EmployeeRepository employeeRepository;
    private final EmployeeMapper employeeMapper;

    public EmployeeResponse create(EmployeeCreateRequest request) {
        Employee employee = employeeMapper.toEntity(request);
        employee.setEmployeeCode(generateEmployeeCode());
        return employeeMapper.toResponse(employeeRepository.save(employee));
    }
}
```

### 3.4 Entity Pattern
```java
@Entity
@Table(name = "employees")
@Getter @Setter @NoArgsConstructor @Builder
public class Employee {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String employeeCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;
}
```

### 3.5 Response Envelope
```java
// Always return ApiResponse<T>
return ApiResponse.success(data);
return ApiResponse.success(data, HttpStatus.CREATED);
return ApiResponse.error("EMPLOYEE_NOT_FOUND", "Employee not found", HttpStatus.NOT_FOUND);
```

### 3.6 Database Migrations
```bash
# Create new migration
./mvnw flyway:create -DmigrationVersion=V10 \
  -DmigrationDescription="Add_feature_X"

# Run migrations
./mvnw flyway:migrate

# Clean + re-migrate (DEV ONLY)
./mvnw flyway:clean flyway:migrate
```

## 4 Frontend Conventions (React/TypeScript)

### 4.1 Page Component Pattern
```typescript
// src/pages/employees/EmployeeListPage.tsx
export function EmployeeListPage() {
  const { data, isLoading, error } = useQuery({
    queryKey: ['employees'],
    queryFn: () => employeeApi.getAll(),
  })

  if (isLoading) return <Spinner />
  if (error) return <ErrorState error={error} />

  return (
    <div className="space-y-4">
      <DataTable columns={columns} data={data?.data?.content ?? []} />
    </div>
  )
}
```

### 4.2 API Service Pattern
```typescript
// src/services/api/employee.ts
export const employeeApi = {
  getAll: (params?: ListParams) =>
    api.get<PagedResponse<Employee>>('/employees', { params }),

  create: (data: EmployeeCreate) =>
    api.post<Employee>('/employees', data),

  update: (id: number, data: Partial<EmployeeCreate>) =>
    api.put<Employee>(`/employees/${id}`, data),
}
```

### 4.3 Form Pattern (react-hook-form + zod)
```typescript
const schema = z.object({
  firstName: z.string().min(2, 'Min 2 characters'),
  email: z.string().email('Invalid email'),
  departmentId: z.number().positive('Required'),
})

type FormData = z.infer<typeof schema>

export function CreateEmployeeForm() {
  const form = useForm<FormData>({ resolver: zodResolver(schema) })
  const { mutate, isPending } = useMutation({ mutationFn: employeeApi.create })

  function onSubmit(data: FormData) { mutate(data) }
  return <Form {...form} onSubmit={form.handleSubmit(onSubmit)} />
}
```

### 4.4 State Management (Zustand)
```typescript
// src/stores/authStore.ts
export const useAuthStore = create<AuthState>((set) => ({
  user: null,
  token: null,
  login: (user, token) => set({ user, token }),
  logout: () => set({ user: null, token: null }),
}))
```

## 5 AI Service Conventions (Python/FastAPI)

### 5.1 Route Pattern
```python
# app/api/routes/faces.py
from fastapi import APIRouter, Depends, HTTPException
from app.services.face_service import FaceService
from app.utils.auth import verify_backend_token

router = APIRouter(prefix="/faces", tags=["faces"])

@router.post("/enroll")
async def enroll_face(
    request: EnrollRequest,
    token: str = Depends(verify_backend_token),
    service: FaceService = Depends(),
):
    result = await service.enroll(request.employee_id, request.image)
    return {"profileId": result.id, "score": result.score}
```

### 5.2 Validation
All inputs validated with Pydantic schemas; images must be valid base64 PNG/JPEG ≤ 5 MB.

## 6 Git Workflow

```bash
# Create feature branch
git checkout -b feature/employee-onboarding

# Commit (conventional commits)
git commit -m "feat(employees): add onboarding workflow"
git commit -m "fix(leave): prevent overlapping leave requests"
git commit -m "test(attendance): add face verification test"
git commit -m "docs(api): document attendance endpoints"

# Push and create PR
git push -u origin feature/employee-onboarding
gh pr create --title "feat: employee onboarding" --body "..." 
```

Branch naming: `feature/`, `fix/`, `docs/`, `refactor/`, `test/`

## 7 Testing

### Backend
```bash
cd apps/backend
./mvnw test                    # Unit tests only
./mvnw test -Pintegration-test  # Integration tests (requires Docker)
./mvnw jacoco:report            # Coverage report → target/site/jacoco
```

### Frontend
```bash
cd apps/frontend
npm run lint                   # ESLint
npm run test                   # Vitest (interactive)
npm run test:run               # Vitest (CI mode)
npm run build                  # TypeScript check + Vite build
```

### AI Service
```bash
cd apps/ai-service
flake8 app/                    # Linting
pytest tests/                  # Unit tests
```

## 8 Useful Commands

```bash
# Backend: run specific test class
./mvnw test -Dtest=EmployeeServiceTest

# Backend: skip tests (faster rebuild)
./mvnw package -DskipTests

# Frontend: type check without building
npx tsc --noEmit

# Docker: full reset (destroys data!)
docker compose down -v && docker compose up -d

# Docker: rebuild backend only
docker compose build backend && docker compose up -d backend

# AI service: download ONNX model manually
python -c "from insightface.app import FaceAnalysis; FaceAnalysis(name='buffalo_l').prepare()"

# Database: open SQL shell
docker compose exec postgres psql -U sems_user -d sems_db

# Redis: flush all (DEV ONLY)
docker compose exec redis redis-cli -a "$REDIS_PASSWORD" FLUSHALL
```

## 9 Coding Standards

- **Java**: Google Java Style Guide; use Lombok (`@Getter`, `@Setter`, `@Builder`); never write getters/setters manually
- **TypeScript**: strict mode enabled; no `any`; prefer `interface` over `type` for objects
- **Python**: Black formatter + isort import sorting + flake8; type hints required on all function signatures
- **Commits**: Conventional Commits (`feat:`, `fix:`, `docs:`, `test:`, `chore:`)
- **No secrets in code**: all secrets via env vars or `.env` (gitignored)
- **No commented-out code**: delete dead code; use git history instead