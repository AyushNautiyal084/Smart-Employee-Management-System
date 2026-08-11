import { CalendarDays, Filter, RotateCcw, Search } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import type { EmployeeStatus, EmploymentType } from '@/types'

export type ReportTab = 'attendance' | 'leave' | 'employee' | 'department'

const EMPLOYEE_STATUSES: EmployeeStatus[] = ['ACTIVE', 'INACTIVE', 'ON_LEAVE', 'SUSPENDED', 'TERMINATED', 'RESIGNED']
const EMPLOYMENT_TYPES: EmploymentType[] = ['PERMANENT', 'CONTRACT', 'TEMPORARY', 'INTERN', 'CONSULTANT']

interface ReportFiltersProps {
  activeTab: ReportTab
  /** Departments for the Employee-tab filter dropdown. */
  departments?: { id: number; name: string }[]

  // Attendance filters
  dateFrom?: string
  dateTo?: string
  onDateFromChange?: (v: string) => void
  onDateToChange?: (v: string) => void

  // Leave filter
  year?: number
  onYearChange?: (v: number) => void

  // Employee filters
  departmentId?: number
  status?: string
  employmentType?: string
  onDepartmentChange?: (v: number | undefined) => void
  onStatusChange?: (v: string | undefined) => void
  onEmploymentTypeChange?: (v: string | undefined) => void

  // Department filter
  search?: string
  onSearchChange?: (v: string) => void

  // Common
  onReset?: () => void
}

/**
 * Context-aware filter bar for the Reports page.
 * Only the inputs relevant to the active tab are rendered, keeping the
 * header compact while every tab gets its own filtering surface.
 */
export function ReportFilters({
  activeTab,
  departments = [],
  dateFrom,
  dateTo,
  onDateFromChange,
  onDateToChange,
  year,
  onYearChange,
  departmentId,
  status,
  employmentType,
  onDepartmentChange,
  onStatusChange,
  onEmploymentTypeChange,
  search,
  onSearchChange,
  onReset,
}: ReportFiltersProps) {
  const currentYear = new Date().getFullYear()
  const years = [currentYear - 2, currentYear - 1, currentYear, currentYear + 1]

  return (
    <Card>
      <CardContent className="flex flex-wrap items-end gap-4 pt-6">
        <div className="flex items-center gap-2 text-sm font-medium text-muted-foreground">
          <Filter className="h-4 w-4" />
          Filters
        </div>

        {activeTab === 'attendance' && (
          <>
            <div className="grid gap-1.5">
              <Label htmlFor="report-from" className="text-xs">From</Label>
              <Input
                id="report-from"
                type="date"
                value={dateFrom ?? ''}
                onChange={(e) => onDateFromChange?.(e.target.value)}
                className="w-40"
              />
            </div>
            <div className="grid gap-1.5">
              <Label htmlFor="report-to" className="text-xs">To</Label>
              <Input
                id="report-to"
                type="date"
                value={dateTo ?? ''}
                onChange={(e) => onDateToChange?.(e.target.value)}
                className="w-40"
              />
            </div>
          </>
        )}

        {activeTab === 'leave' && (
          <div className="grid gap-1.5">
            <Label htmlFor="report-year" className="text-xs">Year</Label>
            <Select
              value={year?.toString() ?? String(currentYear)}
              onValueChange={(v) => onYearChange?.(Number(v))}
            >
              <SelectTrigger id="report-year" className="w-40">
                <SelectValue placeholder="Year" />
              </SelectTrigger>
              <SelectContent>
                {years.map((y) => (
                  <SelectItem key={y} value={String(y)}>{y}</SelectItem>
                ))}
              </SelectContent>
            </Select>
          </div>
        )}

        {activeTab === 'employee' && (
          <>
            <div className="grid gap-1.5">
              <Label htmlFor="report-dept" className="text-xs">Department</Label>
              <Select
                value={departmentId ? String(departmentId) : 'all'}
                onValueChange={(v) => onDepartmentChange?.(v === 'all' ? undefined : Number(v))}
              >
                <SelectTrigger id="report-dept" className="w-44">
                  <SelectValue placeholder="Department" />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value="all">All Departments</SelectItem>
                  {departments.map((d) => (
                    <SelectItem key={d.id} value={String(d.id)}>{d.name}</SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
            <div className="grid gap-1.5">
              <Label htmlFor="report-status" className="text-xs">Status</Label>
              <Select
                value={status ?? 'all'}
                onValueChange={(v) => onStatusChange?.(v === 'all' ? undefined : v)}
              >
                <SelectTrigger id="report-status" className="w-40">
                  <SelectValue placeholder="Status" />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value="all">All Statuses</SelectItem>
                  {EMPLOYEE_STATUSES.map((s) => (
                    <SelectItem key={s} value={s}>{s.replace('_', ' ')}</SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
            <div className="grid gap-1.5">
              <Label htmlFor="report-type" className="text-xs">Employment</Label>
              <Select
                value={employmentType ?? 'all'}
                onValueChange={(v) => onEmploymentTypeChange?.(v === 'all' ? undefined : v)}
              >
                <SelectTrigger id="report-type" className="w-40">
                  <SelectValue placeholder="Employment" />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value="all">All Types</SelectItem>
                  {EMPLOYMENT_TYPES.map((t) => (
                    <SelectItem key={t} value={t}>{t}</SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
          </>
        )}

        {activeTab === 'department' && (
          <div className="grid gap-1.5 flex-1 max-w-xs">
            <Label htmlFor="report-dept-search" className="text-xs">Search</Label>
            <div className="relative">
              <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
              <Input
                id="report-dept-search"
                placeholder="Search by name or code..."
                value={search ?? ''}
                onChange={(e) => onSearchChange?.(e.target.value)}
                className="pl-9"
              />
            </div>
          </div>
        )}

        <Button
          variant="ghost"
          size="sm"
          onClick={onReset}
          className="gap-1.5 text-muted-foreground"
        >
          <RotateCcw className="h-3.5 w-3.5" />
          Reset
        </Button>

        {activeTab === 'attendance' && (
          <div className="ml-auto flex items-center gap-1.5 text-xs text-muted-foreground">
            <CalendarDays className="h-4 w-4" />
            Daily attendance for the selected range
          </div>
        )}
      </CardContent>
    </Card>
  )
}
