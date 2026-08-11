<title>API Documentation — Smart Employee Management System</title>
> Base URL: `http://localhost/api/v1` (production via Nginx TLS). Swagger UI: `/api/swagger-ui.html`. API Docs: `/api/v3/api-docs`
> All responses follow the `ApiResponse<T>` envelope. Auth endpoints (`/auth/**`) require no authentication. All others require `Authorization: Bearer <access_token>`.

---

## Auth `/auth`
| Method | Path | Auth | Description |
|---|---|---|---|
| `POST` | `/auth/login` | — | Authenticate with username + password |
| `POST` | `/auth/refresh` | — | Exchange refresh token for new access token |
| `POST` | `/auth/logout` | JWT | Invalidate current refresh token |
| `POST` | `/auth/logout-all` | JWT | Invalidate all refresh tokens for user |
| `POST` | `/auth/forgot-password` | — | Send password-reset email |
| `POST` | `/auth/reset-password` | — | Reset password using token |
| `POST` | `/auth/change-password` | JWT | Change own password |

### POST /auth/login
**Request**
```json
{ "username": "admin", "password": "Admin@123" }
```
**Response 200**
```json
{
  "success": true,
  "data": {
    "accessToken": "eyJ...",
    "refreshToken": "eyJ...",
    "tokenType": "Bearer",
    "expiresIn": 900,
    "user": {
      "id": 1, "username": "admin", "email": "admin@thdc.co.in",
      "employeeId": 1, "employeeCode": "EMP-00001",
      "firstName": "System", "lastName": "Admin",
      "roles": ["ADMIN"], "permissions": ["*"]
    }
  }
}
```

### POST /auth/refresh
**Request** `{ "refreshToken": "eyJ..." }`
**Response 200** `{ "success": true, "data": { "accessToken": "eyJ...", "expiresIn": 900 } }`

### POST /auth/change-password
**Request** `{ "currentPassword": "...", "newPassword": "..." }`
**Response 200** `{ "success": true, "message": "Password changed successfully" }`

---

## Employees `/employees`
| Method | Path | Auth | Description |
|---|---|---|---|
| `GET` | `/employees` | JWT | List employees (paginated, filterable) |
| `POST` | `/employees` | ADMIN/HR | Create employee |
| `GET` | `/employees/{id}` | JWT | Get employee detail |
| `PUT` | `/employees/{id}` | ADMIN/HR | Update employee |
| `DELETE` | `/employees/{id}` | ADMIN | Soft-delete employee |
| `GET` | `/employees/exists` | ADMIN/HR | Check if email/employee code exists |
| `GET` | `/employees/search` | JWT | Search by name, email, code |
| `POST` | `/employees/{id}/documents` | JWT | Upload document |
| `GET` | `/employees/{id}/documents` | JWT | List documents |
| `GET` | `/employees/{id}/documents/{docId}/download` | JWT | Download document |
| `DELETE` | `/employees/{id}/documents/{docId}` | JWT | Delete document |

### GET /employees
**Query params** `page`, `size`, `sort`, `departmentId`, `status`, `managerId`, `search`
**Response 200**
```json
{
  "success": true,
  "data": {
    "content": [{ "id": 1, "employeeCode": "EMP-00001", "firstName": "Rahul", "lastName": "Kumar",
      "email": "rahul@thdc.co.in", "department": { "id": 1, "name": "Engineering" },
      "designation": { "id": 2, "title": "Senior Engineer" },
      "status": "ACTIVE", "joiningDate": "2024-01-15", "managerId": null }],
    "totalElements": 42, "totalPages": 5, "page": 0, "size": 10
  }
}
```

### POST /employees
**Request**
```json
{
  "firstName": "Rahul", "lastName": "Kumar", "email": "rahul@thdc.co.in",
  "phone": "+91-9876543210", "dateOfBirth": "1995-05-20",
  "dateOfJoining": "2024-01-15", "departmentId": 1, "designationId": 2,
  "managerId": null, "employmentType": "FULL_TIME", "salary": 850000
}
```
**Response 201** `{ "success": true, "data": { "id": 5, "employeeCode": "EMP-00005", ... } }`

### GET /employees/{id}
**Response 200** Full employee object including `userId`, `faceEnrolled`, `documentsCount`.

---

## Departments `/departments`
| Method | Path | Auth | Description |
|---|---|---|---|
| `GET` | `/departments` | JWT | List all departments |
| `POST` | `/departments` | ADMIN/HR | Create department |
| `GET` | `/departments/{id}` | JWT | Get department |
| `PUT` | `/departments/{id}` | ADMIN/HR | Update department |
| `DELETE` | `/departments/{id}` | ADMIN | Soft-delete department |
| `GET` | `/departments/exists` | ADMIN/HR | Check by name |

---

## Designations `/designations`
| Method | Path | Auth | Description |
|---|---|---|---|
| `GET` | `/designations` | JWT | List all designations |
| `POST` | `/designations` | ADMIN/HR | Create designation |
| `GET` | `/designations/{id}` | JWT | Get designation |
| `PUT` | `/designations/{id}` | ADMIN/HR | Update designation |
| `DELETE` | `/designations/{id}` | ADMIN | Soft-delete designation |
| `GET` | `/designations/exists` | ADMIN/HR | Check by title |

---

## Attendance `/attendance`
| Method | Path | Auth | Description |
|---|---|---|---|
| `POST` | `/attendance` | JWT | Record check-in or check-out |
| `GET` | `/attendance` | JWT | Get my attendance records |
| `GET` | `/attendance/summary` | JWT | Get attendance summary |
| `GET` | `/attendance/analytics` | MANAGER+ | Team analytics |
| `POST` | `/attendance/regularise` | JWT | Submit regularisation request |
| `GET` | `/attendance/regularisation` | MANAGER+ | List regularisation requests |
| `PUT` | `/attendance/regularise/{id}` | MANAGER+ | Approve/reject regularisation |

### POST /attendance
**Request** `{ "type": "CHECK_IN" | "CHECK_OUT", "image": "<base64>", "latitude": 30.73, "longitude": 76.85 }`
**Response 201** `{ "success": true, "data": { "id": 42, "type": "CHECK_IN", "timestamp": "2026-08-11T09:01:00Z", "status": "PRESENT" } }`

---

## Leave `/leave`
### Requests `/leave/requests`
| Method | Path | Auth | Description |
|---|---|---|---|
| `GET` | `/leave/requests` | JWT | List my leave requests |
| `POST` | `/leave/requests` | JWT | Apply for leave |
| `GET` | `/leave/requests/{id}` | JWT | Get request detail |
| `PUT` | `/leave/requests/{id}` | JWT | Update draft request |
| `DELETE` | `/leave/requests/{id}` | JWT | Cancel pending request |
| `GET` | `/leave/requests/team` | MANAGER+ | Team's leave requests |
| `GET` | `/leave/requests/pending` | MANAGER+ | Pending approvals for manager |
| `PUT` | `/leave/requests/{id}/approve` | MANAGER+ | Approve leave request |
| `PUT` | `/leave/requests/{id}/reject` | MANAGER+ | Reject leave request |
| `GET` | `/leave/balance` | JWT | Get my leave balances |
| `GET` | `/leave/calendar` | JWT | Get leave calendar |

### POST /leave/requests
**Request**
```json
{
  "leaveTypeId": 1, "startDate": "2026-08-20", "endDate": "2026-08-22",
  "reason": "Personal work", "halfDay": false
}
```
**Response 201** `{ "success": true, "data": { "id": 12, "status": "PENDING", "currentLevel": 1, ... } }`

### PUT /leave/requests/{id}/approve
**Request** `{ "comment": "Approved. Enjoy your leave." }`
**Response 200** `{ "success": true, "message": "Leave approved" }`

---

## Holidays `/holidays`
| Method | Path | Auth | Description |
|---|---|---|---|
| `GET` | `/holidays` | JWT | List holidays |
| `POST` | `/holidays` | ADMIN/HR | Create holiday |
| `GET` | `/holidays/{id}` | JWT | Get holiday |
| `PUT` | `/holidays/{id}` | ADMIN/HR | Update holiday |
| `DELETE` | `/holidays/{id}` | ADMIN/HR | Delete holiday |
| `GET` | `/holidays/all` | JWT | List all holidays for year |

---

## Notifications `/notifications`
| Method | Path | Auth | Description |
|---|---|---|---|
| `GET` | `/notifications` | JWT | List notifications |
| `GET` | `/notifications/unread-count` | JWT | Get unread count |
| `PUT` | `/notifications/{id}/read` | JWT | Mark as read |
| `PUT` | `/notifications/read-all` | JWT | Mark all as read |

---

## Roles `/roles`
| Method | Path | Auth | Description |
|---|---|---|---|
| `GET` | `/roles` | ADMIN | List all roles |
| `POST` | `/roles` | ADMIN | Create role |
| `GET` | `/roles/{id}` | ADMIN | Get role |
| `PUT` | `/roles/{id}` | ADMIN | Update role |
| `DELETE` | `/roles/{id}` | ADMIN | Delete role |
| `GET` | `/roles/name/{name}` | ADMIN | Get role by name |

---

## Permissions `/permissions`
| Method | Path | Auth | Description |
|---|---|---|---|
| `GET` | `/permissions` | ADMIN | List all permissions |
| `GET` | `/permissions/{name}` | ADMIN | Get permission by name |

---

## Dashboard `/dashboard`
| Method | Path | Auth | Description |
|---|---|---|---|
| `GET` | `/dashboard/stats` | ADMIN/HR | System-wide statistics |
| `GET` | `/dashboard/manager/stats` | MANAGER+ | Team stats |
| `GET` | `/dashboard/my/stats` | JWT | My personal stats |
| `GET` | `/dashboard/recent-activity` | ADMIN/HR | Recent activity feed |
| `GET` | `/dashboard/leave-analytics` | MANAGER+ | Leave analytics |

---

## Reports `/reports`
| Method | Path | Auth | Description |
|---|---|---|---|
| `GET` | `/reports/leave/summary` | ADMIN/HR | Leave summary report |
| `GET` | `/reports/leave/by-department` | ADMIN/HR | Leave by department |
| `GET` | `/reports/leave/by-employee` | ADMIN/HR | Leave by employee |

### GET /reports/leave/summary
**Query params** `startDate`, `endDate`, `employeeId` (optional)
**Response 200** `{ "success": true, "data": { "leaves": [...], "totalDays": 45, "summary": {...} } }`

---

## AI Service — Face Recognition
> Base URL: `http://localhost/faces` (production via Nginx). Validates JWT via backend before processing.

### Face Routes
| Method | Path | Description |
|---|---|---|
| `POST` | `/faces/detect` | Detect face bounding box in image |
| `POST` | `/faces/align` | Align face to standard pose |
| `POST` | `/faces/embed` | Extract 512-dim embedding |
| `POST` | `/faces/match` | Match embedding against enrolled profiles |
| `POST` | `/faces/register` | Enroll new face profile |
| `POST` | `/faces/enroll` | Combined detect+embed+register |
| `GET` | `/faces/list` | List enrolled profiles |
| `GET` | `/faces/{id}` | Get profile by ID |
| `POST` | `/faces/{id}/verify` | Verify identity against profile |
| `DELETE` | `/faces/{id}` | Delete profile |

### POST /faces/enroll
**Request** `{ "image": "<base64>", "employeeId": 1 }`
**Response 200** `{ "profileId": "uuid", "score": 0.98, "embedding": [...512 floats] }`

### POST /attendance/verify
**Request** `{ "image": "<base64>", "liveness": "<blink_sequence>" }`
**Response 200** `{ "verified": true, "profileId": "uuid", "employeeId": 1, "employeeCode": "EMP-00001", "score": 0.87 }`

### Health Routes
| Method | Path | Description |
|---|---|---|
| `GET` | `/health/live` | Liveness probe |
| `GET` | `/health/ready` | Readiness probe (checks ONNX model loaded) |

---

## Common Error Responses
| HTTP | Code | Meaning |
|---|---|---|
| 400 | `BAD_REQUEST` | Validation failure |
| 401 | `UNAUTHORIZED` | Missing or invalid token |
| 403 | `FORBIDDEN` | Insufficient role/permission |
| 404 | `NOT_FOUND` | Resource not found |
| 409 | `CONFLICT` | Duplicate (email, code, etc.) |
| 500 | `INTERNAL_ERROR` | Server error |

---

## Rate Limiting (Production)
- Auth endpoints: 10 req/min per IP
- API read endpoints: 100 req/min per user
- Write endpoints: 30 req/min per user
- Face routes: 20 req/min per user