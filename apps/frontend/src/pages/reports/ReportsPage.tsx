import { useMemo, useState } from 'react'
import { TrendingUp, Clock, Users, UserCheck, Building2 } from 'lucide-react'
import {
  PieChart,
  Pie,
  Cell,
  Tooltip,
  Legend,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  LineChart,
  Line,
} from 'recharts'
import { motion } from 'motion/react'

import { useAuthStore } from '@/stores/authStore'
import { useAttendanceAnalytics, useLeaveAnalytics } from '@/hooks/useDashboard'
import { useLeaveSummaryReport } from '@/hooks/useLeave'
import { useEmployees } from '@/hooks/useEmployees'
import { useDepartments } from '@/hooks/useDepartments'

import { StatCard } from '@/components/dashboard/StatCard'
import { ChartCard } from '@/components/dashboard/ChartCard'
import {
  CHART_PALETTE,
  ATTENDANCE_CHART_COLORS,
  LEAVE_TYPE_CHART_COLORS,
} from '@/components/dashboard/chartColors'
import { Tabs, TabsList, TabsTrigger, TabsContent } from '@/components/ui/tabs'
import { Badge } from '@/components/ui/badge'
import {
  ReportDataTable,
  type ReportColumn,
} from '@/components/reports/ReportDataTable'
import { ReportFilters, type ReportTab } from '@/components/reports/ReportFilters'
import { ExportButtons } from '@/components/reports/ExportButtons'
import {
  exportToExcel,
  exportToPdf,
  type ExportColumn,
} from '@/lib/export'
import { formatDisplayDate, LEAVE_TYPE_OPTIONS } from '@/lib/leave'

import {
  DEMO_EMPLOYEES,
  DEMO_DEPARTMENTS,
  DEMO_ATTENDANCE_ANALYTICS,
  DEMO_LEAVE_ANALYTICS,
} from '@/services/demoData'
import type { LeaveSummaryReport, Department } from '@/types'

// =============================================================================
// Demo-mode helpers
// =============================================================================

/** Synthetic leave summary used when the backend is unavailable. */
function buildDemoLeaveSummary(year: number): LeaveSummaryReport[] {
  return DEMO_EMPLOYEES.filter((e) => e.status !== 'TERMINATED').map((emp, i) => ({
    employeeId: emp.id,
    employeeCode: emp.employeeCode,
    employeeName: emp.fullName,
    departmentName: emp.departmentName,
    usedByType: {
      CL: 2 + (i % 5),
      SL: i % 3,
      PL: 1 + (i % 4),
    },
    totalApproved: 3 + (i % 8),
    totalPending: i % 3,
    year,
  }))
}

// =============================================================================
// Column definitions
// =============================================================================

const ATTENDANCE_EXPORT_COLS: ExportColumn[] = [
  { header: 'Date', key: 'date' },
  { header: 'Present', key: 'present' },
  { header: 'Absent', key: 'absent' },
  { header: 'Late', key: 'late' },
  { header: 'Half Day', key: 'halfDay' },
  { header: 'On Leave', key: 'onLeave' },
  { header: 'WFH', key: 'workFromHome' },
]

const EMPLOYEE_EXPORT_COLS: ExportColumn[] = [
  { header: 'Code', key: 'employeeCode' },
  {header: 'Full Name', key: 'fullName'},
  { header: 'Email', key: 'email' },
  { header: 'Department', key: 'departmentName' },
  { header: 'Designation', key: 'designationName' },
  { header: 'Status', key: 'status' },
  { header: 'Type', key: 'employmentType' },
  { header: 'Joining Date', key: 'dateOfJoining' },
]

const DEPARTMENT_EXPORT_COLS: ExportColumn[] = [
  { header: 'Code', key: 'departmentCode' },
  { header: 'Name', key: 'name' },
  { header: 'Location', key: 'location' },
  { header: 'Headcount', key: 'employeeCount' },
  { header: 'Active', key: 'active' },
]

// =============================================================================
// Shared UI helpers
// =============================================================================

const STATUS_BADGE: Record<string, 'success' | 'warning' | 'destructive' | 'secondary'> = {
  ACTIVE: 'success',
  ON_LEAVE: 'warning',
  SUSPENDED: 'destructive',
  TERMINATED: 'secondary',
  RESIGNED: 'secondary',
  INACTIVE: 'secondary',
}

function StatusBadge({ value }: { value: string }) {
  return (
    <Badge variant={STATUS_BADGE[value] ?? 'outline'}>
      {value.replace('_', ' ')}
    </Badge>
  )
}

function ActiveBadge({ value }: { value: string }) {
  return (
    <Badge variant={value === 'Active' ? 'success' : 'secondary'}>{value}</Badge>
  )
}

// =============================================================================
// Component
// =============================================================================

export function ReportsPage() {
  const isDemo = useAuthStore((s) => s.isDemoMode)

  // ---------- filter state ----------
  const now = new Date()
  const defaultFrom = new Date(now.getFullYear(), now.getMonth(), 1)
    .toISOString()
    .split('T')[0]

  const [activeTab, setActiveTab] = useState<ReportTab>('attendance')
  const [dateFrom, setDateFrom] = useState(defaultFrom)
  const [dateTo, setDateTo] = useState(now.toISOString().split('T')[0])
  const [year, setYear] = useState(now.getFullYear())
  const [departmentId, setDepartmentId] = useState<number | undefined>()
  const [status, setStatus] = useState<string | undefined>()
  const [employmentType, setEmploymentType] = useState<string | undefined>()
  const [deptSearch, setDeptSearch] = useState('')

  // ---------- data fetching ----------
  const { data: attendance } = useAttendanceAnalytics(dateFrom, dateTo)
  const { data: leaveAnalytics } = useLeaveAnalytics(year)
  const { data: leaveSummaryApi } = useLeaveSummaryReport(year)

  // These hooks hit the real API. In demo mode they error silently, so we
  // fall back to demo data via useMemo below.
  const { data: employeeRes } = useEmployees({ size: 200 })
  const { data: deptRes } = useDepartments({ size: 100 })

  // ---------- demo-mode fallbacks ----------
  const leaveSummary = useMemo<LeaveSummaryReport[]>(
    () => (isDemo ? buildDemoLeaveSummary(year) : (leaveSummaryApi ?? [])),
    [isDemo, leaveSummaryApi, year],
  )

  const allEmployees = useMemo(
    () => (isDemo ? DEMO_EMPLOYEES : (employeeRes?.content ?? [])),
    [isDemo, employeeRes],
  )

  const departmentList = useMemo<Department[]>(
    () => (isDemo ? DEMO_DEPARTMENTS : (deptRes?.content ?? [])),
    [isDemo, deptRes],
  )

  const leaveData = useMemo(
    () => (isDemo ? DEMO_LEAVE_ANALYTICS : leaveAnalytics),
    [isDemo, leaveAnalytics],
  )

  const attendanceData = useMemo(
    () => (isDemo ? DEMO_ATTENDANCE_ANALYTICS : attendance),
    [isDemo, attendance],
  )

  // ---------- attendance report data ----------
  const attendanceRows = useMemo(
    () =>
      (attendanceData?.daily ?? []).map((d) => ({
        date: formatDisplayDate(d.date),
        present: d.present,
        absent: d.absent,
        late: d.late,
        halfDay: d.halfDay,
        onLeave: d.onLeave,
        workFromHome: d.workFromHome,
      })),
    [attendanceData],
  )

  const attendanceTableCols: ReportColumn[] = [
    { header: 'Date', accessor: 'date', className: 'whitespace-nowrap' },
    { header: 'Present', accessor: 'present' },
    { header: 'Absent', accessor: 'absent' },
    { header: 'Late', accessor: 'late' },
    { header: 'Half Day', accessor: 'halfDay' },
    { header: 'On Leave', accessor: 'onLeave' },
    { header: 'WFH', accessor: 'workFromHome' },
  ]

  // ---------- leave report data ----------
  const leaveTypes = useMemo(() => {
    const set = new Set<string>()
    leaveSummary.forEach((r) =>
      Object.keys(r.usedByType ?? {}).forEach((t) => set.add(t)),
    )
    return LEAVE_TYPE_OPTIONS.filter((o) => set.has(o.value)).map((o) => o.value)
  }, [leaveSummary])

  const leaveRows = useMemo(
    () =>
      leaveSummary.map((r) => ({
        employeeName: r.employeeName,
        employeeCode: r.employeeCode,
        departmentName: r.departmentName ?? '—',
        ...Object.fromEntries(leaveTypes.map((t) => [t, r.usedByType?.[t] ?? 0])),
        totalApproved: r.totalApproved,
        totalPending: r.totalPending,
      })),
    [leaveSummary, leaveTypes],
  )

  const leaveExportCols: ExportColumn[] = useMemo(
    () => [
      { header: 'Employee', key: 'employeeName' },
      { header: 'Code', key: 'employeeCode' },
      { header: 'Department', key: 'departmentName' },
      ...leaveTypes.map((t) => ({ header: t, key: t })),
      { header: 'Total Approved', key: 'totalApproved' },
      { header: 'Total Pending', key: 'totalPending' },
    ],
    [leaveTypes],
  )

  const leaveTableCols: ReportColumn[] = useMemo(
    () => [
      { header: 'Employee', accessor: 'employeeName', className: 'whitespace-nowrap' },
      { header: 'Code', accessor: 'employeeCode' },
      { header: 'Department', accessor: 'departmentName' },
      ...leaveTypes.map((t) => ({ header: t, accessor: t })),
      { header: 'Total Approved', accessor: 'totalApproved' },
      { header: 'Total Pending', accessor: 'totalPending' },
    ],
    [leaveTypes],
  )

  // ---------- employee report data ----------
  const employeeRows = useMemo(
    () =>
      allEmployees.map((e) => ({
        employeeCode: e.employeeCode,
        fullName: e.fullName,
        email: e.email,
        departmentName: e.departmentName ?? '—',
        designationName: e.designationName ?? '—',
        status: e.status,
        employmentType: e.employmentType ?? '—',
        dateOfJoining: formatDisplayDate(e.dateOfJoining),
      })),
    [allEmployees],
  )

  const employeeTableCols: ReportColumn[] = [
    { header: 'Code', accessor: 'employeeCode' },
    { header: 'Full Name', accessor: 'fullName', className: 'whitespace-nowrap' },
    { header: 'Email', accessor: 'email' },
    { header: 'Department', accessor: 'departmentName' },
    { header: 'Designation', accessor: 'designationName' },
    {
      header: 'Status',
      accessor: 'status',
      cell: (row: any) => <StatusBadge value={row.status} />,
    },
    { header: 'Type', accessor: 'employmentType' },
    { header: 'Joining Date', accessor: 'dateOfJoining' },
  ]

  // Department distribution pie chart
  const deptDistribution = useMemo(() => {
    const map = new Map<string, number>()
    employeeRows.forEach((emp) => {
      const dept = emp.departmentName
      map.set(dept, (map.get(dept) ?? 0) + 1)
    })
    return Array.from(map.entries()).map(([name, value]) => ({ name, value }))
  }, [employeeRows])

  // Status distribution pie chart
  const statusDistribution = useMemo(() => {
    const map = new Map<string, number>()
    employeeRows.forEach((emp) => {
      map.set(emp.status, (map.get(emp.status) ?? 0) + 1)
    })
    return Array.from(map.entries()).map(([status, count]) => ({ status, count }))
  }, [employeeRows])

  // ---------- department report data ----------
  const departmentRows = useMemo(
    () =>
      departmentList.map((d) => ({
        departmentCode: d.departmentCode,
        name: d.name,
        location: d.location ?? '—',
        employeeCount: d.employeeCount,
        active: d.active ? 'Active' : 'Inactive',
      })),
    [departmentList],
  )

  const departmentTableCols: ReportColumn[] = [
    { header: 'Code', accessor: 'departmentCode' },
    { header: 'Name', accessor: 'name', className: 'whitespace-nowrap' },
    { header: 'Headcount', accessor: 'employeeCount' },
    { header: 'Active', accessor: 'active', cell: (row: any) => <ActiveBadge value={row.active} /> },
  ]

  // ---------- export handlers ----------
  const handleExportExcel = () => {
    const dateStr = `${dateFrom}-to-${dateTo}`
    switch (activeTab) {
      case 'attendance':
        exportToExcel(attendanceRows, ATTENDANCE_EXPORT_COLS, `attendance-report-${dateStr}`)
        break
      case 'leave':
        exportToExcel(leaveRows, leaveExportCols, `leave-report-${year}`)
        break
      case 'employee':
        exportToExcel(employeeRows, EMPLOYEE_EXPORT_COLS, 'employee-report')
        break
      case 'department':
        exportToExcel(departmentRows, DEPARTMENT_EXPORT_COLS, 'department-report')
        break
    }
  }

  const handleExportPdf = () => {
    const dateStr = `${dateFrom} to ${dateTo}`
    switch (activeTab) {
      case 'attendance':
        exportToPdf(attendanceRows, ATTENDANCE_EXPORT_COLS, `Attendance Report (${dateStr})`, `attendance-report-${dateFrom}-to-${dateTo}`)
        break
      case 'leave':
        exportToPdf(leaveRows, leaveExportCols, `Leave Report — ${year}`, `leave-report-${year}`)
        break
      case 'employee':
        exportToPdf(employeeRows, EMPLOYEE_EXPORT_COLS, 'Employee Report', 'employee-report')
        break
      case 'department':
        exportToPdf(departmentRows, DEPARTMENT_EXPORT_COLS, 'Department Report', 'department-report')
        break
    }
  }

  const handleReset = () => {
    const now = new Date()
    setDateFrom(new Date(now.getFullYear(), now.getMonth(), 1).toISOString().split('T')[0])
    setDateTo(now.toISOString().split('T')[0])
    setYear(now.getFullYear())
    setDepartmentId(undefined)
    setStatus(undefined)
    setEmploymentType(undefined)
    setDeptSearch('')
  }

  // ---------- derived KPIs ----------
  const presentRate = attendanceData?.summary.attendanceRate ?? 0
  const totalRecords = attendanceData?.summary.totalRecords ?? 0
  const totalHours = attendanceData?.summary.totalWorkingHours ?? 0

  const totalApprovedDays = useMemo(
    () => leaveSummary.reduce((s, r) => s + r.totalApproved, 0),
    [leaveSummary],
  )
  const totalPendingDays = useMemo(
    () => leaveSummary.reduce((s, r) => s + r.totalPending, 0),
    [leaveSummary],
  )

  const activeCount = useMemo(
    () => employeeRows.filter((e) => e.status === 'ACTIVE').length,
    [employeeRows],
  )

  // =========================================================================
  // Render
  // =========================================================================
  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-3xl font-bold tracking-tight">Reports</h1>
          <p className="text-muted-foreground">
            Analytics and insights for your organization
          </p>
        </div>
        <ExportButtons onExportExcel={handleExportExcel} onExportPdf={handleExportPdf} />
      </div>

      {/* Filters */}
      <ReportFilters
        activeTab={activeTab}
        departments={departmentList}
        dateFrom={dateFrom}
        dateTo={dateTo}
        onDateFromChange={setDateFrom}
        onDateToChange={setDateTo}
        year={year}
        onYearChange={setYear}
        departmentId={departmentId}
        status={status}
        employmentType={employmentType}
        onDepartmentChange={setDepartmentId}
        onStatusChange={setStatus}
        onEmploymentTypeChange={setEmploymentType}
        search={deptSearch}
        onSearchChange={setDeptSearch}
        onReset={handleReset}
      />

      {/* Tabbed report content */}
      <Tabs value={activeTab} onValueChange={(v) => setActiveTab(v as ReportTab)}>
        <TabsList className="w-full sm:w-auto">
          <TabsTrigger value="attendance">Attendance</TabsTrigger>
          <TabsTrigger value="leave">Leave</TabsTrigger>
          <TabsTrigger value="employee">Employee</TabsTrigger>
          <TabsTrigger value="department">Department</TabsTrigger>
        </TabsList>

        {/* ===================== Attendance Tab ===================== */}
        <TabsContent value="attendance" className="space-y-6">
          <div className="grid gap-4 md:grid-cols-3">
            <StatCard
              title="Present Rate"
              value={`${presentRate}%`}
              description="Attendance rate for the selected range"
              icon={TrendingUp}
              color="text-green-500"
              bgColor="bg-green-500/10"
              delay={0}
            />
            <StatCard
              title="Total Records"
              value={totalRecords.toLocaleString()}
              description="Daily attendance records"
              icon={Users}
              color="text-blue-500"
              bgColor="bg-blue-500/10"
              delay={0.1}
            />
            <StatCard
              title="Total Working Hours"
              value={totalHours.toLocaleString()}
              description="Across all employees"
              icon={Clock}
              color="text-purple-500"
              bgColor="bg-purple-500/10"
              delay={0.2}
            />
          </div>

          <div className="grid gap-6 lg:grid-cols-2">
            <ChartCard
              title="Attendance Trend"
              description="Daily present vs absent"
              delay={0.3}
            >
              <LineChart data={attendanceData?.daily ?? []}>
                <CartesianGrid strokeDasharray="3 3" />
                <XAxis
                  dataKey="date"
                  tickFormatter={(v: string) => v.slice(5)}
                  fontSize={11}
                  tickMargin={4}
                />
                <YAxis fontSize={11} />
                <Tooltip />
                <Legend />
                <Line
                  type="monotone"
                  dataKey="present"
                  stroke={ATTENDANCE_CHART_COLORS.present}
                  name="Present"
                  dot={false}
                  strokeWidth={2}
                />
                <Line
                  type="monotone"
                  dataKey="absent"
                  stroke={ATTENDANCE_CHART_COLORS.absent}
                  name="Absent"
                  dot={false}
                  strokeWidth={2}
                />
              </LineChart>
            </ChartCard>

            <ChartCard
              title="Status Breakdown"
              description="Distribution by attendance status"
              delay={0.4}
            >
              <PieChart>
                <Pie
                  data={(attendanceData?.byStatus ?? []).filter((s) => s.count > 0)}
                  cx="50%"
                  cy="50%"
                  labelLine={false}
                  label={({ name, percent }: { name: string; percent: number }) =>
                    `${name} ${(percent * 100).toFixed(0)}%`
                  }
                  outerRadius={100}
                  dataKey="count"
                  nameKey="status"
                >
                  {(attendanceData?.byStatus ?? []).map((entry, i) => (
                    <Cell
                      key={entry.status}
                      fill={
                        ATTENDANCE_CHART_COLORS[
                          entry.status as keyof typeof ATTENDANCE_CHART_COLORS
                        ] ?? CHART_PALETTE[i % CHART_PALETTE.length]
                      }
                    />
                  ))}
                </Pie>
                <Tooltip />
                <Legend />
              </PieChart>
            </ChartCard>
          </div>

          <motion.div
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.5, delay: 0.5 }}
          >
            <ReportDataTable
              columns={attendanceTableCols}
              data={attendanceRows}
              searchable
              searchPlaceholder="Search by date..."
              emptyMessage="No attendance records for the selected range."
            />
          </motion.div>
        </TabsContent>

        {/* ===================== Leave Tab ===================== */}
        <TabsContent value="leave" className="space-y-6">
          <div className="grid gap-4 md:grid-cols-3">
            <StatCard
              title="Total Approved Days"
              value={totalApprovedDays}
              description="Across all employees"
              icon={TrendingUp}
              color="text-green-500"
              bgColor="bg-green-500/10"
              delay={0}
            />
            <StatCard
              title="Total Pending Days"
              value={totalPendingDays}
              description="Awaiting approval"
              icon={Clock}
              color="text-amber-500"
              bgColor="bg-amber-500/10"
              delay={0.1}
            />
            <StatCard
              title="Employees with Leave"
              value={leaveSummary.length}
              description="In leave summary for this year"
              icon={Users}
              color="text-blue-500"
              bgColor="bg-blue-500/10"
              delay={0.2}
            />
          </div>

          <div className="grid gap-6 lg:grid-cols-2">
            <ChartCard
              title="Leave by Type"
              description="Approved + pending leave days"
              delay={0.3}
            >
              <PieChart>
                <Pie
                  data={leaveData?.byType ?? []}
                  cx="50%"
                  cy="50%"
                  labelLine={false}
                  label={({ label, percent }: { label: string; percent: number }) =>
                    `${label} ${(percent * 100).toFixed(0)}%`
                  }
                  outerRadius={100}
                  dataKey="days"
                  nameKey="label"
                >
                  {(leaveData?.byType ?? []).map((entry, i) => (
                    <Cell
                      key={entry.type}
                      fill={
                        LEAVE_TYPE_CHART_COLORS[entry.type] ??
                        CHART_PALETTE[i % CHART_PALETTE.length]
                      }
                    />
                  ))}
                </Pie>
                <Tooltip />
                <Legend />
              </PieChart>
            </ChartCard>

            <ChartCard
              title="Leave by Month"
              description="Monthly leave consumption"
              delay={0.4}
            >
              <BarChart data={leaveData?.byMonth ?? []}>
                <CartesianGrid strokeDasharray="3 3" />
                <XAxis dataKey="monthLabel" fontSize={11} tickMargin={4} />
                <YAxis fontSize={11} />
                <Tooltip />
                <Bar dataKey="days" fill={CHART_PALETTE[2]} radius={[4, 4, 0, 0]} />
              </BarChart>
            </ChartCard>
          </div>

          <ChartCard
            title="Leave by Department"
            description="Approved vs pending days by department"
            delay={0.5}
          >
            <BarChart data={leaveData?.byDepartment ?? []}>
              <CartesianGrid strokeDasharray="3 3" />
              <XAxis dataKey="name" fontSize={11} tickMargin={4} />
              <YAxis fontSize={11} />
              <Tooltip />
              <Legend />
              <Bar
                dataKey="approvedDays"
                fill={CHART_PALETTE[1]}
                name="Approved"
                radius={[4, 4, 0, 0]}
              />
              <Bar
                dataKey="pendingDays"
                fill={CHART_PALETTE[3]}
                name="Pending"
                radius={[4, 4, 0, 0]}
              />
            </BarChart>
          </ChartCard>

          <motion.div
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.5, delay: 0.6 }}
          >
            <ReportDataTable
              columns={leaveTableCols}
              data={leaveRows}
              searchable
              searchPlaceholder="Search by name, code, or department..."
              emptyMessage="No leave summary records for this year."
            />
          </motion.div>
        </TabsContent>

        {/* ===================== Employee Tab ===================== */}
        <TabsContent value="employee" className="space-y-6">
          <div className="grid gap-4 md:grid-cols-3">
            <StatCard
              title="Total Employees"
              value={employeeRows.length}
              description="All employees in the system"
              icon={Users}
              color="text-blue-500"
              bgColor="bg-blue-500/10"
              delay={0}
            />
            <StatCard
              title="Active Employees"
              value={activeCount}
              description="Currently active"
              icon={UserCheck}
              color="text-green-500"
              bgColor="bg-green-500/10"
              delay={0.1}
            />
            <StatCard
              title="Departments"
              value={departmentList.length}
              description="Distinct departments"
              icon={Building2}
              color="text-purple-500"
              bgColor="bg-purple-500/10"
              delay={0.2}
            />
          </div>

          <div className="grid gap-6 lg:grid-cols-2">
            <ChartCard
              title="Department Distribution"
              description="Employee count by department"
              delay={0.3}
            >
              <PieChart>
                <Pie
                  data={deptDistribution}
                  cx="50%"
                  cy="50%"
                  labelLine={false}
                  label={({ name, percent }: { name: string; percent: number }) =>
                    `${name} ${(percent * 100).toFixed(0)}%`
                  }
                  outerRadius={100}
                  dataKey="value"
                >
                  {deptDistribution.map((_entry, i) => (
                    <Cell key={i} fill={CHART_PALETTE[i % CHART_PALETTE.length]} />
                  ))}
                </Pie>
                <Tooltip />
                <Legend />
              </PieChart>
            </ChartCard>

            <ChartCard
              title="Status Distribution"
              description="Employee count by status"
              delay={0.4}
            >
              <PieChart>
                <Pie
                  data={statusDistribution}
                  cx="50%"
                  cy="50%"
                  labelLine={false}
                  label={({ status, percent }: { status: string; percent: number }) =>
                    `${status} ${(percent * 100).toFixed(0)}%`
                  }
                  outerRadius={100}
                  dataKey="count"
                  nameKey="status"
                >
                  {statusDistribution.map((entry, i) => (
                    <Cell
                      key={entry.status}
                      fill={
                        CHART_PALETTE[i % CHART_PALETTE.length]
                      }
                    />
                  ))}
                </Pie>
                <Tooltip />
                <Legend />
              </PieChart>
            </ChartCard>
          </div>

          <motion.div
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.5, delay: 0.5 }}
          >
            <ReportDataTable
              columns={employeeTableCols}
              data={employeeRows}
              searchable
              searchPlaceholder="Search by name, code, or email..."
              emptyMessage="No employees found."
            />
          </motion.div>
        </TabsContent>

        {/* ===================== Department Tab ===================== */}
        <TabsContent value="department" className="space-y-6">
          <div className="grid gap-4 md:grid-cols-1">
            <StatCard
              title="Total Departments"
              value={departmentList.length}
              description="Organizational units"
              icon={Building2}
              color="text-blue-500"
              bgColor="bg-blue-500/10"
              delay={0}
            />
          </div>

          <ChartCard
            title="Department Headcount"
            description="Employees per department"
            delay={0.1}
          >
            <BarChart data={departmentList.map((d) => ({ name: d.name, count: d.employeeCount }))}>
              <CartesianGrid strokeDasharray="3 3" />
              <XAxis
                dataKey="name"
                fontSize={11}
                tickMargin={4}
                angle={-20}
                textAnchor="end"
                height={60}
              />
              <YAxis fontSize={11} />
              <Tooltip />
              <Bar dataKey="count" fill={CHART_PALETTE[0]} radius={[4, 4, 0, 0]} />
            </BarChart>
          </ChartCard>

          <motion.div
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.5, delay: 0.2 }}
          >
            <ReportDataTable
              columns={departmentTableCols}
              data={departmentRows}
              searchable
              searchPlaceholder="Search by code or name..."
              emptyMessage="No departments found."
            />
          </motion.div>
        </TabsContent>
      </Tabs>
    </div>
  )
}
