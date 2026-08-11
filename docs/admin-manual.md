<title>Admin Manual — Smart Employee Management System</title>
> This guide is for **ADMIN**, **HR**, and **MANAGER** roles. All ADMIN/HR tasks require `POST /api/v1/admin/**` or `/api/v1/hr/**` access.

--- action/roles

## 1 System Dashboard

Navigate to **Dashboard** to view:
- Total employees (active/inactive breakdown)
- Today's attendance summary (present/absent/late counts)
- Pending leave requests awaiting your approval
- Recent system activity (last 20 actions from audit log)
- Notifications requiring attention

Click any metric card to drill down to the relevant module.

--- action/roles

## 2 Employee Management

### 2.1 Viewing the Employee List
Navigate to **Employees**. The table shows all employees with:
- Name, employee code, department, designation, status
- Filter by department, employment status, manager

### 2.2 Creating an Employee (Onboarding)
1. **Employees** → **Add Employee**
2. Fill in: first name, last name, email, phone, date of birth, date of joining
3. Select **Department** and **Designation**
4. Assign a **Manager** (optional for top-level)
5. Set **Employment Type**: Full Time / Part Time / Contract
6. Set initial **Salary** (optional)
7. Click **Create**
8. System auto-generates employee code (EMP-XXXXX) and creates a user account
9. Share the temporary credentials with the employee

### 2.3 Editing an Employee
1. **Employees** → click the employee's row → **Edit**
2. Update any field
3. Click **Save Changes**

### 2.4 Deactivating an Employee
1. **Employees** → click the employee → **More Actions** → **Deactivate**
2. Confirm — the employee's status changes to `TERMINATED`
3. Their user account is also deactivated (not deleted for audit)
4. Deactivated employees remain in the system for historical records

### 2.5 Document Management
- View any employee's uploaded documents (education certificates, ID proof, etc.)
- Download documents individually or as a ZIP
- Delete documents as needed

--- action/roles

## 3 Department Management

Navigate to **Departments** → CRUD operations:
- **Create**: name, code, parent department (for hierarchy), description
- **Edit**: update any field
- **Delete**: soft-delete (fails if employees are assigned)

Best practice: keep department names stable. Changing a department name cascades to all employees.

--- action/roles

## 4 Designation Management

Navigate to **Designations** → CRUD operations:
- **Create**: title, level (seniority rank), description
- Designation levels help drive org chart visualisations

--- action/roles

## 5 Leave Configuration

### 5.1 Managing Leave Types
Navigate to **Leave** → **Settings** → **Leave Types**:
- View existing types: CL (Casual Leave), PL (Privilege Leave), SL (Sick Leave), ML (Maternity Leave), PTL (Paternity Leave), CO (Compensatory Off)
- Add custom leave types: name, code, max days/year, accrual frequency (monthly/yearly/one-time), paid/unpaid

### 5.2 Managing Holidays
Navigate to **Leave** → **Settings** → **Holidays**:
- Add company-wide holidays: name, date, type (company-wide/regional/optional)
- Import holidays from CSV for bulk upload
- Mark recurring holidays (auto-repeats annually)

### 5.3 Leave Balance Management
Navigate to **Leave** → **Balances**:
- View all employees' leave balances by type and year
- Manually **credit additional days** (e.g., compensatory leave)
- **Deduct days** if over-credited
- All manual adjustments are logged in the audit trail

--- action/roles

## 6 Attendance Configuration

### 6.1 Managing Shifts
Navigate to **Attendance** → **Settings** → **Shifts**:
- Add/Edit shift: name, start time, end time, grace period (minutes)
- Assign shifts to employees individually or by department

### 6.2 Attendance Rules
Configure:
- **Late threshold** (minutes after shift start = late)
- **Early departure threshold** (minutes before shift end = early)
- **Working hours per day** (used for overtime calculation)
- **Weekend days** (Saturday/Sunday default, configurable)

### 6.3 Regularisation Requests
Navigate to **Attendance** → **Regularisations**:
- View pending regularisation requests from your team
- **Approve** or **Reject** with a comment
- Approved regularisations update the attendance record retroactively

--- action/roles

## 7 Role & Permission Management (ADMIN only)

Navigate to **Settings** → **Roles & Permissions**:

### 7.1 Roles
- View all system roles: SUPER_ADMIN, ADMIN, HR, MANAGER, EMPLOYEE
- Do NOT delete built-in roles
- Create custom roles if needed (e.g., AUDITOR, RECRUITER)
- Assign permissions to each role

### 7.2 Permissions
Each permission follows the format: `{resource}.{action}`
- `employees.create` — create employees
- `employees.read` — view employees
- `employees.update` — edit employees
- `leave.approve` — approve leave requests
- `reports.export` — export reports

### 7.3 Assigning Roles
1. Go to **Employees** → select employee → **Roles**
2. Assign one or more roles
3. Save — changes take effect on the employee's next login

--- action/roles

## 8 Audit Log Review

Navigate to **Reports** → **Audit Log**:

- Filter by: user, table name (e.g., `employees`, `leave_requests`), action type (CREATE/UPDATE/DELETE), date range
- Each entry shows: who, what, when, IP address, old and new values (JSON diff)
- Audit logs are immutable — cannot be edited or deleted

The audit log captures all write operations across all modules automatically.

--- action/roles

## 9 Notification Templates

Navigate to **Settings** → **Notifications** → **Templates**:

- View all notification templates (IN_APP, EMAIL, SMS)
- Each template has `subject` and `body` with placeholders: `{userName}`, `{date}`, `{leaveType}`, `{status}`, etc.
- Edit templates to change notification copy (e.g., to your company's preferred language)
- Templates cannot be deleted if in use

--- action/roles

## 10 Reports

Navigate to **Reports**:

| Report | Description | Access |
|---|---|---|
| Leave Summary | All leave taken within a date range | ADMIN, HR |
| Leave by Department | Aggregated leave per department | ADMIN, HR |
| Leave by Employee | Per-employee breakdown | ADMIN, HR |
| Attendance Analytics | Present/Absent/Late rates | ADMIN, HR, MANAGER |
| Department-wise Attendance | Attendance breakdown per department | ADMIN, HR |

All reports support **PDF** and **Excel** export.

--- action/roles

## 11 System Settings

Navigate to **Settings** → **System**:

- **Organisation Info**: company name, logo, address
- **Email Configuration**: SMTP server, sender email, sender name
- **SMS Configuration**: provider, API key (for SMS notifications)
- **Session Settings**: JWT expiry, max sessions per user
- **Data Retention**: audit log retention period (default 7 years)

--- action/roles

## 12 Security Best Practices

1. **Rotate JWT_SECRET** every 90 days in production
2. **Use strong CORS_ORIGINS** — never set to `*` in production
3. **Review audit logs weekly** for anomalous activity
4. **Do not share admin accounts** — each admin has their own login
5. **Password policy**: enforce minimum 8 characters, require numbers and special characters
6. **Disable unused roles/permissions** for employees who don't need them