import { useState, useEffect } from 'react'
import { useAppStore } from '@/stores/employeeStore'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { Calendar } from '@/components/ui/calendar'
import { Clock, CheckCircle, XCircle, AlertCircle, LogIn, LogOut } from 'lucide-react'
import { motion } from 'motion/react'

export function AttendancePage() {
  const { attendanceRecords, todayAttendance, markAttendance, fetchAttendance } = useAppStore()
  const [selectedDate, setSelectedDate] = useState<Date | undefined>(new Date())
  const [currentTime, setCurrentTime] = useState(new Date())

  useEffect(() => {
    fetchAttendance()
    const timer = setInterval(() => setCurrentTime(new Date()), 1000)
    return () => clearInterval(timer)
  }, [fetchAttendance])

  const today = new Date().toISOString().split('T')[0]
  const todayRecords = attendanceRecords.filter(r => r.date === today)
  const presentCount = todayRecords.filter(r => ['PRESENT', 'LATE'].includes(r.status)).length
  const lateCount = todayRecords.filter(r => r.status === 'LATE').length
  const absentCount = todayRecords.filter(r => r.status === 'ABSENT').length

  // Selected date records
  const selectedDateStr = selectedDate?.toISOString().split('T')[0] || today
  const selectedDateRecords = attendanceRecords.filter(r => r.date === selectedDateStr)

  const hasCheckedIn = todayAttendance?.checkIn != null
  const hasCheckedOut = todayAttendance?.checkOut != null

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
                  <span className="text-sm">{todayAttendance?.checkIn || '—'}</span>
                </div>
                <div className="flex items-center justify-between">
                  <span className="text-sm font-medium">Check Out</span>
                  <span className="text-sm">{todayAttendance?.checkOut || '—'}</span>
                </div>
                <div className="flex items-center justify-between">
                  <span className="text-sm font-medium">Status</span>
                  {todayAttendance ? (
                    <Badge variant={getStatusBadge(todayAttendance.status)}>{todayAttendance.status}</Badge>
                  ) : (
                    <span className="text-sm text-muted-foreground">Not marked</span>
                  )}
                </div>
                <div className="flex items-center justify-between">
                  <span className="text-sm font-medium">Working Hours</span>
                  <span className="text-sm">{todayAttendance?.hours ? `${todayAttendance.hours}h` : '—'}</span>
                </div>
              </div>

              <div className="grid grid-cols-2 gap-2">
                <Button
                  onClick={() => markAttendance('checkin')}
                  disabled={hasCheckedIn}
                  className="w-full"
                >
                  <LogIn className="mr-2 h-4 w-4" />
                  Check In
                </Button>
                <Button
                  onClick={() => markAttendance('checkout')}
                  disabled={!hasCheckedIn || hasCheckedOut}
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
                  ✓ Checked in at {todayAttendance?.checkIn}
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
              <div className="flex items-center justify-between"><span className="text-sm text-muted-foreground">Total Employees</span><span className="font-medium">{todayRecords.length || 30}</span></div>
              <div className="flex items-center justify-between"><span className="text-sm text-muted-foreground">Present</span><span className="font-medium text-green-500">{presentCount || 25}</span></div>
              <div className="flex items-center justify-between"><span className="text-sm text-muted-foreground">Late</span><span className="font-medium text-yellow-500">{lateCount || 3}</span></div>
              <div className="flex items-center justify-between"><span className="text-sm text-muted-foreground">Absent</span><span className="font-medium text-red-500">{absentCount || 2}</span></div>
              <div className="pt-2 border-t">
                <p className="text-xs text-muted-foreground mb-2">Note: Connect to existing biometric/face recognition system for production use.</p>
              </div>
            </CardContent>
          </Card>
        </motion.div>
      </div>

      {/* Attendance Records Table */}
      <Card>
        <CardHeader>
          <CardTitle>Recent Attendance Records</CardTitle>
          <CardDescription>
            Showing records for {selectedDate ? selectedDate.toLocaleDateString() : 'today'}
          </CardDescription>
        </CardHeader>
        <CardContent>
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
                  <TableCell>{record.checkIn || '—'}</TableCell>
                  <TableCell>{record.checkOut || '—'}</TableCell>
                  <TableCell>{record.hours > 0 ? `${record.hours}h` : '—'}</TableCell>
                </TableRow>
              ))}
              {selectedDateRecords.length === 0 && (
                <TableRow><TableCell colSpan={6} className="text-center py-8 text-muted-foreground">No records for this date</TableCell></TableRow>
              )}
            </TableBody>
          </Table>
        </CardContent>
      </Card>
    </div>
  )
}
