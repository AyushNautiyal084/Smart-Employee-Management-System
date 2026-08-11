import { useState, useEffect, useMemo } from 'react'
import { useAttendance, useMarkAttendance, useAttendanceMySummary } from '@/hooks/useAttendance'
import { useAuthStore } from '@/stores/authStore'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { Calendar } from '@/components/ui/calendar'
import { Clock, CheckCircle, XCircle, AlertCircle, LogIn, LogOut, Loader2 } from 'lucide-react'
import { motion } from 'motion/react'

const nowTime = (): string => {
  const now = new Date()
  return `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}:${String(now.getSeconds()).padStart(2, '0')}`
}

export function AttendancePage() {
  const user = useAuthStore((s) => s.user)
  const [selectedDate, setSelectedDate] = useState<Date | undefined>(new Date())
  const [currentTime, setCurrentTime] = useState(new Date())

  const { data: paged, isLoading } = useAttendance(0, 100)
  const { data: mySummary, isLoading: summaryLoading } = useAttendanceMySummary(
    new Date().toISOString().split('T')[0],
    new Date().toISOString().split('T')[0],
  )
  const markAttendanceMutation = useMarkAttendance()

  useEffect(() => {
    const timer = setInterval(() => setCurrentTime(new Date()), 1000)
    return () => clearInterval(timer)
  }, [])

  const records = paged?.content ?? []

  const today = new Date().toISOString().split('T')[0]

  // Current user's record for today (used to drive Check In / Check Out buttons)
  const myTodayRecord = useMemo(() => {
    if (!user?.employeeId) return null
    return records.find((r) => r.employeeId === user.employeeId && r.date === today) ?? null
  }, [records, user, today])

  const presentCount = records.filter((r) => r.date === today && ['PRESENT', 'LATE'].includes(r.status)).length
  const lateCount = records.filter((r) => r.date === today && r.status === 'LATE').length
  const absentCount = records.filter((r) => r.date === today && r.status === 'ABSENT').length
  const todayCount = records.filter((r) => r.date === today).length

  const selectedDateStr = selectedDate?.toISOString().split('T')[0] || today
  const selectedDateRecords = records.filter((r) => r.date === selectedDateStr)

  const hasCheckedIn = myTodayRecord?.checkInTime != null
  const hasCheckedOut = myTodayRecord?.checkOutTime != null

  const handleCheckIn = () => {
    markAttendanceMutation.mutate({ checkInTime: nowTime() })
  }

  const handleCheckOut = () => {
    markAttendanceMutation.mutate({ checkOutTime: nowTime() })
  }

  const getStatusIcon = (status: string) => {
    switch (status) {
      case 'PRESENT': return <CheckCircle className="h-4 w-4 text-green-500" />
      case 'LATE': return <AlertCircle className="h-4 w-4 text-yellow-500" />
      case 'ABSENT': return <XCircle className="h-4 w-4 text-red-500" />
      case 'HALF_DAY': return <Clock className="h-4 w-4 text-orange-500" />
      case 'ON_LEAVE': return <AlertCircle className="h-4 w-4 text-blue-500" />
      default: return <Clock className="h-4 w-4 text-gray-500" />
    }
  }

  const getStatusBadge = (status: string) => {
    const map: Record<string, 'default' | 'secondary' | 'destructive' | 'success' | 'warning'> = {
      PRESENT: 'success', LATE: 'warning', ABSENT: 'destructive',
      HALF_DAY: 'default', ON_LEAVE: 'secondary',
    }
    return map[status] || 'default'
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-3xl font-bold tracking-tight">Attendance</h1>
        <p className="text-muted-foreground">
          Track and manage employee attendance • {currentTime.toLocaleTimeString()}
        </p>
      </div>

      <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-3">
        {/* Calendar */}
        <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }}>
          <Card>
            <CardHeader>
              <CardTitle>Calendar</CardTitle>
              <CardDescription>Select a date to view records</CardDescription>
            </CardHeader>
            <CardContent>
              <Calendar mode="single" selected={selectedDate} onSelect={setSelectedDate} className="rounded-md border" />
            </CardContent>
          </Card>
        </motion.div>

        {/* My Attendance */}
        <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: 0.1 }}>
          <Card>
            <CardHeader>
              <CardTitle>My Attendance Today</CardTitle>
              <CardDescription>{new Date().toLocaleDateString('en-US', { weekday: 'long', year: 'numeric', month: 'long', day: 'numeric' })}</CardDescription>
            </CardHeader>
            <CardContent className="space-y-4">
              <div className="p-4 rounded-lg bg-muted space-y-2">
                <div className="flex items-center justify-between">
                  <span className="text-sm font-medium">Check In</span>
                  <span className="text-sm">{myTodayRecord?.checkInTime || '—'}</span>
                </div>
                <div className="flex items-center justify-between">
                  <span className="text-sm font-medium">Check Out</span>
                  <span className="text-sm">{myTodayRecord?.checkOutTime || '—'}</span>
                </div>
                <div className="flex items-center justify-between">
                  <span className="text-sm font-medium">Status</span>
                  {myTodayRecord ? (
                    <Badge variant={getStatusBadge(myTodayRecord.status)}>{myTodayRecord.status}</Badge>
                  ) : (
                    <span className="text-sm text-muted-foreground">Not marked</span>
                  )}
                </div>
                <div className="flex items-center justify-between">
                  <span className="text-sm font-medium">Working Hours</span>
                  <span className="text-sm">{myTodayRecord?.workingHours != null ? `${myTodayRecord.workingHours}h` : '—'}</span>
                </div>
              </div>

              <div className="grid grid-cols-2 gap-2">
                <Button
                  onClick={handleCheckIn}
                  disabled={hasCheckedIn || markAttendanceMutation.isPending}
                  className="w-full"
                >
                  {markAttendanceMutation.isPending ? <Loader2 className="mr-2 h-4 w-4 animate-spin" /> : <LogIn className="mr-2 h-4 w-4" />}
                  Check In
                </Button>
                <Button
                  onClick={handleCheckOut}
                  disabled={!hasCheckedIn || hasCheckedOut || markAttendanceMutation.isPending}
                  variant="outline"
                  className="w-full"
                >
                  <LogOut className="mr-2 h-4 w-4" />
                  Check Out
                </Button>
              </div>

              {!hasCheckedIn && (
                <p className="text-xs text-center text-muted-foreground">
                  Click "Check In" to mark your attendance
                </p>
              )}
              {hasCheckedIn && !hasCheckedOut && (
                <p className="text-xs text-center text-green-500">
                  ✓ Checked in at {myTodayRecord?.checkInTime}
                </p>
              )}
              {summaryLoading && (
                <p className="text-xs text-center text-muted-foreground">Loading summary…</p>
              )}
              {!summaryLoading && mySummary && (
                <p className="text-xs text-center text-muted-foreground">
                  Attendance rate this month: {mySummary.attendanceRate != null ? `${Math.round(mySummary.attendanceRate * 100)}%` : '—'}
                </p>
              )}
            </CardContent>
          </Card>
        </motion.div>

        {/* Today's Summary */}
        <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: 0.2 }}>
          <Card>
            <CardHeader>
              <CardTitle>Today's Overview</CardTitle>
            </CardHeader>
            <CardContent className="space-y-4">
              <div className="flex items-center justify-between"><span className="text-sm text-muted-foreground">Marked Today</span><span className="font-medium">{todayCount}</span></div>
              <div className="flex items-center justify-between"><span className="text-sm text-muted-foreground">Present</span><span className="font-medium text-green-500">{presentCount}</span></div>
              <div className="flex items-center justify-between"><span className="text-sm text-muted-foreground">Late</span><span className="font-medium text-yellow-500">{lateCount}</span></div>
              <div className="flex items-center justify-between"><span className="text-sm text-muted-foreground">Absent</span><span className="font-medium text-red-500">{absentCount}</span></div>
              {isLoading && (
                <p className="pt-2 border-t text-xs text-muted-foreground">Loading attendance data…</p>
              )}
            </CardContent>
          </Card>
        </motion.div>
      </div>

      {/* Attendance Records Table */}
      <Card>
        <CardHeader>
          <CardTitle>Attendance Records</CardTitle>
          <CardDescription>
            Showing records for {selectedDate ? selectedDate.toLocaleDateString() : 'today'}
          </CardDescription>
        </CardHeader>
        <CardContent>
          {isLoading ? (
            <div className="flex justify-center py-12 text-muted-foreground">
              <Loader2 className="h-6 w-6 animate-spin" />
            </div>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Employee</TableHead>
                  <TableHead>Date</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Check In</TableHead>
                  <TableHead>Check Out</TableHead>
                  <TableHead>Hours</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {selectedDateRecords.slice(0, 15).map((record) => (
                  <TableRow key={record.id}>
                    <TableCell className="font-medium">{record.employeeName}</TableCell>
                    <TableCell>{new Date(record.date).toLocaleDateString()}</TableCell>
                    <TableCell>
                      <div className="flex items-center gap-2">
                        {getStatusIcon(record.status)}
                        <Badge variant={getStatusBadge(record.status)}>{record.status}</Badge>
                      </div>
                    </TableCell>
                    <TableCell>{record.checkInTime || '—'}</TableCell>
                    <TableCell>{record.checkOutTime || '—'}</TableCell>
                    <TableCell>{record.workingHours != null && record.workingHours > 0 ? `${record.workingHours}h` : '—'}</TableCell>
                  </TableRow>
                ))}
                {selectedDateRecords.length === 0 && (
                  <TableRow><TableCell colSpan={6} className="text-center py-8 text-muted-foreground">No records for this date</TableCell></TableRow>
                )}
              </TableBody>
            </Table>
          )}
        </CardContent>
      </Card>
    </div>
  )
}
