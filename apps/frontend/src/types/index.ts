// ============================================
// SEMS TypeScript Type Definitions
// ============================================

// ============================================
// Auth Types
// ============================================
export interface User {
  id: number
  username: string
  email: string
  employeeId: number | null
  firstName?: string
  lastName?: string
}

export interface AuthResponse {
  accessToken: string
  refreshToken: string
  tokenType: string
  expiresIn: number
  user: User
}

export interface LoginRequest {
  username: string
  password: string
}

// ============================================
// Employee Types
// ============================================
export interface Employee {
  id: number
  employeeCode: string
  firstName: string
  lastName: string
  middleName?: string
  fullName: string
  email: string
  phone?: string
  dateOfBirth?: string
  gender: string
  address?: string
  city?: string
  state?: string
  pincode?: string
  country?: string
  departmentId?: number
  departmentName?: string
  designationId?: number
  designationName?: string
  reportingManagerId?: number
  reportingManagerName?: string
  dateOfJoining: string
  dateOfLeaving?: string
  status: 'ACTIVE' | 'INACTIVE' | 'ON_LEAVE' | 'SUSPENDED' | 'TERMINATED' | 'RESIGNED'
  employmentType?: string
  probationEndDate?: string
  confirmationDate?: string
  panNumber?: string
  aadhaarNumber?: string
  bankName?: string
  bankAccountNumber?: string
  bankIfscCode?: string
  basicSalary?: number
  photoUrl?: string
  faceRegistered: boolean
  qualifications?: string
  skills?: string
  emergencyContactName?: string
  emergencyContactPhone?: string
  emergencyContactRelation?: string
  createdAt: string
  updatedAt: string
}

export interface EmployeeCreateRequest {
  employeeCode: string
  firstName: string
  lastName: string
  middleName?: string
  email: string
  phone?: string
  dateOfBirth?: string
  gender: string
  address?: string
  city?: string
  state?: string
  pincode?: string
  departmentId?: number
  designationId?: number
  reportingManagerId?: number
  dateOfJoining: string
  employmentType?: string
  basicSalary?: number
}

// ============================================
// Attendance Types
// ============================================
export interface Attendance {
  id: number
  employeeId: number
  attendanceDate: string
  checkInTime?: string
  checkOutTime?: string
  checkInMethod?: string
  checkOutMethod?: string
  status: 'PRESENT' | 'ABSENT' | 'HALF_DAY' | 'LATE' | 'EARLY_DEPARTURE' | 'ON_LEAVE' | 'HOLIDAY' | 'WEEKEND' | 'WORK_FROM_HOME'
  workingHours?: number
  overtimeHours?: number
  isLate: boolean
  lateMinutes?: number
}

// ============================================
// Leave Types
// ============================================
export interface LeaveRequest {
  id: number
  employeeId: number
  leaveType: string
  startDate: string
  endDate: string
  totalDays: number
  reason?: string
  status: 'PENDING' | 'APPROVED' | 'REJECTED' | 'CANCELLED'
  approverId?: number
  approvalRemarks?: string
}

export interface LeaveBalance {
  id: number
  employeeId: number
  leaveType: string
  year: number
  openingBalance: number
  credited: number
  used: number
  pending: number
  available: number
  carriedForward: number
}

// ============================================
// Department & Designation Types
// ============================================
export interface Department {
  id: number
  departmentCode: string
  name: string
  description?: string
  parentDepartmentId?: number
  departmentHeadId?: number
  location?: string
  costCenter?: string
  active: boolean
  employeeCount: number
}

export interface Designation {
  id: number
  designationCode: string
  name: string
  description?: string
  departmentId?: number
  grade?: string
  level?: number
  minSalary?: number
  maxSalary?: number
  active: boolean
  isManagerial: boolean
}

// ============================================
// Notification Types
// ============================================
export interface Notification {
  id: number
  userId: number
  title: string
  message: string
  type: string
  status: 'UNREAD' | 'READ' | 'ARCHIVED'
  referenceType?: string
  referenceId?: number
  actionUrl?: string
  priority: string
  createdAt: string
}

// ============================================
// Audit Log Types
// ============================================
export interface AuditLog {
  id: number
  userId?: number
  userName?: string
  action: string
  entityType: string
  entityId?: number
  ipAddress?: string
  requestUrl?: string
  httpMethod?: string
  description?: string
  status: string
  timestamp: string
}

// ============================================
// API Response Types
// ============================================
export interface ApiResponse<T> {
  success: boolean
  message: string
  data: T
}

export interface PagedResponse<T> {
  content: T[]
  pageNumber: number
  pageSize: number
  totalElements: number
  totalPages: number
  first: boolean
  last: boolean
  empty: boolean
}

export interface ErrorResponse {
  timestamp: string
  status: number
  error: string
  message: string
  errorCode: string
  path: string
  validationErrors?: ValidationError[]
}

export interface ValidationError {
  field: string
  message: string
  rejectedValue: any
}
