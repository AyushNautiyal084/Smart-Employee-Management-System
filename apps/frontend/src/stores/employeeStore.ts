import { create } from 'zustand'
import {
  DEMO_EMPLOYEES,
  DEMO_DEPARTMENTS,
  DEMO_DESIGNATIONS,
  DEMO_LEAVE_REQUESTS,
  DEMO_LEAVE_BALANCES,
  DEMO_DASHBOARD_STATS,
  DEMO_NOTIFICATIONS,
  DEMO_RECENT_ACTIVITY,
  generateAttendanceData,
  type Employee,
  type Department,
  type Designation,
  type LeaveRequest,
  type LeaveBalance,
  type AttendanceRecord,
} from '@/services/demoData'

// ============================================
// Unified store for all demo data
// ============================================
interface AppState {
  // Employees
  employees: Employee[]
  departments: Department[]
  designations: Designation[]
  selectedEmployee: Employee | null
  isLoading: boolean
  error: string | null
  currentPage: number
  pageSize: number
  totalElements: number
  searchTerm: string

  // Leave
  leaveRequests: LeaveRequest[]
  leaveBalances: LeaveBalance[]

  // Attendance
  attendanceRecords: AttendanceRecord[]
  todayAttendance: AttendanceRecord | null

  // Notifications
  notifications: any[]
  unreadCount: number

  // Dashboard
  dashboardStats: any
  recentActivity: any[]

  // Actions
  setSelectedEmployee: (employee: Employee | null) => void
  setCurrentPage: (page: number) => void
  setPageSize: (size: number) => void
  setSearchTerm: (term: string) => void
  fetchEmployees: () => void
  createEmployee: (data: any) => void
  updateEmployee: (id: number, data: any) => void
  deleteEmployee: (id: number) => void
  searchEmployees: (term: string) => void

  // Leave actions
  fetchLeaveRequests: () => void
  createLeaveRequest: (data: any) => void
  approveLeaveRequest: (id: number) => void
  rejectLeaveRequest: (id: number) => void

  // Attendance actions
  fetchAttendance: () => void
  markAttendance: (action: 'checkin' | 'checkout') => void

  // Notification actions
  markNotificationRead: (id: number) => void
  markAllNotificationsRead: () => void

  // Department/Designation helpers
  getDepartmentName: (id: number) => string
  getDesignationName: (id: number) => string
}

export const useAppStore = create<AppState>((set, get) => ({
  // ============================================
  // Initial state
  // ============================================
  employees: DEMO_EMPLOYEES,
  departments: DEMO_DEPARTMENTS,
  designations: DEMO_DESIGNATIONS,
  selectedEmployee: null,
  isLoading: false,
  error: null,
  currentPage: 0,
  pageSize: 10,
  totalElements: DEMO_EMPLOYEES.length,
  searchTerm: '',

  leaveRequests: DEMO_LEAVE_REQUESTS,
  leaveBalances: DEMO_LEAVE_BALANCES,

  attendanceRecords: generateAttendanceData(),
  todayAttendance: null,

  notifications: DEMO_NOTIFICATIONS,
  unreadCount: DEMO_NOTIFICATIONS.filter(n => n.status === 'UNREAD').length,

  dashboardStats: DEMO_DASHBOARD_STATS,
  recentActivity: DEMO_RECENT_ACTIVITY,

  // ============================================
  // Employee actions
  // ============================================
  setSelectedEmployee: (employee) => set({ selectedEmployee: employee }),

  setCurrentPage: (page) => set({ currentPage: page }),

  setPageSize: (size) => set({ pageSize: size }),

  setSearchTerm: (term) => set({ searchTerm: term }),

  fetchEmployees: () => {
    set({ isLoading: true })
    setTimeout(() => {
      set(state => ({
        employees: DEMO_EMPLOYEES,
        totalElements: DEMO_EMPLOYEES.length,
        isLoading: false,
      }))
    }, 300)
  },

  createEmployee: (data) => {
    const { employees } = get()
    const newId = Math.max(...employees.map(e => e.id)) + 1
    const dept = DEMO_DEPARTMENTS.find(d => d.id === data.departmentId)
    const desig = DEMO_DESIGNATIONS.find(d => d.id === data.designationId)
    const manager = data.reportingManagerId ? DEMO_EMPLOYEES.find(e => e.id === data.reportingManagerId) : null

    const newEmployee: Employee = {
      id: newId,
      employeeCode: data.employeeCode || `THDC${String(newId).padStart(4, '0')}`,
      firstName: data.firstName,
      lastName: data.lastName,
      fullName: `${data.firstName} ${data.lastName}`,
      email: data.email,
      phone: data.phone || '',
      dateOfBirth: data.dateOfBirth || '',
      gender: data.gender || 'MALE',
      departmentId: data.departmentId || 1,
      departmentName: dept?.name || 'General',
      designationId: data.designationId || 1,
      designationName: desig?.name || 'Executive',
      reportingManagerId: data.reportingManagerId || null,
      reportingManagerName: manager ? manager.fullName : null,
      dateOfJoining: data.dateOfJoining,
      status: 'ACTIVE',
      employmentType: data.employmentType || 'PERMANENT',
      basicSalary: data.basicSalary || 30000,
      address: data.address || '',
      city: data.city || '',
      state: data.state || '',
      pincode: data.pincode || '',
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString(),
    }

    set(state => ({
      employees: [newEmployee, ...state.employees],
      totalElements: state.totalElements + 1,
    }))
  },

  updateEmployee: (id, data) => {
    const dept = DEMO_DEPARTMENTS.find(d => d.id === data.departmentId)
    const desig = DEMO_DESIGNATIONS.find(d => d.id === data.designationId)
    const manager = data.reportingManagerId ? DEMO_EMPLOYEES.find(e => e.id === data.reportingManagerId) : null

    set(state => ({
      employees: state.employees.map(emp =>
        emp.id === id
          ? {
              ...emp,
              ...data,
              fullName: `${data.firstName} ${data.lastName}`,
              departmentName: dept?.name || emp.departmentName,
              designationName: desig?.name || emp.designationName,
              reportingManagerName: manager ? manager.fullName : data.reportingManagerId ? emp.reportingManagerName : null,
              updatedAt: new Date().toISOString(),
            }
          : emp
      ),
    }))
  },

  deleteEmployee: (id) => {
    set(state => ({
      employees: state.employees.filter(emp => emp.id !== id),
      totalElements: state.totalElements - 1,
    }))
  },

  searchEmployees: (term) => {
    set({ searchTerm: term, isLoading: true })
    setTimeout(() => {
      if (!term) {
        set({ employees: DEMO_EMPLOYEES, totalElements: DEMO_EMPLOYEES.length, isLoading: false })
        return
      }
      const lower = term.toLowerCase()
      const filtered = DEMO_EMPLOYEES.filter(emp =>
        emp.fullName.toLowerCase().includes(lower) ||
        emp.employeeCode.toLowerCase().includes(lower) ||
        emp.email.toLowerCase().includes(lower) ||
        emp.departmentName.toLowerCase().includes(lower)
      )
      set({ employees: filtered, totalElements: filtered.length, isLoading: false })
    }, 200)
  },

  // ============================================
  // Leave actions
  // ============================================
  fetchLeaveRequests: () => set({ leaveRequests: DEMO_LEAVE_REQUESTS }),

  createLeaveRequest: (data) => {
    const { leaveRequests } = get()
    const newId = Math.max(...leaveRequests.map(l => l.id), 0) + 1
    const start = new Date(data.startDate)
    const end = new Date(data.endDate)
    const days = Math.ceil((end.getTime() - start.getTime()) / (1000 * 60 * 60 * 24)) + 1

    const newRequest: LeaveRequest = {
      id: newId,
      employeeId: 1,
      employeeName: 'System Admin',
      leaveType: data.leaveType,
      startDate: data.startDate,
      endDate: data.endDate,
      days: days > 0 ? days : 1,
      status: 'PENDING',
      reason: data.reason || '',
      appliedOn: new Date().toISOString().split('T')[0],
    }

    set(state => ({
      leaveRequests: [newRequest, ...state.leaveRequests],
    }))
  },

  approveLeaveRequest: (id) => {
    set(state => ({
      leaveRequests: state.leaveRequests.map(lr =>
        lr.id === id ? { ...lr, status: 'APPROVED' } : lr
      ),
    }))
  },

  rejectLeaveRequest: (id) => {
    set(state => ({
      leaveRequests: state.leaveRequests.map(lr =>
        lr.id === id ? { ...lr, status: 'REJECTED' } : lr
      ),
    }))
  },

  // ============================================
  // Attendance actions
  // ============================================
  fetchAttendance: () => {
    const records = generateAttendanceData()
    set({ attendanceRecords: records })
  },

  markAttendance: (action) => {
    const now = new Date()
    const timeStr = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`

    set(state => {
      const today = now.toISOString().split('T')[0]
      const existing = state.attendanceRecords.find(r => r.date === today && r.employeeId === 1)

      if (action === 'checkin') {
        if (existing) return state
        const newRecord: AttendanceRecord = {
          id: Math.max(...state.attendanceRecords.map(r => r.id), 0) + 1,
          employeeId: 1,
          employeeName: 'System Admin',
          date: today,
          status: now.getHours() > 9 ? 'LATE' : 'PRESENT',
          checkIn: timeStr,
          checkOut: null,
          hours: 0,
          isLate: now.getHours() > 9,
        }
        return {
          attendanceRecords: [newRecord, ...state.attendanceRecords],
          todayAttendance: newRecord,
        }
      } else {
        // Checkout
        if (!existing || existing.checkOut) return state
        const updated = { ...existing, checkOut: timeStr, hours: 8.5 }
        return {
          attendanceRecords: state.attendanceRecords.map(r =>
            r.date === today && r.employeeId === 1 ? updated : r
          ),
          todayAttendance: updated,
        }
      }
    })
  },

  // ============================================
  // Notification actions
  // ============================================
  markNotificationRead: (id) => {
    set(state => ({
      notifications: state.notifications.map(n =>
        n.id === id ? { ...n, status: 'READ' } : n
      ),
      unreadCount: Math.max(state.unreadCount - 1, 0),
    }))
  },

  markAllNotificationsRead: () => {
    set(state => ({
      notifications: state.notifications.map(n => ({ ...n, status: 'READ' })),
      unreadCount: 0,
    }))
  },

  // ============================================
  // Helpers
  // ============================================
  getDepartmentName: (id) => {
    const dept = DEMO_DEPARTMENTS.find(d => d.id === id)
    return dept?.name || 'Unknown'
  },

  getDesignationName: (id) => {
    const desig = DEMO_DESIGNATIONS.find(d => d.id === id)
    return desig?.name || 'Unknown'
  },
}))

// ============================================
// Keep backward compat alias
// ============================================
export const useEmployeeStore = useAppStore
