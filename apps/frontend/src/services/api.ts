import {
  type AuthResponse,
  type LoginRequest,
  type ApiResponse,
  type PagedResponse,
  type Employee,
  type EmployeeCreateRequest,
  type EmployeeCreateResponse,
  type EmployeeFilters,
  type Department,
  type DepartmentCreateRequest,
  type Designation,
  type DesignationCreateRequest,
  type Document,
  type StatusChangeRequest,
  type LeaveRequest as LeaveRequestType,
  type LeaveRequestCreateRequest,
  type LeaveActionRequest,
  type LeaveBalance,
  type LeaveCalendarDay,
  type LeaveFilters,
  type Holiday,
  type HolidayCreateRequest,
  type Notification,
  type LeaveSummaryReport,
  type DashboardStats,
  type ManagerDashboardStats,
  type MyDashboardStats,
  type DashboardActivityItem,
  type AttendanceAnalytics,
  type AttendanceSummary,
  type AttendanceRecord,
  type AttendanceCreateRequest,
  type LeaveAnalytics,
  type Role,
  type RoleCreateRequest,
  type RoleUpdateRequest,
  type Permission,
  type FaceStatusResponse,
  type FaceVerifyResponse,
} from '@/types'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1'

// ============================================
// Token Management
// ============================================
const TokenManager = {
  getAccessToken: (): string | null => localStorage.getItem('accessToken'),
  getRefreshToken: (): string | null => localStorage.getItem('refreshToken'),
  setTokens: (accessToken: string, refreshToken: string): void => {
    localStorage.setItem('accessToken', accessToken)
    localStorage.setItem('refreshToken', refreshToken)
  },
  clearTokens: (): void => {
    localStorage.removeItem('accessToken')
    localStorage.removeItem('refreshToken')
  },
  isAuthenticated: (): boolean => {
    const token = localStorage.getItem('accessToken')
    if (!token) return false
    try {
      const payload = JSON.parse(atob(token.split('.')[1]))
      return payload.exp * 1000 > Date.now()
    } catch {
      return false
    }
  }
}

// ============================================
// Helper: build query string from optional params
// ============================================
function qs(params: Record<string, string | number | boolean | null | undefined>): string {
  const entries = Object.entries(params).filter(
    ([, v]) => v !== null && v !== undefined && v !== ''
  )
  return entries.length ? '?' + new URLSearchParams(
    entries.map(([k, v]) => [k, String(v)])
  ).toString() : ''
}

// ============================================
// API Client
// ============================================
class ApiClient {
  private baseUrl: string

  constructor(baseUrl: string) {
    this.baseUrl = baseUrl
  }

  private async request<T>(
    endpoint: string,
    options: RequestInit = {}
  ): Promise<ApiResponse<T>> {
    const url = `${this.baseUrl}${endpoint}`

    const headers: Record<string, string> = {
      ...options.headers as Record<string, string>
    }

    // Don't set Content-Type for multipart — browser sets boundary automatically
    if (!options.body || options.body instanceof FormData) {
      // multipart: let browser set Content-Type with boundary
    } else {
      headers['Content-Type'] = 'application/json'
    }

    const token = TokenManager.getAccessToken()
    if (token) {
      headers['Authorization'] = `Bearer ${token}`
    }

    const response = await fetch(url, { ...options, headers })

    if (!response.ok) {
      const errorData = await response.json().catch(() => ({}))

      // Handle 401 Unauthorized - token expired
      if (response.status === 401 && TokenManager.getRefreshToken()) {
        const refreshed = await this.refreshToken()
        if (refreshed) {
          return this.request<T>(endpoint, options)
        }
      }

      throw {
        status: response.status,
        message: errorData.message || 'Request failed',
        errorCode: errorData.errorCode || 'UNKNOWN_ERROR',
        validationErrors: errorData.validationErrors
      }
    }

    return response.json()
  }

  private async refreshToken(): Promise<boolean> {
    const refreshToken = TokenManager.getRefreshToken()
    if (!refreshToken) return false

    try {
      const response = await fetch(`${this.baseUrl}/auth/refresh?refreshToken=${refreshToken}`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' }
      })

      if (response.ok) {
        const data = await response.json()
        TokenManager.setTokens(data.data.accessToken, data.data.refreshToken)
        return true
      } else {
        TokenManager.clearTokens()
        return false
      }
    } catch {
      TokenManager.clearTokens()
      return false
    }
  }

  // ============================================
  // Auth endpoints
  // ============================================
  async login(credentials: LoginRequest): Promise<ApiResponse<AuthResponse>> {
    const response = await fetch(`${this.baseUrl}/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(credentials)
    })

    if (!response.ok) {
      const errorData = await response.json().catch(() => ({}))
      throw {
        status: response.status,
        message: errorData.message || 'Login failed'
      }
    }

    const data = await response.json()
    TokenManager.setTokens(data.data.accessToken, data.data.refreshToken)
    return data
  }

  async logout(): Promise<void> {
    TokenManager.clearTokens()
  }

  async forgotPassword(email: string): Promise<ApiResponse<void>> {
    const response = await fetch(`${this.baseUrl}/auth/forgot-password`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email })
    })

    if (!response.ok) {
      const errorData = await response.json().catch(() => ({}))
      throw {
        status: response.status,
        message: errorData.message || 'Failed to send reset link'
      }
    }

    return response.json()
  }

  async resetPassword(token: string, newPassword: string): Promise<ApiResponse<void>> {
    const response = await fetch(`${this.baseUrl}/auth/reset-password`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ token, newPassword })
    })

    if (!response.ok) {
      const errorData = await response.json().catch(() => ({}))
      throw {
        status: response.status,
        message: errorData.message || 'Password reset failed'
      }
    }

    return response.json()
  }

  async changePassword(currentPassword: string, newPassword: string): Promise<ApiResponse<void>> {
    return this.request('/auth/change-password', {
      method: 'POST',
      body: JSON.stringify({ currentPassword, newPassword })
    })
  }

  // ============================================
  // Employee endpoints
  // ============================================

  /**
   * Fetch employees with optional combined filters.
   * When no filters are provided, returns the full paginated list.
   */
  async getEmployees(filters: EmployeeFilters = {}): Promise<ApiResponse<PagedResponse<Employee>>> {
    const params = qs({
      page: filters.page ?? 0,
      size: filters.size ?? 20,
      sortBy: filters.sortBy ?? 'id',
      sortDir: filters.sortDir ?? 'asc',
      search: filters.search,
      departmentId: filters.departmentId,
      designationId: filters.designationId,
      status: filters.status,
      employmentType: filters.employmentType,
      managerId: filters.managerId,
    })
    return this.request(`/employees${params}`)
  }

  async getEmployee(id: number): Promise<ApiResponse<Employee>> {
    return this.request(`/employees/${id}`)
  }

  async createEmployee(data: EmployeeCreateRequest): Promise<ApiResponse<EmployeeCreateResponse>> {
    return this.request('/employees', {
      method: 'POST',
      body: JSON.stringify(data)
    })
  }

  async updateEmployee(id: number, data: EmployeeCreateRequest): Promise<ApiResponse<Employee>> {
    return this.request(`/employees/${id}`, {
      method: 'PUT',
      body: JSON.stringify(data)
    })
  }

  async deleteEmployee(id: number): Promise<ApiResponse<void>> {
    return this.request(`/employees/${id}`, {
      method: 'DELETE'
    })
  }

  async searchEmployees(term: string, page = 0, size = 20): Promise<ApiResponse<PagedResponse<Employee>>> {
    return this.request(`/employees/search${qs({ searchTerm: term, page, size })}`)
  }

  async updateEmployeeStatus(id: number, request: StatusChangeRequest): Promise<ApiResponse<void>> {
    return this.request(`/employees/${id}/status`, {
      method: 'PATCH',
      body: JSON.stringify(request)
    })
  }

  async deactivateEmployee(id: number): Promise<ApiResponse<void>> {
    return this.request(`/employees/${id}/deactivate`, { method: 'PATCH' })
  }

  async reactivateEmployee(id: number): Promise<ApiResponse<void>> {
    return this.request(`/employees/${id}/reactivate`, { method: 'PATCH' })
  }

  async getManagers(): Promise<ApiResponse<Employee[]>> {
    return this.request('/employees/managers')
  }

  async checkEmployeeCodeExists(code: string): Promise<ApiResponse<boolean>> {
    return this.request(`/employees/exists/code/${encodeURIComponent(code)}`)
  }

  async checkEmailExists(email: string): Promise<ApiResponse<boolean>> {
    return this.request(`/employees/exists/email/${encodeURIComponent(email)}`)
  }

  // ============================================
  // Employee Document endpoints
  // ============================================

  async getDocuments(employeeId: number): Promise<ApiResponse<Document[]>> {
    return this.request(`/employees/${employeeId}/documents`)
  }

  async uploadDocument(
    employeeId: number,
    file: File,
    documentType: string,
    documentName?: string,
    description?: string
  ): Promise<ApiResponse<Document>> {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('documentType', documentType)
    if (documentName) formData.append('documentName', documentName)
    if (description) formData.append('description', description)

    return this.request(`/employees/${employeeId}/documents`, {
      method: 'POST',
      body: formData,
      headers: {
        // Content-Type is intentionally omitted — browser sets it with boundary
      } as Record<string, string>
    })
  }

  async deleteDocument(employeeId: number, documentId: number): Promise<ApiResponse<void>> {
    return this.request(`/employees/${employeeId}/documents/${documentId}`, {
      method: 'DELETE'
    })
  }

  /**
   * Returns a direct download URL for a document.
   * The caller can use this in an <a> href or fetch() for blob download.
   */
  getDownloadUrl(employeeId: number, documentId: number): string {
    const token = TokenManager.getAccessToken()
    return `${this.baseUrl}/employees/${employeeId}/documents/${documentId}/download${token ? `?token=${token}` : ''}`
  }

  // ============================================
  // Face Recognition endpoints
  // ============================================
  async getFaceStatus(employeeId: number): Promise<ApiResponse<FaceStatusResponse>> {
    return this.request(`/face/${employeeId}`)
  }

  async enrollFace(employeeId: number, file: File, registrationSource?: string): Promise<ApiResponse<FaceStatusResponse>> {
    const formData = new FormData()
    formData.append('file', file)
    if (registrationSource) formData.append('registrationSource', registrationSource)

    return this.request(`/face/enroll/${employeeId}`, {
      method: 'POST',
      body: formData,
      headers: {
        // Content-Type is intentionally omitted — browser sets it with boundary
      } as Record<string, string>
    })
  }

  async deleteFace(employeeId: number): Promise<ApiResponse<void>> {
    return this.request(`/face/${employeeId}`, {
      method: 'DELETE'
    })
  }

  async matchFace(file: File, threshold?: number): Promise<ApiResponse<FaceVerifyResponse>> {
    const formData = new FormData()
    formData.append('file', file)
    if (threshold != null) formData.append('threshold', String(threshold))

    return this.request('/face/match', {
      method: 'POST',
      body: formData,
      headers: {
        // Content-Type is intentionally omitted — browser sets it with boundary
      } as Record<string, string>
    })
  }

  // ============================================
  // Attendance endpoints
  // ============================================
  async getAttendance(
    page = 0,
    size = 20,
    date?: string,
    status?: string
  ): Promise<ApiResponse<PagedResponse<AttendanceRecord>>> {
    return this.request(`/attendance${qs({
      page,
      size,
      date: date || undefined,
      status: status || undefined,
    })}`)
  }

  async markAttendance(data: AttendanceCreateRequest): Promise<ApiResponse<AttendanceRecord>> {
    return this.request('/attendance', {
      method: 'POST',
      body: JSON.stringify(data)
    })
  }

  async getAttendanceMySummary(from?: string, to?: string): Promise<ApiResponse<AttendanceSummary>> {
    return this.request(`/attendance/my-summary${qs({ from, to })}`)
  }

  async getAttendanceAnalytics(from?: string, to?: string): Promise<ApiResponse<AttendanceAnalytics>> {
    return this.request(`/attendance/analytics${qs({ from, to })}`)
  }

  // ============================================
  // Leave endpoints
  // ============================================
  async getMyLeaves(filters: LeaveFilters = {}): Promise<ApiResponse<PagedResponse<LeaveRequestType>>> {
    return this.request(`/leave/requests${qs({
      page: filters.page ?? 0,
      size: filters.size ?? 20,
      sortBy: filters.sortBy ?? 'createdAt',
      sortDir: filters.sortDir ?? 'desc',
    })}`)
  }

  async getTeamLeaves(filters: LeaveFilters = {}): Promise<ApiResponse<PagedResponse<LeaveRequestType>>> {
    return this.request(`/leave/requests/team${qs({
      page: filters.page ?? 0,
      size: filters.size ?? 20,
      sortBy: filters.sortBy ?? 'createdAt',
      sortDir: filters.sortDir ?? 'desc',
    })}`)
  }

  async getPendingApprovals(filters: LeaveFilters = {}): Promise<ApiResponse<PagedResponse<LeaveRequestType>>> {
    return this.request(`/leave/requests/pending${qs({
      page: filters.page ?? 0,
      size: filters.size ?? 20,
      sortBy: filters.sortBy ?? 'createdAt',
      sortDir: filters.sortDir ?? 'desc',
    })}`)
  }

  async applyLeave(data: LeaveRequestCreateRequest): Promise<ApiResponse<LeaveRequestType>> {
    return this.request('/leave/requests', {
      method: 'POST',
      body: JSON.stringify(data)
    })
  }

  async approveLeaveRequest(id: number, data: LeaveActionRequest): Promise<ApiResponse<LeaveRequestType>> {
    return this.request(`/leave/requests/${id}/approve`, {
      method: 'PUT',
      body: JSON.stringify(data)
    })
  }

  async rejectLeaveRequest(id: number, data: LeaveActionRequest): Promise<ApiResponse<LeaveRequestType>> {
    return this.request(`/leave/requests/${id}/reject`, {
      method: 'PUT',
      body: JSON.stringify(data)
    })
  }

  async cancelLeaveRequest(id: number, reason?: string): Promise<ApiResponse<LeaveRequestType>> {
    const params = reason ? qs({ reason }) : ''
    return this.request(`/leave/requests/${id}/cancel${params}`, {
      method: 'PUT',
    })
  }

  async getLeaveBalance(year?: number): Promise<ApiResponse<LeaveBalance[]>> {
    return this.request(`/leave/requests/balance${qs({ year })}`)
  }

  async getLeaveCalendar(month?: number, year?: number): Promise<ApiResponse<LeaveCalendarDay[]>> {
    return this.request(`/leave/requests/calendar${qs({ month, year })}`)
  }

  // ============================================
  // Department endpoints
  // ============================================
  async getDepartments(params: { search?: string; page?: number; size?: number } = {}): Promise<ApiResponse<PagedResponse<Department>>> {
    return this.request(`/departments${qs({
      search: params.search,
      page: params.page ?? 0,
      size: params.size ?? 100,
      sortBy: 'name',
      sortDir: 'asc',
    })}`)
  }

  async getDepartment(id: number): Promise<ApiResponse<Department>> {
    return this.request(`/departments/${id}`)
  }

  async createDepartment(data: DepartmentCreateRequest): Promise<ApiResponse<Department>> {
    return this.request('/departments', {
      method: 'POST',
      body: JSON.stringify(data)
    })
  }

  async updateDepartment(id: number, data: DepartmentCreateRequest): Promise<ApiResponse<Department>> {
    return this.request(`/departments/${id}`, {
      method: 'PUT',
      body: JSON.stringify(data)
    })
  }

  async deleteDepartment(id: number): Promise<ApiResponse<void>> {
    return this.request(`/departments/${id}`, {
      method: 'DELETE'
    })
  }

  async checkDepartmentCodeExists(code: string): Promise<ApiResponse<boolean>> {
    return this.request(`/departments/exists/code/${encodeURIComponent(code)}`)
  }

  // ============================================
  // Designation endpoints
  // ============================================
  async getDesignations(params: { search?: string; page?: number; size?: number } = {}): Promise<ApiResponse<PagedResponse<Designation>>> {
    return this.request(`/designations${qs({
      search: params.search,
      page: params.page ?? 0,
      size: params.size ?? 100,
      sortBy: 'name',
      sortDir: 'asc',
    })}`)
  }

  async getDesignation(id: number): Promise<ApiResponse<Designation>> {
    return this.request(`/designations/${id}`)
  }

  async createDesignation(data: DesignationCreateRequest): Promise<ApiResponse<Designation>> {
    return this.request('/designations', {
      method: 'POST',
      body: JSON.stringify(data)
    })
  }

  async updateDesignation(id: number, data: DesignationCreateRequest): Promise<ApiResponse<Designation>> {
    return this.request(`/designations/${id}`, {
      method: 'PUT',
      body: JSON.stringify(data)
    })
  }

  async deleteDesignation(id: number): Promise<ApiResponse<void>> {
    return this.request(`/designations/${id}`, {
      method: 'DELETE'
    })
  }

  async checkDesignationCodeExists(code: string): Promise<ApiResponse<boolean>> {
    return this.request(`/designations/exists/code/${encodeURIComponent(code)}`)
  }

  // ============================================
  // Holiday endpoints
  // ============================================
  async getHolidays(year?: number): Promise<ApiResponse<Holiday[]>> {
    return this.request(`/holidays${qs({ year })}`)
  }

  async getAllHolidays(): Promise<ApiResponse<Holiday[]>> {
    return this.request('/holidays/all')
  }

  async getHoliday(id: number): Promise<ApiResponse<Holiday>> {
    return this.request(`/holidays/${id}`)
  }

  async createHoliday(data: HolidayCreateRequest): Promise<ApiResponse<Holiday>> {
    return this.request('/holidays', {
      method: 'POST',
      body: JSON.stringify(data),
    })
  }

  async updateHoliday(id: number, data: HolidayCreateRequest): Promise<ApiResponse<Holiday>> {
    return this.request(`/holidays/${id}`, {
      method: 'PUT',
      body: JSON.stringify(data),
    })
  }

  async deleteHoliday(id: number): Promise<ApiResponse<void>> {
    return this.request(`/holidays/${id}`, { method: 'DELETE' })
  }

  // ============================================
  // Notification endpoints
  // ============================================
  async getNotifications(page = 0, size = 20): Promise<ApiResponse<PagedResponse<Notification>>> {
    return this.request(`/notifications?page=${page}&size=${size}`)
  }

  async getUnreadNotificationCount(): Promise<ApiResponse<{ count: number }>> {
    return this.request('/notifications/unread-count')
  }

  async markNotificationAsRead(id: number): Promise<ApiResponse<Notification>> {
    return this.request(`/notifications/${id}/read`, { method: 'PATCH' })
  }

  async markAllNotificationsAsRead(): Promise<ApiResponse<{ updated: number }>> {
    return this.request('/notifications/read-all', { method: 'PATCH' })
  }

  // ============================================
  // Dashboard endpoints
  // ============================================
  async getDashboardStats(): Promise<ApiResponse<DashboardStats>> {
    return this.request('/dashboard/stats')
  }

  async getManagerDashboardStats(): Promise<ApiResponse<ManagerDashboardStats>> {
    return this.request('/dashboard/manager/stats')
  }

  async getMyDashboardStats(): Promise<ApiResponse<MyDashboardStats>> {
    return this.request('/dashboard/my-stats')
  }

  async getRecentActivity(): Promise<ApiResponse<DashboardActivityItem[]>> {
    return this.request('/dashboard/recent-activity')
  }

  async getLeaveAnalytics(year?: number): Promise<ApiResponse<LeaveAnalytics>> {
    return this.request(`/dashboard/leave-analytics${qs({ year })}`)
  }

  // ============================================
  // Report endpoints
  // ============================================
  /**
   * Attendance report — served by the same attendance analytics endpoint used
   * by the dashboards. No dedicated /reports/attendance endpoint exists yet.
   */
  async getAttendanceReport(startDate: string, endDate: string): Promise<ApiResponse<AttendanceAnalytics>> {
    return this.request(`/attendance/analytics?from=${startDate}&to=${endDate}`)
  }

  async getLeaveSummaryReport(year?: number): Promise<ApiResponse<LeaveSummaryReport[]>> {
    return this.request(`/reports/leave/summary${qs({ year })}`)
  }

  async getLeaveSummaryByDepartment(departmentId: number, year?: number): Promise<ApiResponse<LeaveSummaryReport[]>> {
    return this.request(`/reports/leave/by-department${qs({ departmentId, year })}`)
  }

  async getLeaveSummaryByEmployee(employeeId: number, year?: number): Promise<ApiResponse<LeaveSummaryReport>> {
    return this.request(`/reports/leave/by-employee${qs({ employeeId, year })}`)
  }

  // ============================================
  // Role endpoints (ADMIN only)
  // ============================================
  async getRoles(): Promise<ApiResponse<Role[]>> {
    return this.request('/roles')
  }

  async getRole(name: string): Promise<ApiResponse<Role>> {
    return this.request(`/roles/${encodeURIComponent(name)}`)
  }

  async createRole(data: RoleCreateRequest): Promise<ApiResponse<Role>> {
    return this.request('/roles', {
      method: 'POST',
      body: JSON.stringify(data),
    })
  }

  async updateRole(name: string, data: RoleUpdateRequest): Promise<ApiResponse<Role>> {
    return this.request(`/roles/${encodeURIComponent(name)}`, {
      method: 'PUT',
      body: JSON.stringify(data),
    })
  }

  // ============================================
  // Permission endpoints (ADMIN / HR)
  // ============================================
  async getPermissions(): Promise<ApiResponse<Permission[]>> {
    return this.request('/permissions')
  }
}

export const apiClient = new ApiClient(API_BASE_URL)
export { TokenManager }
