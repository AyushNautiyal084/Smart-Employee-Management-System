import { Users, Clock, CalendarDays, UserPlus } from 'lucide-react'
import {
  PieChart, Pie, Cell, Tooltip, Legend,
  BarChart, Bar, XAxis, YAxis, CartesianGrid,
  LineChart, Line,
} from 'recharts'
import { useDashboardStats, useAttendanceAnalytics, useLeaveAnalytics, useRecentActivity } from '@/hooks/useDashboard'
import { useDepartments } from '@/hooks/useDepartments'
import { StatCard } from '@/components/dashboard/StatCard'
import { ChartCard } from '@/components/dashboard/ChartCard'
import { RecentActivityList } from '@/components/dashboard/RecentActivityList'
import { CHART_PALETTE, ATTENDANCE_CHART_COLORS, LEAVE_TYPE_CHART_COLORS } from '@/components/dashboard/chartColors'

export function HrDashboard() {
  const { data: stats } = useDashboardStats()
  const { data: attendance } = useAttendanceAnalytics()
  const { data: leaveAnalytics } = useLeaveAnalytics()
  const { data: activities } = useRecentActivity()
  const { data: departments } = useDepartments({ size: 100 })

  const deptList = departments?.content ?? []

  return (
    <div className="space-y-6">
      {/* KPI row */}
      <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-4">
        <StatCard
          title="Total Employees"
          value={stats?.totalEmployees ?? '—'}
          description={`${stats?.activeEmployees ?? 0} active`}
          icon={Users}
          color="text-blue-500"
          bgColor="bg-blue-500/10"
          delay={0}
        />
        <StatCard
          title="Present Today"
          value={stats?.presentToday ?? '—'}
          description={`${stats?.attendanceRate ?? 0}% attendance rate`}
          icon={Clock}
          color="text-green-500"
          bgColor="bg-green-500/10"
          delay={0.1}
        />
        <StatCard
          title="On Leave Today"
          value={stats?.onLeaveToday ?? '—'}
          description={`${stats?.pendingApprovals ?? 0} pending approvals`}
          icon={CalendarDays}
          color="text-amber-500"
          bgColor="bg-amber-500/10"
          delay={0.2}
        />
        <StatCard
          title="New Hires (MTD)"
          value={stats?.newHiresThisMonth ?? '—'}
          description={`${stats?.departmentsCount ?? 0} departments`}
          icon={UserPlus}
          color="text-purple-500"
          bgColor="bg-purple-500/10"
          delay={0.3}
        />
      </div>

      {/* Charts row — attendance trend + status pie */}
      <div className="grid gap-6 lg:grid-cols-2">
        <ChartCard
          title="Attendance Trend"
          description="Daily present vs absent (last 30 days)"
          delay={0.4}
        >
          <LineChart data={attendance?.daily ?? []}>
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
          title="Attendance Breakdown"
          description="Overall status distribution"
          delay={0.5}
        >
          <PieChart>
            <Pie
              data={(attendance?.byStatus ?? []).filter((s) => s.count > 0)}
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
              {(attendance?.byStatus ?? []).map((entry, i) => (
                <Cell
                  key={entry.status}
                  fill={ATTENDANCE_CHART_COLORS[entry.status as keyof typeof ATTENDANCE_CHART_COLORS] ?? CHART_PALETTE[i % CHART_PALETTE.length]}
                />
              ))}
            </Pie>
            <Tooltip />
            <Legend />
          </PieChart>
        </ChartCard>
      </div>

      {/* Department headcount + Leave by type */}
      <div className="grid gap-6 lg:grid-cols-2">
        <ChartCard
          title="Department Headcount"
          description="Employees per department"
          delay={0.6}
        >
          <BarChart data={deptList.map((d) => ({ name: d.name, count: d.employeeCount }))}>
            <CartesianGrid strokeDasharray="3 3" />
            <XAxis dataKey="name" fontSize={11} tickMargin={4} angle={-20} textAnchor="end" height={60} />
            <YAxis fontSize={11} />
            <Tooltip />
            <Bar dataKey="count" fill={CHART_PALETTE[0]} radius={[4, 4, 0, 0]} />
          </BarChart>
        </ChartCard>

        <ChartCard
          title="Leave by Type"
          description="Approved + pending leave days"
          delay={0.7}
        >
          <PieChart>
            <Pie
              data={leaveAnalytics?.byType ?? []}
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
              {(leaveAnalytics?.byType ?? []).map((entry, i) => (
                <Cell
                  key={entry.type}
                  fill={LEAVE_TYPE_CHART_COLORS[entry.type] ?? CHART_PALETTE[i % CHART_PALETTE.length]}
                />
              ))}
            </Pie>
            <Tooltip />
            <Legend />
          </PieChart>
        </ChartCard>
      </div>

      {/* Leave by month (full-width) */}
      <ChartCard
        title="Leave by Month"
        description="Monthly leave consumption"
        delay={0.8}
      >
        <BarChart data={leaveAnalytics?.byMonth ?? []}>
          <CartesianGrid strokeDasharray="3 3" />
          <XAxis dataKey="monthLabel" fontSize={11} tickMargin={4} />
          <YAxis fontSize={11} />
          <Tooltip />
          <Bar dataKey="days" fill={CHART_PALETTE[2]} radius={[4, 4, 0, 0]} />
        </BarChart>
      </ChartCard>

      {/* Recent activity */}
      <RecentActivityList
        activities={activities ?? []}
        maxItems={8}
        viewAllLink="/reports"
      />
    </div>
  )
}
