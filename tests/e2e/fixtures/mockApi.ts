import { expect, type Page } from '@playwright/test'

/**
 * Shared network-level backend mock for E2E tests.
 *
 * The SEMS frontend talks to the Spring Boot backend at `http://localhost:8080`.
 * For deterministic E2E runs without a live backend, every request the app
 * makes is intercepted here and answered with the same JSON envelope the real
 * backend returns (`ApiResponse<T>` = `{ success, message, data }`).
 *
 * Call `mockBackend(page, { overrides })` in a `beforeEach`. Overrides let a
 * spec replace any handler by URL pattern.
 */

export interface MockBackendOptions {
  overrides?: Record<string, (route: import('@playwright/test').Route) => void>
  /** When true, the health probe returns 503 so the app falls back to demo-mode auth. */
  demoMode?: boolean
}

const ok = (body: unknown, status = 200) => ({
  status,
  contentType: 'application/json',
  body: JSON.stringify(body),
})

export const api = <T>(data: T, message = 'Success', success = true) => ({
  success,
  message,
  data,
})

// ---------------------------------------------------------------------------
// Sample data shared across specs
// ---------------------------------------------------------------------------
const today = () => new Date().toISOString().split('T')[0]
const futureDate = (daysAhead: number) => {
  const d = new Date()
  d.setDate(d.getDate() + daysAhead)
  return d.toISOString().split('T')[0]
}

export const sampleEmployees = [
  {
    id: 1,
    employeeCode: 'THDC0001',
    firstName: 'Rahul',
    lastName: 'Sharma',
    fullName: 'Rahul Sharma',
    email: 'rahul.sharma@thdc.co.in',
    phone: '+91 70000 00001',
    gender: 'MALE',
    departmentId: 1,
    departmentName: 'Corporate Planning',
    designationId: 1,
    designationName: 'Manager',
    dateOfJoining: '2021-04-01',
    status: 'ACTIVE',
    employmentType: 'PERMANENT',
  },
  {
    id: 2,
    employeeCode: 'THDC0002',
    firstName: 'Priya',
    lastName: 'Verma',
    fullName: 'Priya Verma',
    email: 'priya.verma@thdc.co.in',
    phone: '+91 70000 00002',
    gender: 'FEMALE',
    departmentId: 2,
    departmentName: 'Finance',
    designationId: 2,
    designationName: 'Accountant',
    dateOfJoining: '2022-07-15',
    status: 'ACTIVE',
    employmentType: 'PERMANENT',
  },
] as const

export const sampleDepartments = [
  { id: 1, departmentCode: 'CP', name: 'Corporate Planning', active: true, employeeCount: 10 },
  { id: 2, departmentCode: 'FIN', name: 'Finance', active: true, employeeCount: 25 },
]

export const sampleDesignations = [
  { id: 1, designationCode: 'MGR', name: 'Manager', active: true, isManagerial: true },
  { id: 2, designationCode: 'ACC', name: 'Accountant', active: true, isManagerial: false },
]

export const sampleAttendance = [
  {
    id: 101,
    employeeId: 1,
    employeeCode: 'THDC0001',
    employeeName: 'Rahul Sharma',
    departmentName: 'Corporate Planning',
    date: today(),
    checkInTime: '09:02:00',
    checkOutTime: '17:30:00',
    status: 'PRESENT',
    workingHours: 8.5,
    isLate: false,
  },
  {
    id: 102,
    employeeId: 2,
    employeeCode: 'THDC0002',
    employeeName: 'Priya Verma',
    departmentName: 'Finance',
    date: today(),
    checkInTime: '09:41:00',
    checkOutTime: '17:10:00',
    status: 'LATE',
    workingHours: 7.5,
    isLate: true,
    lateMinutes: 11,
  },
]

export const sampleLeaves = [
  {
    id: 501,
    employeeId: 1,
    employeeCode: 'THDC0001',
    employeeName: 'Rahul Sharma',
    departmentName: 'Corporate Planning',
    leaveType: 'CL',
    startDate: futureDate(3),
    endDate: futureDate(3),
    totalDays: 1,
    reason: 'Family function',
    status: 'PENDING',
  },
]

export const sampleLeaveBalances = [
  { leaveType: 'CL', leaveTypeName: 'Casual Leave', openingBalance: 12, credited: 0, used: 3, pending: 1, available: 9, carriedForward: 0, year: new Date().getFullYear() },
  { leaveType: 'EL', leaveTypeName: 'Earned Leave', openingBalance: 15, credited: 0, used: 5, pending: 0, available: 10, carriedForward: 0, year: new Date().getFullYear() },
  { leaveType: 'SL', leaveTypeName: 'Sick Leave', openingBalance: 10, credited: 0, used: 2, pending: 0, available: 8, carriedForward: 0, year: new Date().getFullYear() },
]

const paged = <T>(content: T[], totalElements = content.length) => ({
  content,
  pageNumber: 0,
  pageSize: 10,
  totalElements,
  totalPages: Math.max(1, Math.ceil(totalElements / 10)),
  first: true,
  last: true,
  empty: content.length === 0,
})

const adminUser = {
  id: 1,
  username: 'admin',
  email: 'admin@thdc.co.in',
  employeeId: null,
  firstName: 'System',
  lastName: 'Admin',
  roles: ['ADMIN', 'HR'],
}

// ---------------------------------------------------------------------------
// Default handlers
// ---------------------------------------------------------------------------
const defaultHandlers: Record<string, (route: import('@playwright/test').Route) => void> = {
  // Health probe used by the auth store to decide real vs demo mode.
  '**/actuator/health': (route) =>
    route.fulfill(ok({ status: 'UP' })),

  'POST **/api/v1/auth/login': (route) =>
    route.fulfill(
      ok({
        accessToken: 'e2e.access.token',
        refreshToken: 'e2e.refresh.token',
        tokenType: 'Bearer',
        expiresIn: 3600,
        user: adminUser,
      })
    ),

  // ---- Employees ----
  'GET **/api/v1/employees?*': (route) =>
    route.fulfill(ok(api(paged([...sampleEmployees] as any[])))),
  'GET **/api/v1/employees': (route) =>
    route.fulfill(ok(api(paged([...sampleEmployees] as any[])))),
  'GET **/api/v1/employees/managers': (route) =>
    route.fulfill(ok(api([...sampleEmployees] as any[]))),
  'GET **/api/v1/employees/exists/code/*': (route) => route.fulfill(ok(api(false))),
  'GET **/api/v1/employees/exists/email/*': (route) => route.fulfill(ok(api(false))),
  'POST **/api/v1/employees': (route) => {
    const body = route.request().postDataJSON()
    const employee = {
      id: 99,
      employeeCode: body?.employeeCode ?? 'THDC0099',
      firstName: body?.firstName ?? 'New',
      lastName: body?.lastName ?? 'Hire',
      fullName: `${body?.firstName ?? 'New'} ${body?.lastName ?? 'Hire'}`,
      email: body?.email ?? 'new.hire@thdc.co.in',
      gender: body?.gender ?? 'MALE',
      departmentId: body?.departmentId,
      designationId: body?.designationId,
      dateOfJoining: body?.dateOfJoining,
      status: 'ACTIVE',
      employmentType: body?.employmentType ?? 'PERMANENT',
    }
    return route.fulfill(ok(api({ employee, tempPassword: 'Temp@12345' })))
  },
  'GET **/api/v1/employees/1': (route) =>
    route.fulfill(ok(api(sampleEmployees[0]))),
  'GET **/api/v1/employees/2': (route) =>
    route.fulfill(ok(api(sampleEmployees[1]))),
  'PUT **/api/v1/employees/1': (route) => {
    const body = route.request().postDataJSON()
    return route.fulfill(ok(api({ ...sampleEmployees[0], ...body, fullName: `${body.firstName} ${body.lastName}` })))
  },
  'DELETE **/api/v1/employees/1': (route) => route.fulfill(ok(null, 'Employee deleted')),
  'PATCH **/api/v1/employees/1/status': (route) => route.fulfill(ok(null, 'Status updated')),
  'PATCH **/api/v1/employees/1/deactivate': (route) => route.fulfill(ok(null, 'Employee deactivated')),
  'PATCH **/api/v1/employees/1/reactivate': (route) => route.fulfill(ok(null, 'Employee reactivated')),

  // ---- Lookups ----
  'GET **/api/v1/departments?*': (route) =>
    route.fulfill(ok(api(paged([...sampleDepartments] as any[])))),
  'GET **/api/v1/departments': (route) =>
    route.fulfill(ok(api(paged([...sampleDepartments] as any[])))),
  'GET **/api/v1/designations?*': (route) =>
    route.fulfill(ok(api(paged([...sampleDesignations] as any[])))),
  'GET **/api/v1/designations': (route) =>
    route.fulfill(ok(api(paged([...sampleDesignations] as any[])))),

  // ---- Attendance ----
  'GET **/api/v1/attendance?*': (route) =>
    route.fulfill(ok(api(paged([...sampleAttendance] as any[])))),
  'POST **/attendance': (route) => {
    const body = route.request().postDataJSON()
    return route.fulfill(
      ok(
        api({
          id: 1000,
          employeeId: adminUser.employeeId ?? 1,
          employeeName: 'System Admin',
          date: today(),
          checkInTime: body?.checkInTime ?? body?.checkOutTime ?? null,
          checkOutTime: body?.checkOutTime ?? null,
          status: body?.status ?? 'PRESENT',
          isLate: false,
        })
      )
    )
  },
  'GET **/api/v1/attendance/my-summary?*': (route) =>
    route.fulfill(
      ok(
        api({
          totalDays: 22,
          presentDays: 20,
          absentDays: 0,
          lateDays: 1,
          halfDays: 0,
          leaveDays: 1,
          workFromHomeDays: 0,
          totalWorkingHours: 170,
          attendanceRate: 0.91,
        })
      )
    ),

  // ---- Leave ----
  'GET **/api/v1/leave/requests/team?*': (route) =>
    route.fulfill(ok(api(paged([...sampleLeaves] as any[])))),
  'GET **/api/v1/leave/requests/pending?*': (route) =>
    route.fulfill(ok(api(paged([...sampleLeaves] as any[])))),
  'GET **/api/v1/leave/requests/balance?*': (route) =>
    route.fulfill(ok(api([...sampleLeaveBalances] as any[]))),
  'GET **/api/v1/leave/requests/calendar?*': (route) => route.fulfill(ok(api([]))),
  'GET **/api/v1/leave/requests?*': (route) =>
    route.fulfill(ok(api(paged([...sampleLeaves] as any[])))),
  'POST **/api/v1/leave/requests': (route) => {
    const body = route.request().postDataJSON()
    return route.fulfill(
      ok(
        api({
          id: 999,
          employeeId: 1,
          employeeCode: 'THDC0001',
          employeeName: 'Rahul Sharma',
          leaveType: body?.leaveTypeId ?? 'CL',
          startDate: body?.startDate,
          endDate: body?.endDate,
          totalDays: 1,
          reason: body?.reason,
          status: 'PENDING',
        })
      )
    )
  },
  'PUT **/api/v1/leave/requests/501/approve': (route) => {
    const body = route.request().postDataJSON()
    return route.fulfill(
      ok(api({ ...sampleLeaves[0], status: 'APPROVED', approvalRemarks: body?.approvalRemarks }))
    )
  },
  'PUT **/api/v1/leave/requests/501/reject': (route) => {
    const body = route.request().postDataJSON()
    return route.fulfill(
      ok(api({ ...sampleLeaves[0], status: 'REJECTED', rejectionReason: body?.rejectionReason }))
    )
  },
  'PUT **/api/v1/leave/requests/501/cancel?*': (route) =>
    route.fulfill(ok(api({ ...sampleLeaves[0], status: 'CANCELLED' }))),

  // ---- Notifications / Dashboard ----
  'GET **/api/v1/notifications/unread-count': (route) => route.fulfill(ok(api({ count: 0 }))),
  'GET **/api/v1/notifications?*': (route) => route.fulfill(ok(api(paged([])))),
  'GET **/api/v1/dashboard/stats': (route) =>
    route.fulfill(ok(api({ totalEmployees: 120, activeEmployees: 112, presentToday: 98, absentToday: 8, onLeaveToday: 6, attendanceRate: 0.94, pendingApprovals: 4, newHiresThisMonth: 3, departmentsCount: 8, averageWorkingHours: 8.2 }))),
  'GET **/api/v1/dashboard/my-stats': (route) =>
    route.fulfill(ok(api({ totalLeaveBalance: 27, presentDays: 20, leaveDays: 1, lateDays: 1, pendingMyLeaves: 1, workingHoursThisMonth: 170, attendanceRate: 0.91 }))),
  'GET **/api/v1/dashboard/recent-activity': (route) => route.fulfill(ok(api([]))),
  'GET **/api/v1/dashboard/leave-analytics?*': (route) => route.fulfill(ok(api([]))),
}

/**
 * Install every default handler plus per-spec overrides onto the page.
 */
export async function mockBackend(page: Page, options: MockBackendOptions = {}): Promise<void> {
  const { overrides = {}, demoMode = false } = options
  const handlers: Record<string, (route: import('@playwright/test').Route) => void> = {
    ...defaultHandlers,
    ...overrides,
  }

  if (demoMode) {
    handlers['**/actuator/health'] = (route) =>
      route.fulfill({ status: 503, contentType: 'application/json', body: JSON.stringify({ status: 'DOWN' }) })
  }

  await page.route('**/actuator/health', (route) => handlers['**/actuator/health'](route))
  await page.route('**/api/**', (route) => {
    const url = new URL(route.request().url())
    const method = route.request().method()
    const pattern = `${method} ${url.pathname}${url.search}`

    // Exact match first (e.g. "POST /api/v1/employees"), then fall back to
    // glob patterns registered in the handler table.
    if (handlers[pattern]) return handlers[pattern](route)

    for (const [key, fn] of Object.entries(handlers)) {
      if (key.startsWith(method + ' ')) {
        const globPattern = key.slice(method.length + 1)
        if (matchGlob(globPattern, url.pathname + url.search)) return fn(route)
      }
    }

    // Unknown endpoint — answer with an empty 200 so the UI has something.
    return route.fulfill(ok(api(null, 'mocked')))
  })
}

/**
 * Minimal glob matcher supporting `**` and `*` (any run of chars).
 * A literal `?` matches itself — in the handler table it always denotes the
 * query-string separator (e.g. `GET **/api/v1/employees?*`), which keeps the
 * list endpoint distinct from `/employees/:id` and `/employees/managers`.
 */
function matchGlob(pattern: string, value: string): boolean {
  const regex = pattern
    .replace(/[.+^${}()|[\]\\]/g, '\\$&')
    .replace(/\?\*/g, '\\?[^]*')
    .replace(/\*\*/g, '.*')
    .replace(/\*/g, '[^]*')
  return new RegExp(`^${regex}$`).test(value)
}

/** Login helper: goes to the app, submits the login form, asserts dashboard. */
export async function loginAs(page: Page, username = 'admin', password = 'Admin@123'): Promise<void> {
  await page.goto('/login')
  await expect(page.getByRole('heading', { name: 'Welcome to SEMS' })).toBeVisible()
  await page.getByLabel('Username').fill(username)
  await page.getByLabel('Password').fill(password)
  await page.getByRole('button', { name: 'Sign in' }).click()
  await expect(page).toHaveURL(/\/dashboard/, { timeout: 15_000 })
  await expect(page.getByRole('heading', { name: 'Dashboard' })).toBeVisible()
}
