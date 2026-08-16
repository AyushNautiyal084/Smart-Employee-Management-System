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
  roles?: string[]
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
export type LeaveType = 'CL' | 'PL' | 'SL' | 'EL' | 'ML' | 'LWP' | 'RH' | 'OPTIONAL'
export type LeaveStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'CANCELLED' | 'WITHDRAWN'

export interface LeaveRequest {
  id: number
  employeeId: number
  employeeCode?: string
  employeeName?: string
  departmentName?: string
  leaveType: LeaveType
  startDate: string
  endDate: string
  totalDays: number
  reason?: string
  status: LeaveStatus
  approverId?: number
  approverName?: string
  approvalDate?: string
  approvalRemarks?: string
  rejectionReason?: string
  isHalfDay?: boolean
  halfDayType?: 'FIRST_HALF' | 'SECOND_HALF'
  contactNumber?: string
  addressDuringLeave?: string
  createdAt?: string
}

export interface LeaveBalance {
  leaveType: LeaveType
  leaveTypeName: string
  openingBalance: number
  credited: number
  used: number
  pending: number
  available: number
  carriedForward: number
  year: number
}

export interface LeaveRequestCreateRequest {
  leaveTypeId: LeaveType
  startDate: string
  endDate: string
  reason?: string
  isHalfDay?: boolean
  halfDayType?: 'FIRST_HALF' | 'SECOND_HALF'
  contactNumber?: string
  addressDuringLeave?: string
}

export interface LeaveActionRequest {
  approvalRemarks?: string
  rejectionReason?: string
}

export interface LeaveFilters {
  page?: number
  size?: number
  sortBy?: string
  sortDir?: 'asc' | 'desc'
}

export interface LeaveCalendarEntry {
  employeeId: number
  employeeName: string
  leaveType: string
  isHalfDay: boolean
}

export interface LeaveCalendarDay {
  date: string
  isHoliday: boolean
  holidayName?: string
  entries: LeaveCalendarEntry[]
}

export interface LeaveSummaryReport {
  employeeId: number
  employeeCode: string
  employeeName: string
  departmentName?: string
  usedByType: Record<string, number>
  totalApproved: number
  totalPending: number
  year: number
}

// ============================================
// Holiday Types
// ============================================
export type HolidayType = 'PUBLIC' | 'NATIONAL' | 'REGIONAL' | 'OPTIONAL'

export interface Holiday {
  id: number
  name: string
  holidayDate: string
  holidayType: HolidayType
  description?: string
  isRecurring: boolean
  year: number
  active: boolean
}

export interface HolidayCreateRequest {
  name: string
  holidayDate: string
  holidayType: HolidayType
  description?: string
  isRecurring?: boolean
  year?: number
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
  createdAt?: string
  updatedAt?: string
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
  createdAt?: string
  updatedAt?: string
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

// ============================================
// Employee Filters (maps to GET /employees query params)
// ============================================
export type EmployeeStatus = 'ACTIVE' | 'INACTIVE' | 'ON_LEAVE' | 'SUSPENDED' | 'TERMINATED' | 'RESIGNED'
export type EmploymentType = 'PERMANENT' | 'CONTRACT' | 'TEMPORARY' | 'INTERN' | 'CONSULTANT'

export interface EmployeeFilters {
  search?: string
  departmentId?: number
  designationId?: number
  status?: EmployeeStatus
  employmentType?: EmploymentType
  managerId?: number
  page?: number
  size?: number
  sortBy?: string
  sortDir?: 'asc' | 'desc'
}

// ============================================
// Employee Creation Response (includes temp password)
// ============================================
export interface EmployeeCreateResponse {
  employee: Employee
  tempPassword: string
}

// ============================================
// Status Change Request
// ============================================
export interface StatusChangeRequest {
  status: EmployeeStatus
  reason?: string
}

// ============================================
// Document Types
// ============================================
export type DocumentType =
  | 'RESUME'
  | 'ID_PROOF'
  | 'ADDRESS_PROOF'
  | 'OFFER_LETTER'
  | 'EXPERIENCE_LETTER'
  | 'EDUCATION_CERTIFICATE'
  | 'SALARY_SLIP'
  | 'PAN_CARD'
  | 'AADHAAR_CARD'
  | 'PASSPORT'
  | 'OTHER'

export interface Document {
  id: number
  employeeId: number
  documentType: string
  documentName: string
  originalFilename: string
  fileSize: number
  mimeType: string
  description?: string
  uploadedBy: string
  uploadedAt: string
}

// ============================================
// Face Recognition Types
// ============================================
export interface FaceStatusResponse {
  employeeId: number
  faceRegistered: boolean
  personId?: string
  status?: string
  enrolledAt?: string
  lastVerifiedAt?: string
  embeddingDim?: number
  qualityScore?: number
}

export interface FaceCandidate {
  personId: string
  score: number
}

export interface FaceVerifyResponse {
  matched: boolean
  matchedPersonId?: string
  matchScore?: number
  threshold?: number
  livenessVerdict?: string
  livenessPassed?: boolean
  blinksDetected?: number
  candidates?: FaceCandidate[]
}

// ============================================
// Department & Designation Request DTOs
// ============================================
export interface DepartmentCreateRequest {
  departmentCode: string
  name: string
  description?: string
  parentDepartmentId?: number
  departmentHeadId?: number
  location?: string
  costCenter?: string
}

export interface DesignationCreateRequest {
  designationCode: string
  name: string
  description?: string
  departmentId?: number
  grade?: string
  level?: number
  minSalary?: number
  maxSalary?: number
  isManagerial?: boolean
}

// ============================================
// Dashboard Types
// ============================================
export interface DashboardStats {
  totalEmployees: number
  activeEmployees: number
  presentToday: number
  absentToday: number
  onLeaveToday: number
  attendanceRate: number
  pendingApprovals: number
  newHiresThisMonth: number
  departmentsCount: number
  averageWorkingHours: number
}

export interface ManagerDashboardStats {
  teamSize: number
  presentToday: number
  onLeaveToday: number
  pendingApprovals: number
  teamAttendanceRate: number
  lateToday: number
  leaveDaysThisMonth: number
}

export interface MyDashboardStats {
  totalLeaveBalance: number
  presentDays: number
  leaveDays: number
  lateDays: number
  pendingMyLeaves: number
  workingHoursThisMonth: number
  attendanceRate: number
}

export interface DashboardActivityItem {
  id: number
  action: string
  description: string
  module: string
  userName: string
  timestamp: string
  iconName?: string
  color?: string
}

// ============================================
// Attendance Analytics Types
// ============================================
export interface AttendanceAnalyticsDaily {
  date: string
  present: number
  absent: number
  late: number
  halfDay: number
  onLeave: number
  workFromHome: number
}

export interface AttendanceAnalyticsStatusSummary {
  totalRecords: number
  present: number
  absent: number
  late: number
  halfDay: number
  onLeave: number
  workFromHome: number
  attendanceRate: number
  totalWorkingHours: number
}

export interface AttendanceAnalyticsStatusCount {
  status: string
  count: number
}

export interface AttendanceAnalytics {
  from: string
  to: string
  daily: AttendanceAnalyticsDaily[]
  summary: AttendanceAnalyticsStatusSummary
  byStatus: AttendanceAnalyticsStatusCount[]
}

export interface AttendanceSummary {
  totalDays: number
  presentDays: number
  absentDays: number
  lateDays: number
  halfDays: number
  leaveDays: number
  workFromHomeDays: number
  totalWorkingHours: number
  attendanceRate: number
}

export interface AttendanceRecord {
  id: number
  employeeId: number
  employeeCode?: string
  employeeName?: string
  departmentName?: string
  date: string
  checkInTime?: string
  checkOutTime?: string
  status: string
  workingHours?: number
  isLate: boolean
  lateMinutes?: number
}

export interface AttendanceCreateRequest {
  employeeId?: number
  checkInTime?: string
  checkOutTime?: string
  status?: string
  isLate?: boolean
  lateMinutes?: number
  remarks?: string
}

// ============================================
// Leave Analytics Types
// ============================================
export interface LeaveTypeDatum {
  type: string
  label: string
  days: number
}

export interface LeaveMonthDatum {
  month: number
  monthLabel: string
  days: number
}

export interface DepartmentLeaveDatum {
  name: string
  approvedDays: number
  pendingDays: number
}

export interface LeaveAnalytics {
  byType: LeaveTypeDatum[]
  byMonth: LeaveMonthDatum[]
  byDepartment: DepartmentLeaveDatum[]
}

// ============================================
// Report Types
// ============================================

/**
 * Flat projection of an Employee used for report tables and exports.
 * Keeps the employee report free of nested objects so rows map cleanly
 * to Excel/PDF column definitions.
 */
export interface EmployeeReportRow {
  employeeId: number
  employeeCode: string
  fullName: string
  email: string
  departmentName: string
  designationName: string
  status: string
  employmentType: string
  dateOfJoining: string
}

// ============================================
// Role & Permission Types
// ============================================
export interface Permission {
  id: number
  name: string
  description?: string
  resourceName?: string
  action?: string
}

export interface Role {
  id: number
  name: string
  description?: string
  permissions: Permission[]
  isActive: boolean
}

export interface RoleCreateRequest {
  name: string
  description?: string
  permissionNames?: string[]
}

export interface RoleUpdateRequest {
  description?: string
  active?: boolean
}
