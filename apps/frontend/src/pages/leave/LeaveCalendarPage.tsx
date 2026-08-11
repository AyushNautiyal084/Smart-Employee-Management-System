import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
import { PageLoader } from '@/components/common/LoadingSpinner'
import { ChevronLeft, ChevronRight, CalendarDays } from 'lucide-react'
import { useLeaveCalendar } from '@/hooks/useLeave'
import { getLeaveTypeLabel } from '@/lib/leave'
import { cn } from '@/lib/utils'
import type { LeaveCalendarDay } from '@/types'

const WEEKDAYS = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat']

const MONTH_NAMES = [
  'January', 'February', 'March', 'April', 'May', 'June',
  'July', 'August', 'September', 'October', 'November', 'December',
]

// Distinct colors for leave type badges
const LEAVE_BADGE_STYLES: Record<string, string> = {
  CL: 'bg-blue-100 text-blue-700 dark:bg-blue-900/40 dark:text-blue-300',
  PL: 'bg-violet-100 text-violet-700 dark:bg-violet-900/40 dark:text-violet-300',
  SL: 'bg-rose-100 text-rose-700 dark:bg-rose-900/40 dark:text-rose-300',
  EL: 'bg-teal-100 text-teal-700 dark:bg-teal-900/40 dark:text-teal-300',
  ML: 'bg-pink-100 text-pink-700 dark:bg-pink-900/40 dark:text-pink-300',
  LWP: 'bg-stone-100 text-stone-700 dark:bg-stone-800 dark:text-stone-300',
  RH: 'bg-amber-100 text-amber-700 dark:bg-amber-900/40 dark:text-amber-300',
  OPTIONAL: 'bg-lime-100 text-lime-700 dark:bg-lime-900/40 dark:text-lime-300',
}

export function LeaveCalendarPage() {
  const today = new Date()
  const [month, setMonth] = useState(today.getMonth() + 1) // 1-12
  const [year, setYear] = useState(today.getFullYear())

  const { data, isLoading } = useLeaveCalendar(month, year)

  const prevMonth = () => {
    if (month === 1) { setMonth(12); setYear((y) => y - 1) }
    else setMonth((m) => m - 1)
  }
  const nextMonth = () => {
    if (month === 12) { setMonth(1); setYear((y) => y + 1) }
    else setMonth((m) => m + 1)
  }

  // Build a lookup of date -> calendar day
  const dayMap = new Map<string, LeaveCalendarDay>()
  for (const day of data ?? []) {
    dayMap.set(day.date, day)
  }

  // Grid layout: leading blanks + days of the month
  const firstDay = new Date(year, month - 1, 1)
  const daysInMonth = new Date(year, month, 0).getDate()
  const leadingBlanks = firstDay.getDay()
  const totalCells = Math.ceil((leadingBlanks + daysInMonth) / 7) * 7
  const cells: (number | null)[] = Array.from({ length: totalCells }, (_, i) => {
    const dayNum = i - leadingBlanks + 1
    return dayNum >= 1 && dayNum <= daysInMonth ? dayNum : null
  })

  const isToday = (day: number) =>
    day === today.getDate() && month === today.getMonth() + 1 && year === today.getFullYear()

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-3xl font-bold tracking-tight">Leave Calendar</h1>
        <p className="text-muted-foreground">Team-wide view of approved leaves and holidays</p>
      </div>

      <Card>
        <CardHeader className="flex flex-row items-center justify-between space-y-0">
          <CardTitle className="flex items-center gap-2">
            <CalendarDays className="h-5 w-5" />
            {MONTH_NAMES[month - 1]} {year}
          </CardTitle>
          <div className="flex items-center gap-2">
            <Button variant="outline" size="sm" onClick={prevMonth}><ChevronLeft className="h-4 w-4" /></Button>
            <Button variant="outline" size="sm" onClick={() => { setMonth(today.getMonth() + 1); setYear(today.getFullYear()) }}>
              Today
            </Button>
            <Button variant="outline" size="sm" onClick={nextMonth}><ChevronRight className="h-4 w-4" /></Button>
          </div>
        </CardHeader>
        <CardContent>
          {isLoading ? (
            <PageLoader message="Loading calendar..." />
          ) : (
            <>
              {/* Weekday header */}
              <div className="grid grid-cols-7 gap-1 mb-1">
                {WEEKDAYS.map((d) => (
                  <div key={d} className="py-2 text-center text-xs font-semibold text-muted-foreground uppercase tracking-wide">
                    {d}
                  </div>
                ))}
              </div>

              {/* Day grid */}
              <div className="grid grid-cols-7 gap-1">
                {cells.map((dayNum, i) => {
                  if (dayNum === null) return <div key={`blank-${i}`} className="min-h-[90px] rounded-lg bg-muted/30" />
                  const dateStr = `${year}-${String(month).padStart(2, '0')}-${String(dayNum).padStart(2, '0')}`
                  const day = dayMap.get(dateStr)
                  const isWeekend = (leadingBlanks + dayNum - 1) % 7 === 0 || (leadingBlanks + dayNum - 1) % 7 === 6
                  const entries = day?.entries ?? []

                  return (
                    <div
                      key={dateStr}
                      className={cn(
                        'min-h-[90px] rounded-lg border p-1.5 flex flex-col gap-1 transition-colors',
                        day?.isHoliday
                          ? 'border-amber-300 bg-amber-50 dark:border-amber-800 dark:bg-amber-950/30'
                          : isWeekend
                            ? 'border-border bg-muted/40'
                            : 'border-border hover:bg-muted/40'
                      )}
                    >
                      <div className="flex items-center justify-between">
                        <span
                          className={cn(
                            'h-6 w-6 flex items-center justify-center rounded-full text-xs font-medium',
                            isToday(dayNum) ? 'bg-primary text-primary-foreground' : 'text-muted-foreground'
                          )}
                        >
                          {dayNum}
                        </span>
                        {day?.isHoliday && <span title="Holiday" className="text-amber-500">★</span>}
                      </div>

                      {day?.isHoliday && day.holidayName && (
                        <p className="text-[10px] leading-tight font-medium text-amber-700 dark:text-amber-400 truncate" title={day.holidayName}>
                          {day.holidayName}
                        </p>
                      )}

                      <div className="flex flex-col gap-0.5 overflow-hidden">
                        {entries.slice(0, 2).map((e, idx) => (
                          <span
                            key={idx}
                            className={cn(
                              'text-[10px] leading-tight px-1 py-0.5 rounded truncate',
                              LEAVE_BADGE_STYLES[e.leaveType] ?? 'bg-muted text-muted-foreground'
                            )}
                            title={`${e.employeeName} — ${getLeaveTypeLabel(e.leaveType)}${e.isHalfDay ? ' (Half day)' : ''}`}
                          >
                            {e.employeeName}
                          </span>
                        ))}
                        {entries.length > 2 && (
                          <span className="text-[10px] text-muted-foreground px-1">
                            +{entries.length - 2} more
                          </span>
                        )}
                      </div>
                    </div>
                  )
                })}
              </div>

              {/* Legend */}
              <div className="flex flex-wrap items-center gap-4 mt-4 text-xs text-muted-foreground">
                <span className="flex items-center gap-1.5">
                  <span className="h-3 w-3 rounded border border-amber-300 bg-amber-50 dark:bg-amber-950/30" /> Holiday
                </span>
                <span className="flex items-center gap-1.5">
                  <span className="h-3 w-3 rounded bg-muted/60 border border-border" /> Weekend
                </span>
                <span className="flex items-center gap-1.5">
                  <span className="h-3 w-3 rounded-full bg-primary" /> Today
                </span>
              </div>
            </>
          )}
        </CardContent>
      </Card>

      {/* Leave type legend */}
      <div className="flex flex-wrap gap-2">
        {Object.entries(LEAVE_BADGE_STYLES).map(([type, style]) => (
          <Badge key={type} className={cn('border-0', style)}>{getLeaveTypeLabel(type)}</Badge>
        ))}
      </div>
    </div>
  )
}
