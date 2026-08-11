import { Wallet, CheckCircle2, CalendarDays, AlertTriangle } from 'lucide-react'
import {
  BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, Legend,
} from 'recharts'
import { useMyDashboardStats, useAttendanceAnalytics, useRecentActivity } from '@/hooks/useDashboard'
import { useLeaveBalance } from '@/hooks/useLeave'
import { useHolidays } from '@/hooks/useHolidays'
import { StatCard } from '@/components/dashboard/StatCard'
import { ChartCard } from '@/components/dashboard/ChartCard'
import { RecentActivityList } from '@/components/dashboard/RecentActivityList'
import { ATTENDANCE_CHART_COLORS, CHART_PALETTE } from '@/components/dashboard/chartColors'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { motion } from 'motion/react'

export function EmployeeDashboard() {
  const { data: myStats } = useMyDashboardStats()
  const { data: attendance } = useAttendanceAnalytics()
  const { data: leaveBalance } = useLeaveBalance()
  const { data: holidays } = useHolidays()
  const { data: activities } = useRecentActivity()

  const today = new Date()
  today.setHours(0, 0, 0, 0)

  const upcomingHolidays = (holidays ?? [])
    .filter((h) => new Date(h.holidayDate) >= today)
    .sort((a, b) => a.holidayDate.localeCompare(b.holidayDate))
    .slice(0, 5)

  const leaveBalanceData = (leaveBalance ?? []).map((b) => ({
    name: b.leaveTypeName,
    available: b.available,
  }))

  const dailyData = (attendance?.daily ?? []).map((d) => ({
    ...d,
    dateLabel: d.date.slice(5),
  }))

  return (
    <div className="space-y-6">
      {/* KPI row */}
      <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-4">
        <StatCard
          title="My Leave Balance"
          value={myStats?.totalLeaveBalance ?? '—'}
          description={`${myStats?.pendingMyLeaves ?? 0} pending leave requests`}
          icon={Wallet}
          color="text-blue-500"
          bgColor="bg-blue-500/10"
          delay={0}
        />
        <StatCard
          title="Days Present"
          value={myStats?.presentDays ?? '—'}
          description={`${myStats?.attendanceRate ?? 0}% attendance rate`}
          icon={CheckCircle2}
          color="text-green-500"
          bgColor="bg-green-500/10"
          delay={0.1}
        />
        <StatCard
          title="Days on Leave"
          value={myStats?.leaveDays ?? '—'}
          description="This month"
          icon={CalendarDays}
          color="text-amber-500"
          bgColor="bg-amber-500/10"
          delay={0.2}
        />
        <StatCard
          title="Late Days"
          value={myStats?.lateDays ?? '—'}
          description={`${myStats?.workingHoursThisMonth ?? 0}h worked this month`}
          icon={AlertTriangle}
          color="text-purple-500"
          bgColor="bg-purple-500/10"
          delay={0.3}
        />
      </div>

      {/* Charts row — my attendance + leave balance */}
      <div className="grid gap-6 lg:grid-cols-2">
        <ChartCard
          title="My Attendance"
          description="Daily present vs absent (last 30 days)"
          delay={0.4}
        >
          <BarChart data={dailyData}>
            <CartesianGrid strokeDasharray="3 3" />
            <XAxis dataKey="dateLabel" fontSize={11} tickMargin={4} />
            <YAxis fontSize={11} />
            <Tooltip />
            <Legend />
            <Bar dataKey="present" name="Present" fill={ATTENDANCE_CHART_COLORS.present} radius={[4, 4, 0, 0]} />
            <Bar dataKey="absent" name="Absent" fill={ATTENDANCE_CHART_COLORS.absent} radius={[4, 4, 0, 0]} />
            <Bar dataKey="late" name="Late" fill={ATTENDANCE_CHART_COLORS.late} radius={[4, 4, 0, 0]} />
          </BarChart>
        </ChartCard>

        <ChartCard
          title="My Leave Balance by Type"
          description="Days available per leave type"
          delay={0.5}
        >
          <BarChart
            data={leaveBalanceData}
            layout="vertical"
            margin={{ left: 10, right: 20 }}
          >
            <CartesianGrid strokeDasharray="3 3" />
            <XAxis type="number" fontSize={11} />
            <YAxis
              type="category"
              dataKey="name"
              width={90}
              fontSize={11}
              tickMargin={4}
            />
            <Tooltip />
            <Bar dataKey="available" name="Available" fill={CHART_PALETTE[0]} radius={[0, 4, 4, 0]} barSize={18} />
          </BarChart>
        </ChartCard>
      </div>

      {/* Upcoming holidays */}
      <motion.div
        initial={{ opacity: 0, y: 20 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.5, delay: 0.6 }}
      >
        <Card>
          <CardHeader>
            <CardTitle>Upcoming Holidays</CardTitle>
          </CardHeader>
          <CardContent>
            {upcomingHolidays.length === 0 && (
              <p className="text-sm text-muted-foreground">No upcoming holidays</p>
            )}
            {upcomingHolidays.length > 0 && (
              <div className="space-y-3">
                {upcomingHolidays.map((h) => (
                  <div key={h.id} className="flex items-center justify-between gap-4">
                    <div className="min-w-0">
                      <p className="text-sm font-medium truncate">{h.name}</p>
                      <p className="text-xs text-muted-foreground capitalize">{h.holidayType.toLowerCase()}</p>
                    </div>
                    <span className="text-sm text-muted-foreground whitespace-nowrap">
                      {new Date(h.holidayDate).toLocaleDateString(undefined, {
                        weekday: 'short',
                        month: 'short',
                        day: 'numeric',
                      })}
                    </span>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>
      </motion.div>

      {/* Recent activity */}
      <RecentActivityList
        activities={activities ?? []}
        maxItems={6}
        viewAllLink="/notifications"
      />
    </div>
  )
}
