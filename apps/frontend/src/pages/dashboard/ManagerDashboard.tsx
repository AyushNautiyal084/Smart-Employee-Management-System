import { Link } from 'react-router-dom'
import { Users, Clock, CalendarDays, ClipboardCheck, ArrowRight } from 'lucide-react'
import {
  PieChart, Pie, Cell, Tooltip, Legend,
  LineChart, Line, XAxis, YAxis, CartesianGrid,
} from 'recharts'
import { useManagerDashboardStats, useAttendanceAnalytics, useRecentActivity } from '@/hooks/useDashboard'
import { usePendingApprovals } from '@/hooks/useLeave'
import { StatCard } from '@/components/dashboard/StatCard'
import { ChartCard } from '@/components/dashboard/ChartCard'
import { RecentActivityList } from '@/components/dashboard/RecentActivityList'
import { CHART_PALETTE, ATTENDANCE_CHART_COLORS } from '@/components/dashboard/chartColors'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { motion } from 'motion/react'

export function ManagerDashboard() {
  const { data: stats } = useManagerDashboardStats()
  const { data: attendance } = useAttendanceAnalytics()
  const { data: activities } = useRecentActivity()
  const { data: pendingRes } = usePendingApprovals({ size: 5 })

  const pendingList = pendingRes?.content ?? []

  return (
    <div className="space-y-6">
      {/* KPI row */}
      <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-4">
        <StatCard
          title="Team Size"
          value={stats?.teamSize ?? '—'}
          description="Direct reportees"
          icon={Users}
          color="text-blue-500"
          bgColor="bg-blue-500/10"
          delay={0}
        />
        <StatCard
          title="Present Today"
          value={stats?.presentToday ?? '—'}
          description={`${stats?.teamAttendanceRate ?? 0}% team attendance`}
          icon={Clock}
          color="text-green-500"
          bgColor="bg-green-500/10"
          delay={0.1}
        />
        <StatCard
          title="On Leave Today"
          value={stats?.onLeaveToday ?? '—'}
          description={`${stats?.lateToday ?? 0} late today`}
          icon={CalendarDays}
          color="text-amber-500"
          bgColor="bg-amber-500/10"
          delay={0.2}
        />
        <StatCard
          title="Pending Approvals"
          value={stats?.pendingApprovals ?? '—'}
          description={`${stats?.leaveDaysThisMonth ?? 0} leave days this month`}
          icon={ClipboardCheck}
          color="text-purple-500"
          bgColor="bg-purple-500/10"
          delay={0.3}
        />
      </div>

      {/* Charts row — team attendance trend + status breakdown */}
      <div className="grid gap-6 lg:grid-cols-2">
        <ChartCard
          title="Team Attendance Trend"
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
          title="Team Status Breakdown"
          description="Overall attendance distribution"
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

      {/* Pending approvals */}
      <motion.div
        initial={{ opacity: 0, y: 20 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.5, delay: 0.6 }}
      >
        <Card>
          <CardHeader>
            <div className="flex items-center justify-between">
              <CardTitle>Pending Approvals</CardTitle>
              <Button variant="ghost" size="sm" asChild>
                <Link to="/leave">
                  View All <ArrowRight className="ml-1 h-4 w-4" />
                </Link>
              </Button>
            </div>
          </CardHeader>
          <CardContent>
          {pendingList.length === 0 && (
            <p className="text-sm text-muted-foreground">No pending leave requests</p>
          )}
          {pendingList.length > 0 && (
            <div className="overflow-x-auto">
              <table className="w-full text-sm">
                <thead>
                  <tr className="border-b text-left text-xs text-muted-foreground">
                    <th className="pb-2 pr-4 font-medium">Employee</th>
                    <th className="pb-2 pr-4 font-medium">Type</th>
                    <th className="pb-2 pr-4 font-medium">Start</th>
                    <th className="pb-2 pr-4 font-medium">End</th>
                    <th className="pb-2 font-medium">Days</th>
                  </tr>
                </thead>
                <tbody>
                  {pendingList.map((l) => (
                    <tr key={l.id} className="border-b last:border-0">
                      <td className="py-2 pr-4">{l.employeeName ?? `#${l.employeeId}`}</td>
                      <td className="py-2 pr-4">
                        <span className="inline-flex items-center rounded-full bg-blue-500/10 px-2 py-0.5 text-xs font-medium text-blue-600">
                          {l.leaveType}
                        </span>
                      </td>
                      <td className="py-2 pr-4 whitespace-nowrap">{l.startDate}</td>
                      <td className="py-2 pr-4 whitespace-nowrap">{l.endDate}</td>
                      <td className="py-2 font-medium">{l.totalDays}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
          </CardContent>
        </Card>
      </motion.div>

      {/* Recent team activity */}
      <RecentActivityList
        activities={activities ?? []}
        maxItems={6}
        viewAllLink="/reports"
      />
    </div>
  )
}
