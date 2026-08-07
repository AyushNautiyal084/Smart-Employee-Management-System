import { type AuthResponse, type LoginRequest, type ApiResponse } from '@/types'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api'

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
      'Content-Type': 'application/json',
      ...options.headers as Record<string, string>
    }

    const token = TokenManager.getAccessToken()
    if (token) {
      headers['Authorization'] = `Bearer ${token}`
    }

    const response = await fetch(url, {
      ...options,
      headers
    })

    if (!response.ok) {
      const errorData = await response.json().catch(() => ({}))

      // Handle 401 Unauthorized - token expired
      if (response.status === 401 && TokenManager.getRefreshToken()) {
        const refreshed = await this.refreshToken()
        if (refreshed) {
          // Retry the original request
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

    const data = await response.json()
    return data
  }

  private async refreshToken(): Promise<boolean> {
    const refreshToken = TokenManager.getRefreshToken()
    if (!refreshToken) return false

    try {
      const response = await fetch(`${this.baseUrl}/auth/refresh?refreshToken=${refreshToken}`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        }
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

  // ============================================
  // Employee endpoints
  // ============================================
  async getEmployees(page = 0, size = 20, sortBy = 'id', sortDir = 'asc') {
    return this.request(`/employees?page=${page}&size=${size}&sortBy=${sortBy}&sortDir=${sortDir}`)
  }

  async getEmployee(id: number) {
    return this.request(`/employees/${id}`)
  }

  async createEmployee(data: any) {
    return this.request('/employees', {
      method: 'POST',
      body: JSON.stringify(data)
    })
  }

  async updateEmployee(id: number, data: any) {
    return this.request(`/employees/${id}`, {
      method: 'PUT',
      body: JSON.stringify(data)
    })
  }

  async deleteEmployee(id: number) {
    return this.request(`/employees/${id}`, {
      method: 'DELETE'
    })
  }

  async searchEmployees(term: string, page = 0, size = 20) {
    return this.request(`/employees/search?searchTerm=${term}&page=${page}&size=${size}`)
  }

  // ============================================
  // Attendance endpoints
  // ============================================
  async getAttendance(page = 0, size = 20) {
    return this.request(`/attendance?page=${page}&size=${size}`)
  }

  async markAttendance(data: any) {
    return this.request('/attendance', {
      method: 'POST',
      body: JSON.stringify(data)
    })
  }

  // ============================================
  // Leave endpoints
  // ============================================
  async getLeaveRequests(page = 0, size = 20) {
    return this.request(`/leave-requests?page=${page}&size=${size}`)
  }

  async createLeaveRequest(data: any) {
    return this.request('/leave-requests', {
      method: 'POST',
      body: JSON.stringify(data)
    })
  }

  async approveLeaveRequest(id: number, remarks: string) {
    return this.request(`/leave-requests/${id}/approve`, {
      method: 'PATCH',
      body: JSON.stringify({ approvalRemarks: remarks })
    })
  }

  async rejectLeaveRequest(id: number, reason: string) {
    return this.request(`/leave-requests/${id}/reject`, {
      method: 'PATCH',
      body: JSON.stringify({ rejectionReason: reason })
    })
  }

  // ============================================
  // Department endpoints
  // ============================================
  async getDepartments() {
    return this.request('/departments')
  }

  async getDepartment(id: number) {
    return this.request(`/departments/${id}`)
  }

  async createDepartment(data: any) {
    return this.request('/departments', {
      method: 'POST',
      body: JSON.stringify(data)
    })
  }

  async updateDepartment(id: number, data: any) {
    return this.request(`/departments/${id}`, {
      method: 'PUT',
      body: JSON.stringify(data)
    })
  }

  async deleteDepartment(id: number) {
    return this.request(`/departments/${id}`, {
      method: 'DELETE'
    })
  }

  // ============================================
  // Designation endpoints
  // ============================================
  async getDesignations() {
    return this.request('/designations')
  }

  async getDesignation(id: number) {
    return this.request(`/designations/${id}`)
  }

  async createDesignation(data: any) {
    return this.request('/designations', {
      method: 'POST',
      body: JSON.stringify(data)
    })
  }

  async updateDesignation(id: number, data: any) {
    return this.request(`/designations/${id}`, {
      method: 'PUT',
      body: JSON.stringify(data)
    })
  }

  async deleteDesignation(id: number) {
    return this.request(`/designations/${id}`, {
      method: 'DELETE'
    })
  }

  // ============================================
  // Notification endpoints
  // ============================================
  async getNotifications(page = 0, size = 20) {
    return this.request(`/notifications?page=${page}&size=${size}`)
  }

  async markNotificationAsRead(id: number) {
    return this.request(`/notifications/${id}/read`, {
      method: 'PATCH'
    })
  }

  async markAllNotificationsAsRead() {
    return this.request('/notifications/read-all', {
      method: 'PATCH'
    })
  }

  // ============================================
  // Dashboard endpoints
  // ============================================
  async getDashboardStats() {
    return this.request('/dashboard/stats')
  }

  async getRecentActivity() {
    return this.request('/dashboard/recent-activity')
  }

  // ============================================
  // Report endpoints
  // ============================================
  async getAttendanceReport(startDate: string, endDate: string) {
    return this.request(`/reports/attendance?startDate=${startDate}&endDate=${endDate}`)
  }

  async getLeaveReport(year: number) {
    return this.request(`/reports/leave?year=${year}`)
  }

  async getEmployeeReport() {
    return this.request('/reports/employee')
  }
}

export const apiClient = new ApiClient(API_BASE_URL)
export { TokenManager }
