<title>Testing Guide — Smart Employee Management System</title>
> Quality Assurance strategy, test types, and test case inventory for SEMS.
> Run from project root: `cd apps/backend` (Java), `cd apps/frontend` (TypeScript), `cd apps/ai-service` (Python).
 
## 1 Testing Pyramid
```
       ┌──────────────┐
       │     E2E      │  ← Few; covers critical user journeys
       ├──────────────┤
       │ Integration  │  ← More; SpringBootTest with containers
       ├──────────────┤
       │    Unit      │  ← Many; fast, isolated, no I/O
       └──────────────┘
```
 
## 2 Backend — Unit Tests (JUnit 5 + Mockito)
 
### 2.1 Run
```bash
cd apps/backend
./mvnw test
```
### 2.2 Test Structure
```
src/test/java/com/thdc/sems/
  ├── application/controller/   ← Controller tests (mock service)
  ├── domain/leave/               ← Service + repository tests
  ├── domain/employee/            ← Service + repository tests
  └── infrastructure/security/    ← JWT filter, SecurityConfig tests
```
### 2.3 Controller Test Example
```java
@WebMvcTest(EmployeeController.class)
class EmployeeControllerTest {
  @Autowired MockMvc mvc;
  @MockBean EmployeeService employeeService;
  @Autowired ObjectMapper mapper;

  @Test
  void getAll_returnsPage() throws Exception {
    Page<EmployeeResponse> page = new PageImpl<>(List.of(Fixtures.employee()));
    when(employeeService.getAll(any(Pageable.class))).thenReturn(page);

    mvc.perform(get("/api/v1/employees")
          .header("Authorization", "Bearer " + jwt())
          .param("page", "0")
          .param("size", "10"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.success").value(true))
      .andExpect(jsonPath("$.data.content").isArray());
  }
}
```
### 2.4 Service Test Example
```java
@ExtendWith(MockitoExtension.class)
class LeaveServiceTest {
  @Mock LeaveRepository leaveRepository;
  @Mock LeaveBalanceService balanceService;
  @InjectMocks LeaveService leaveService;

  @Test
  void applyForLeave_deductsBalance() {
    when(leaveRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    when(balanceService.hasAvailableBalance(1L, 1L, 3)).thenReturn(true);

    LeaveRequest result = leaveService.applyForLeave(request(1L, 1L, 3));

    assertEquals(LeaveStatus.PENDING, result.getStatus());
    assertEquals(3, result.getTotalDays());
    verify(balanceService).reserveBalance(1L, 1L, 3);
  }
}
```
 
### 2.5 Key Test Packages
| Package | Coverage Target | Test Types |
|---|---|---|
| `application.controller` | 80% | MockMvc integration |
| `domain.*.service` | 90% | Unit (Mockito) |
| `domain.*.repository` | 70% | @DataJpaTest |
| `infrastructure.security` | 90% | @WithMockUser |
| `infrastructure.audit` | 85% | Unit |
 
## 3 Backend — Integration Tests
 
### 3.1 Run
```bash
cd apps/backend
./mvnw test -Pintegration-test
```
Requires Docker (automatically starts `postgres:16-alpine` + `redis:7-alpine` via testcontainers or GitHub Actions `services:`).
 
### 3.2 Test Profile
```yaml
# src/test/resources/application-integration.yml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/sems_test
    username: sems_test
    password: test123
  jpa:
    hibernate:
      ddl-auto: validate  # use Flyway migrations
  flyway:
    enabled: true
    locations: classpath:db/migration
```
 
### 3.3 Integration Test Example
```java
@SpringBootTest(webEnvironment = RANDOM_PORT)
@ActiveProfiles("integration")
@AutoConfigureTestDatabase(replace = NONE)
@Testcontainers
class EmployeeRepositoryIntegrationTest {
  @Container static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

  @Autowired EmployeeRepository repo;

  @Test
  void employeeCode_uniquelyGenerated() {
    Employee e1 = repo.save(Fixtures.employee("EMP-00001"));
    Employee e2 = repo.save(Fixtures.employee("EMP-00002"));
    assertNotNull(e1.getEmployeeCode());
    assertNotEquals(e1.getEmployeeCode(), e2.getEmployeeCode());
  }
}
```
 
### 3.4 Key Integration Scenarios
- **Full auth flow**: login → JWT → refresh → logout (uses real DB)
- **Leave approval chain**: submit → approve (level 1) → approve (level 2) → balance deducted
- **Face enrollment**: upload image → vector stored → retrieved → matched
- **Audit log written**: every write operation captured
- **Notification fired**: leave approved → notification created in DB
 
## 4 Frontend — Unit Tests (Vitest + Testing Library)
 
### 4.1 Run
```bash
cd apps/frontend
npm run test          # watch mode
npm run test:run      # CI mode (headless)
npm run lint          # ESLint
```
 
### 4.2 Component Test Example
```typescript
// src/pages/employees/__tests__/EmployeeListPage.test.tsx
import { render, screen, waitFor } from '@testing-library/react'
import { userEvent } from '@testing-library/user-event'
import { EmployeeListPage } from '../EmployeeListPage'

// Mock TanStack Query
const mockQuery = { data: { data: { content: [Fixtures.employeeDto()] } }, isLoading: false }
vi.mock('@tanstack/react-query', () => ({
  useQuery: () => mockQuery,
}))

test('renders employee name', async () => {
  render(<EmployeeListPage />)
  expect(screen.getByText('Rahul Kumar')).toBeInTheDocument()
})

test('navigates to create page on Add button click', async () => {
  const { history } = renderWithRouter(<EmployeeListPage />)
  await userEvent.click(screen.getByRole('button', { name: /add employee/i }))
  expect(history.location.pathname).toBe('/employees/new')
})
```
 
### 4.3 Form Validation Tests
```typescript
test('shows validation errors on empty submit', async () => {
  render(<EmployeeForm />)
  await userEvent.click(screen.getByRole('button', { name: /submit/i }))
  expect(screen.getByText('First name is required')).toBeInTheDocument()
  expect(screen.getByText('Email is required')).toBeInTheDocument()
})
```
 
### 4.4 API Error Handling Tests
```typescript
test('shows error toast on API failure', async () => {
  server.use(rest.get('/api/v1/employees', (req, res, ctx) => res(ctx.status(500))))
  render(<EmployeeListPage />)
  expect(await screen.findByText(/something went wrong/i)).toBeInTheDocument()
})
```
 
### 4.5 Test Coverage
```bash
npm run test:coverage   # outputs to coverage/
npx vitest --coverage   # threshold checks in vitest.config.ts
```
Coverage thresholds: statements 70%, branches 65%, functions 70%, lines 70%.
 
## 5 API Testing (REST)
 
### 5.1 Manual Testing
Use Swagger UI at `/api/swagger-ui.html` when backend is running, or `curl`:
```bash
# Login
TOKEN=$(curl -s -X POST http://localhost/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"Admin@123"}' | jq -r '.data.accessToken')

# Create employee
curl -X POST http://localhost/api/v1/employees \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"firstName":"Rahul","lastName":"Kumar","email":"rahul@thdc.co.in"}'

# Apply for leave
curl -X POST http://localhost/api/v1/leave/requests \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"leaveTypeId":1,"startDate":"2026-08-20","endDate":"2026-08-22","reason":"Personal"}'
```
 
### 5.2 Auth Negative Tests
| Scenario | Expected |
|---|---|
| Login with wrong password | 401 |
| Access with expired JWT | 401 |
| Access without Authorization header | 401 |
| ADMIN endpoint as EMPLOYEE | 403 |
| Create employee with duplicate email | 409 |
| POST with missing required fields | 400 + field errors |
 
## 6 Security Testing
| Test Case | Method | Expected |
|---|---|---|
| XSS in leave reason | `<script>alert(1)</script>` → create leave | Script in DB, NOT executed on render |
| SQL injection in search param | `' OR 1=1 --` in employee search | Returns 400 or sanitized result |
| JWT tampering | Modify payload or signature | 401 on next request |
| Role escalation | Change role in JWT payload | 403 on admin endpoints |
| Mass assignment | PUT employee with `"role": "ADMIN"` | Role not changed (server-side only) |
| File upload path traversal | Upload as `../../etc/passwd` | Rejected (file path sanitized) |
 
## 7 Performance Testing
| Scenario | Target | Tool |
|---|---|---|
| Login (single user) | < 200 ms | `ab -n 100 -c 1` |
| Employee list (1000 records, paged) | < 300 ms p95 | JMeter |
| Face verification | < 1 s | curl/wrk |
| Leave approval chain | < 500 ms end-to-end | JMeter |
| Concurrent attendance check-in (50 users) | < 5 s total | JMeter |
 
## 8 Test Case Inventory by Module
 
### Employee Management
| ID | Description | Priority |
|---|---|---|
| TC-EMP-01 | Create employee → code auto-generated | P0 |
| TC-EMP-02 | Duplicate email → 409 conflict | P0 |
| TC-EMP-03 | Soft-delete employee → user account deactivated | P0 |
| TC-EMP-04 | Filter by department → correct results | P1 |
| TC-EMP-05 | Upload document → size ≤ 10 MB | P1 |
| TC-EMP-06 | Upload document → invalid type rejected | P2 |
 
### Attendance
| ID | Description | Priority |
|---|---|---|
| TC-ATT-01 | Check-in → attendance record created | P0 |
| TC-ATT-02 | Check-in + check-out → hours computed | P0 |
| TC-ATT-03 | Check-in without face enrollment → 400 | P0 |
| TC-ATT-04 | Regularisation approved → attendance updated | P1 |
| TC-ATT-05 | Late arrival → status = LATE | P1 |
 
### Leave
| ID | Description | Priority |
|---|---|---|
| TC-LEV-01 | Apply leave → status PENDING, balance reserved | P0 |
| TC-LEV-02 | Manager approves → status APPROVED, balance debited | P0 |
| TC-LEV-03 | Insufficient balance → rejected | P0 |
| TC-LEV-04 | Overlapping leaves → conflict error | P0 |
| TC-LEV-05 | Cancel pending → balance released | P1 |
| TC-LEV-06 | Employee cannot approve own leave | P1 |
| TC-LEV-07 | Second-level manager approves → status APPROVED | P1 |
 
### Authentication
| ID | Description | Priority |
|---|---|---|
| TC-AUTH-01 | Valid login → JWT + refresh token | P0 |
| TC-AUTH-02 | Invalid password → 401 | P0 |
| TC-AUTH-03 | Refresh token → new access token | P0 |
| TC-AUTH-04 | Expired token → 401 + redirect to login | P0 |
| TC-AUTH-05 | Logout → refresh token invalidated | P1 |
| TC-AUTH-06 | Change password → old token invalidated | P0 |
 
### Notifications
| ID | Description | Priority |
|---|---|---|
| TC-NOT-01 | Leave approved → notification created | P0 |
| TC-NOT-02 | Mark as read → unread count decremented | P1 |
| TC-NOT-03 | Mark all read → all marked | P1 |
 
### Audit
| ID | Description | Priority |
|---|---|---|
| TC-AUD-01 | Create employee → audit log entry | P0 |
| TC-AUD-02 | Update leave → old + new values in audit | P0 |
| TC-AUD-03 | Delete employee → soft-delete logged | P0 |
 
## 9 CI/CD Test Gates (GitHub Actions)
```yaml
# All three services must pass before deployment
jobs:
  backend:    ./mvnw test      # unit tests; coverage ≥ 60%
  frontend:   npm run test:run # vitest headless; lint
  ai-service: pytest tests/    # flake8 + pytest
  deploy:    [requires: backend, frontend, ai-service] ✓
```
If any test job fails, deployment is blocked. Developers must fix tests before merging to `main`.