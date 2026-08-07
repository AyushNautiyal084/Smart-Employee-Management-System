// ============================================
// Demo Data Service — provides realistic mock
// data for all modules when backend is offline
// ============================================

export type Employee = {
  id: number
  employeeCode: string
  firstName: string
  lastName: string
  fullName: string
  email: string
  phone: string
  dateOfBirth: string
  gender: string
  departmentId: number
  departmentName: string
  designationId: number
  designationName: string
  reportingManagerId: number | null
  reportingManagerName: string | null
  dateOfJoining: string
  status: string
  employmentType: string
  basicSalary: number
  address: string
  city: string
  state: string
  pincode: string
  createdAt: string
  updatedAt: string
}

export type Department = {
  id: number
  departmentCode: string
  name: string
  description: string
  employeeCount: number
  active: boolean
}

export type Designation = {
  id: number
  designationCode: string
  name: string
  grade: string
  level: number
  departmentId: number | null
  active: boolean
  isManagerial: boolean
}

export type AttendanceRecord = {
  id: number
  employeeId: number
  employeeName: string
  date: string
  status: string
  checkIn: string | null
  checkOut: string | null
  hours: number
  isLate: boolean
}

export type LeaveRequest = {
  id: number
  employeeId: number
  employeeName: string
  leaveType: string
  startDate: string
  endDate: string
  days: number
  status: string
  reason: string
  appliedOn: string
}

export type LeaveBalance = {
  type: string
  total: number
  used: number
  pending: number
  available: number
}

// ============================================
// Departments
// ============================================
export const DEMO_DEPARTMENTS: Department[] = [
  { id: 1, departmentCode: 'DEPT001', name: 'Human Resources', description: 'HR Department', employeeCount: 12, active: true },
  { id: 2, departmentCode: 'DEPT002', name: 'Finance', description: 'Finance & Accounts', employeeCount: 18, active: true },
  { id: 3, departmentCode: 'DEPT003', name: 'Information Technology', description: 'IT Department', employeeCount: 35, active: true },
  { id: 4, departmentCode: 'DEPT004', name: 'Operations', description: 'Operations Department', employeeCount: 45, active: true },
  { id: 5, departmentCode: 'DEPT005', name: 'Engineering', description: 'Engineering Department', employeeCount: 60, active: true },
  { id: 6, departmentCode: 'DEPT006', name: 'Administration', description: 'Admin Department', employeeCount: 15, active: true },
  { id: 7, departmentCode: 'DEPT007', name: 'Legal', description: 'Legal Department', employeeCount: 8, active: true },
  { id: 8, departmentCode: 'DEPT008', name: 'Marketing', description: 'Marketing & Communications', employeeCount: 10, active: true },
]

// ============================================
// Designations
// ============================================
export const DEMO_DESIGNATIONS: Designation[] = [
  { id: 1, designationCode: 'DES001', name: 'Chief Executive Officer', grade: 'E1', level: 15, departmentId: null, active: true, isManagerial: true },
  { id: 2, designationCode: 'DES002', name: 'General Manager', grade: 'E2', level: 13, departmentId: null, active: true, isManagerial: true },
  { id: 3, designationCode: 'DES003', name: 'Deputy General Manager', grade: 'E3', level: 12, departmentId: null, active: true, isManagerial: true },
  { id: 4, designationCode: 'DES004', name: 'Manager', grade: 'M1', level: 10, departmentId: null, active: true, isManagerial: true },
  { id: 5, designationCode: 'DES005', name: 'Assistant Manager', grade: 'M2', level: 9, departmentId: null, active: true, isManagerial: true },
  { id: 6, designationCode: 'DES006', name: 'Senior Engineer', grade: 'T1', level: 7, departmentId: 3, active: true, isManagerial: false },
  { id: 7, designationCode: 'DES007', name: 'Engineer', grade: 'T2', level: 5, departmentId: 3, active: true, isManagerial: false },
  { id: 8, designationCode: 'DES008', name: 'Junior Engineer', grade: 'T3', level: 3, departmentId: 3, active: true, isManagerial: false },
  { id: 9, designationCode: 'DES009', name: 'Senior Officer', grade: 'O1', level: 6, departmentId: null, active: true, isManagerial: false },
  { id: 10, designationCode: 'DES010', name: 'Officer', grade: 'O2', level: 4, departmentId: null, active: true, isManagerial: false },
  { id: 11, designationCode: 'DES011', name: 'Executive', grade: 'O3', level: 2, departmentId: null, active: true, isManagerial: false },
]

// ============================================
// Employees (50 realistic records)
// ============================================
function generateEmployees(): Employee[] {
  const firstNames = ['Aarav', 'Vivaan', 'Aditya', 'Arjun', 'Sai', 'Rohan', 'Vihaan', 'Krishna', 'Ram', 'Shivam',
    'Priya', 'Ananya', 'Diya', 'Ishita', 'Neha', 'Pooja', 'Kavya', 'Riya', 'Meera', 'Shreya',
    'Rahul', 'Amit', 'Sanjay', 'Vikram', 'Deepak', 'Manoj', 'Rajesh', 'Suresh', 'Anil', 'Kiran',
    'Sita', 'Geeta', 'Rekha', 'Sunita', 'Kavita', 'Manisha', 'Asha', 'Usha', 'Padma', 'Lakshmi',
    'Vikash', 'Arun', 'Suresh', 'Rakesh', 'Dinesh', 'Mahesh', 'Ganesh', 'Nilesh', 'Bhavesh', 'Jignesh']

  const lastNames = ['Sharma', 'Verma', 'Gupta', 'Singh', 'Kumar', 'Mishra', 'Pandey', 'Tiwari', 'Joshi', 'Reddy',
    'Patel', 'Mehta', 'Shah', 'Desai', 'Nair', 'Menon', 'Iyer', 'Rao', 'Naidu', 'Pillai',
    'Choudhary', 'Saxena', 'Bhat', 'Mittal', 'Aggarwal', 'Kapoor', 'Malhotra', 'Chopra', 'Khanna', 'Bajaj',
    'Sinha', 'Thakur', 'Chauhan', 'Yadav', 'Goswami', 'Das', 'Bose', 'Banerjee', 'Mukherjee', 'Sen',
    'Jain', 'Oswal', 'Goyal', 'Goel', 'Kansal', 'Tandon', 'Suri', 'Chadha', 'Sethi', 'Ahlawat']

  const departments = DEMO_DEPARTMENTS
  const designations = DEMO_DESIGNATIONS

  return Array.from({ length: 50 }, (_, i) => {
    const firstName = firstNames[i % firstNames.length]
    const lastName = lastNames[i % lastNames.length]
    const dept = departments[i % departments.length]
    const desig = designations[i % designations.length]
    const year = 2018 + (i % 6)
    const month = 1 + (i % 12)
    const day = 1 + (i % 28)
    const managerIndex = Math.floor(i / 5) * 5
    const managerFirst = firstNames[managerIndex % firstNames.length]
    const managerLast = lastNames[managerIndex % lastNames.length]

    return {
      id: i + 1,
      employeeCode: `THDC${String(i + 1).padStart(4, '0')}`,
      firstName,
      lastName,
      fullName: `${firstName} ${lastName}`,
      email: `${firstName.toLowerCase()}.${lastName.toLowerCase()}@thdc.co.in`,
      phone: `+91 ${70000 + i}${String(10000 + i).slice(-5)}`,
      dateOfBirth: `${1985 + (i % 20)}-${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')}`,
      gender: i % 3 === 0 ? 'FEMALE' : 'MALE',
      departmentId: dept.id,
      departmentName: dept.name,
      designationId: desig.id,
      designationName: desig.name,
      reportingManagerId: i % 5 === 0 ? null : managerIndex + 1,
      reportingManagerName: i % 5 === 0 ? null : `${managerFirst} ${managerLast}`,
      dateOfJoining: `${year}-${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')}`,
      status: i < 45 ? 'ACTIVE' : i < 48 ? 'ON_LEAVE' : 'INACTIVE',
      employmentType: i % 7 === 0 ? 'CONTRACT' : 'PERMANENT',
      basicSalary: 30000 + (i * 3500),
      address: `${100 + i} Sector ${10 + (i % 5)}`,
      city: 'Tehri Garhwal',
      state: 'Uttarakhand',
      pincode: `249${String(100 + i).slice(-3)}`,
      createdAt: '2024-01-01T10:00:00',
      updatedAt: '2024-07-01T12:00:00',
    }
  })
}

export const DEMO_EMPLOYEES: Employee[] = generateEmployees()

// ============================================
// Attendance records for current week
// ============================================
export function generateAttendanceData(): AttendanceRecord[] {
  const today = new Date()
  const records: AttendanceRecord[] = []
  let id = 1

  for (let daysAgo = 0; daysAgo < 14; daysAgo++) {
    const date = new Date(today)
    date.setDate(date.getDate() - daysAgo)
    const dayOfWeek = date.getDay()

    // Skip weekends
    if (dayOfWeek === 0 || dayOfWeek === 6) continue

    const dateStr = date.toISOString().split('T')[0]

    // Generate attendance for 30 employees
    for (let empId = 1; empId <= 30; empId++) {
      const employee = DEMO_EMPLOYEES[empId - 1]
      if (!employee) continue

      const rand = Math.random()
      let status: string
      let checkIn: string | null = null
      let checkOut: string | null = null
      let hours = 0
      let isLate = false

      if (rand < 0.82) {
        // 82% present
        const lateChance = Math.random()
        if (lateChance < 0.15) {
          status = 'LATE'
          isLate = true
          checkIn = `09:${String(10 + Math.floor(Math.random() * 50)).padStart(2, '0')}`
        } else {
          status = 'PRESENT'
          checkIn = `08:${String(50 + Math.floor(Math.random() * 10)).padStart(2, '0')}`
        }
        checkOut = `17:${String(30 + Math.floor(Math.random() * 60)).padStart(2, '0')}`
        hours = 8 + Math.random() * 2
      } else if (rand < 0.9) {
        // 8% half day
        status = 'HALF_DAY'
        checkIn = '09:00'
        checkOut = '14:00'
        hours = 5
      } else if (rand < 0.95) {
        // 5% on leave
        status = 'ON_LEAVE'
      } else {
        // 5% absent
        status = 'ABSENT'
      }

      records.push({
        id: id++,
        employeeId: empId,
        employeeName: employee.fullName,
        date: dateStr,
        status,
        checkIn,
        checkOut,
        hours: Math.round(hours * 100) / 100,
        isLate,
      })
    }
  }

  return records
}

// ============================================
// Leave requests
// ============================================
export const DEMO_LEAVE_REQUESTS: LeaveRequest[] = [
  { id: 1, employeeId: 1, employeeName: 'Aarav Sharma', leaveType: 'Casual Leave', startDate: '2026-08-05', endDate: '2026-08-06', days: 2, status: 'PENDING', reason: 'Family function', appliedOn: '2026-08-01' },
  { id: 2, employeeId: 2, employeeName: 'Vivaan Verma', leaveType: 'Sick Leave', startDate: '2026-07-28', endDate: '2026-07-29', days: 2, status: 'APPROVED', reason: 'Medical appointment', appliedOn: '2026-07-27' },
  { id: 3, employeeId: 3, employeeName: 'Aditya Gupta', leaveType: 'Privilege Leave', startDate: '2026-08-10', endDate: '2026-08-14', days: 5, status: 'PENDING', reason: 'Vacation', appliedOn: '2026-08-02' },
  { id: 4, employeeId: 5, employeeName: 'Sai Kumar', leaveType: 'Casual Leave', startDate: '2026-07-20', endDate: '2026-07-20', days: 1, status: 'REJECTED', reason: 'Personal work', appliedOn: '2026-07-19' },
  { id: 5, employeeId: 6, employeeName: 'Rohan Mishra', leaveType: 'Earned Leave', startDate: '2026-08-15', endDate: '2026-08-20', days: 6, status: 'APPROVED', reason: 'Family vacation', appliedOn: '2026-08-01' },
  { id: 6, employeeId: 8, employeeName: 'Krishna Singh', leaveType: 'Sick Leave', startDate: '2026-07-25', endDate: '2026-07-26', days: 2, status: 'APPROVED', reason: 'Fever', appliedOn: '2026-07-25' },
  { id: 7, employeeId: 10, employeeName: 'Priya Reddy', leaveType: 'Casual Leave', startDate: '2026-08-08', endDate: '2026-08-09', days: 2, status: 'PENDING', reason: 'Religious festival', appliedOn: '2026-08-02' },
  { id: 8, employeeId: 12, employeeName: 'Diya Patel', leaveType: 'Privilege Leave', startDate: '2026-08-18', endDate: '2026-08-22', days: 5, status: 'PENDING', reason: 'Travel plans', appliedOn: '2026-08-02' },
  { id: 9, employeeId: 4, employeeName: 'Arjun Singh', leaveType: 'Compensatory Off', startDate: '2026-08-04', endDate: '2026-08-04', days: 1, status: 'APPROVED', reason: 'Worked on weekend', appliedOn: '2026-08-01' },
  { id: 10, employeeId: 15, employeeName: 'Neha Sharma', leaveType: 'Maternity Leave', startDate: '2026-07-01', endDate: '2026-09-30', days: 90, status: 'APPROVED', reason: 'Maternity', appliedOn: '2026-06-15' },
]

// ============================================
// Leave balances
// ============================================
export const DEMO_LEAVE_BALANCES: LeaveBalance[] = [
  { type: 'Casual Leave', total: 12, used: 5, pending: 1, available: 6 },
  { type: 'Privilege Leave', total: 15, used: 3, pending: 0, available: 12 },
  { type: 'Sick Leave', total: 10, used: 2, pending: 0, available: 8 },
  { type: 'Earned Leave', total: 10, used: 0, pending: 0, available: 10 },
  { type: 'Compensatory Off', total: 5, used: 1, pending: 0, available: 4 },
]

// ============================================
// Dashboard stats
// ============================================
export const DEMO_DASHBOARD_STATS = {
  totalEmployees: 50,
  presentToday: 38,
  onLeave: 5,
  newHires: 12,
  attendanceRate: 76,
  pendingLeaves: 4,
  departmentCount: 8,
  activeProjects: 15,
}

// ============================================
// Notification data
// ============================================
export const DEMO_NOTIFICATIONS = [
  { id: 1, title: 'Leave Approved', message: 'Your casual leave for Aug 5-6 has been approved.', type: 'LEAVE_APPROVED', status: 'UNREAD', createdAt: '2026-08-02T10:30:00' },
  { id: 2, title: 'New Policy Update', message: 'Company holiday list for 2026 has been updated.', type: 'POLICY_UPDATE', status: 'UNREAD', createdAt: '2026-08-01T09:00:00' },
  { id: 3, title: 'Birthday Reminder', message: 'Employee Diya Patel celebrates birthday on Aug 5.', type: 'REMINDER', status: 'READ', createdAt: '2026-07-31T08:00:00' },
  { id: 4, title: 'Attendance Regularization', message: 'Your attendance for Jul 28 has been regularized.', type: 'ATTENDANCE_REGULARIZATION', status: 'READ', createdAt: '2026-07-29T15:00:00' },
  { id: 5, title: 'Payslip Generated', message: 'Your salary slip for July 2026 is now available.', type: 'PAYSLIP_GENERATED', status: 'READ', createdAt: '2026-07-31T12:00:00' },
]

// ============================================
// Recent activity for dashboard
// ============================================
export const DEMO_RECENT_ACTIVITY = [
  { id: 1, action: 'Employee Added', description: 'Jignesh Ahlawat joined Engineering', time: '2 hours ago', icon: 'user-plus' },
  { id: 2, action: 'Leave Approved', description: 'Rohan Mishra approved for Aug 15-20', time: '4 hours ago', icon: 'check-circle' },
  { id: 3, action: 'Attendance Marked', description: '38 employees present today', time: '6 hours ago', icon: 'clock' },
  { id: 4, action: 'Policy Updated', description: 'Leave policy revised for 2026', time: '1 day ago', icon: 'file-text' },
  { id: 5, action: 'Employee Reactivated', description: 'Meera Nair reactivated from leave', time: '2 days ago', icon: 'user-check' },
]
