import { useEffect, useMemo, useState } from 'react'
import {
  Plus, Edit2, Trash2, MoreHorizontal, Loader2, CalendarDays,
} from 'lucide-react'
import {
  useHolidays, useAllHolidays, useCreateHoliday, useUpdateHoliday, useDeleteHoliday,
} from '@/hooks/useHolidays'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Badge } from '@/components/ui/badge'
import {
  Table, TableBody, TableCell, TableHead, TableHeader, TableRow,
} from '@/components/ui/table'
import {
  Select, SelectContent, SelectItem, SelectTrigger, SelectValue,
} from '@/components/ui/select'
import {
  Dialog, DialogContent, DialogHeader, DialogTitle, DialogFooter, DialogClose,
} from '@/components/ui/dialog'
import {
  DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { PageLoader } from '@/components/common/LoadingSpinner'
import { formatDisplayDate } from '@/lib/leave'
import { cn } from '@/lib/utils'
import type { Holiday, HolidayCreateRequest, HolidayType } from '@/types'

const HOLIDAY_TYPE_OPTIONS: { value: HolidayType; label: string }[] = [
  { value: 'PUBLIC', label: 'Public' },
  { value: 'NATIONAL', label: 'National' },
  { value: 'REGIONAL', label: 'Regional' },
  { value: 'OPTIONAL', label: 'Optional' },
]

const HOLIDAY_TYPE_BADGE: Record<HolidayType, string> = {
  PUBLIC: 'bg-emerald-100 text-emerald-700 dark:bg-emerald-900/40 dark:text-emerald-300',
  NATIONAL: 'bg-blue-100 text-blue-700 dark:bg-blue-900/40 dark:text-blue-300',
  REGIONAL: 'bg-violet-100 text-violet-700 dark:bg-violet-900/40 dark:text-violet-300',
  OPTIONAL: 'bg-amber-100 text-amber-700 dark:bg-amber-900/40 dark:text-amber-300',
}

export function HolidaysPage() {
  const currentYear = new Date().getFullYear()
  const [year, setYear] = useState<number>(currentYear)
  const [showDialog, setShowDialog] = useState(false)
  const [editing, setEditing] = useState<Holiday | null>(null)

  const { data: allHolidays, isLoading: loadingAll } = useAllHolidays()
  const { data: holidays, isLoading } = useHolidays(year)

  const createMutation = useCreateHoliday()
  const updateMutation = useUpdateHoliday()
  const deleteMutation = useDeleteHoliday()

  // Year options derived from data (plus current year)
  const yearOptions = useMemo(() => {
    const years = new Set<number>([currentYear])
    for (const h of allHolidays ?? []) years.add(h.year)
    return [...years].sort((a, b) => b - a)
  }, [allHolidays, currentYear])

  // Form state
  const [formName, setFormName] = useState('')
  const [formDate, setFormDate] = useState('')
  const [formType, setFormType] = useState<HolidayType>('PUBLIC')
  const [formDesc, setFormDesc] = useState('')
  const [formRecurring, setFormRecurring] = useState(false)
  const [formError, setFormError] = useState<string | null>(null)

  useEffect(() => {
    if (loadingAll || yearOptions.length > 1) return
    // ensure the selected year exists in options after load
  }, [loadingAll, yearOptions])

  const openCreate = () => {
    setEditing(null)
    setFormName('')
    setFormDate('')
    setFormType('PUBLIC')
    setFormDesc('')
    setFormRecurring(false)
    setFormError(null)
    setShowDialog(true)
  }

  const openEdit = (holiday: Holiday) => {
    setEditing(holiday)
    setFormName(holiday.name)
    setFormDate(holiday.holidayDate)
    setFormType(holiday.holidayType)
    setFormDesc(holiday.description ?? '')
    setFormRecurring(holiday.isRecurring)
    setFormError(null)
    setShowDialog(true)
  }

  const handleSubmit = () => {
    if (!formName.trim() || !formDate) {
      setFormError('Name and date are required.')
      return
    }
    const payload: HolidayCreateRequest = {
      name: formName.trim(),
      holidayDate: formDate,
      holidayType: formType,
      description: formDesc.trim() || undefined,
      isRecurring: formRecurring || undefined,
      year: Number(formDate.slice(0, 4)),
    }
    if (editing) {
      updateMutation.mutate(
        { id: editing.id, data: payload },
        {
          onSuccess: () => setShowDialog(false),
          onError: (err: any) => setFormError(err.message || 'Update failed'),
        }
      )
    } else {
      createMutation.mutate(payload, {
        onSuccess: () => setShowDialog(false),
        onError: (err: any) => setFormError(err.message || 'Create failed'),
      })
    }
  }

  const handleDelete = (holiday: Holiday) => {
    if (window.confirm(`Deactivate "${holiday.name}"?`)) {
      deleteMutation.mutate(holiday.id)
    }
  }

  const saving = createMutation.isPending || updateMutation.isPending

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-3xl font-bold tracking-tight">Holidays</h1>
          <p className="text-muted-foreground">Manage company holidays and observances</p>
        </div>
        <Button onClick={openCreate}><Plus className="mr-2 h-4 w-4" /> Add Holiday</Button>
      </div>

      <Card>
        <CardHeader>
          <div className="flex items-center justify-between">
            <CardTitle className="flex items-center gap-2">
              <CalendarDays className="h-5 w-5" />
              Holiday List
            </CardTitle>
            <div className="w-40">
              <Select value={String(year)} onValueChange={(v) => setYear(Number(v))}>
                <SelectTrigger><SelectValue /></SelectTrigger>
                <SelectContent>
                  {yearOptions.map((y) => (
                    <SelectItem key={y} value={String(y)}>{y}</SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
          </div>
        </CardHeader>
        <CardContent>
          {isLoading ? (
            <PageLoader message="Loading holidays..." />
          ) : (
            <div className="rounded-md border">
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Date</TableHead>
                    <TableHead>Name</TableHead>
                    <TableHead>Type</TableHead>
                    <TableHead>Year</TableHead>
                    <TableHead>Recurring</TableHead>
                    <TableHead className="text-right">Actions</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {holidays?.length === 0 && (
                    <TableRow>
                      <TableCell colSpan={6} className="text-center py-12 text-muted-foreground">
                        No holidays found for {year}
                      </TableCell>
                    </TableRow>
                  )}
                  {holidays?.map((holiday) => (
                    <TableRow key={holiday.id} className="hover:bg-muted/50">
                      <TableCell className="font-medium">{formatDisplayDate(holiday.holidayDate)}</TableCell>
                      <TableCell>{holiday.name}</TableCell>
                      <TableCell>
                        <Badge className={cn('border-0', HOLIDAY_TYPE_BADGE[holiday.holidayType] ?? '')}>
                          {holiday.holidayType}
                        </Badge>
                      </TableCell>
                      <TableCell>{holiday.year}</TableCell>
                      <TableCell>{holiday.isRecurring ? 'Yes' : 'No'}</TableCell>
                      <TableCell className="text-right">
                        <DropdownMenu>
                          <DropdownMenuTrigger asChild>
                            <Button variant="ghost" size="icon"><MoreHorizontal className="h-4 w-4" /></Button>
                          </DropdownMenuTrigger>
                          <DropdownMenuContent align="end">
                            <DropdownMenuItem onClick={() => openEdit(holiday)}>
                              <Edit2 className="mr-2 h-4 w-4" /> Edit
                            </DropdownMenuItem>
                            <DropdownMenuItem className="text-destructive" onClick={() => handleDelete(holiday)}>
                              <Trash2 className="mr-2 h-4 w-4" /> Delete
                            </DropdownMenuItem>
                          </DropdownMenuContent>
                        </DropdownMenu>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </div>
          )}
        </CardContent>
      </Card>

      {/* Create / Edit Dialog */}
      <Dialog open={showDialog} onOpenChange={setShowDialog}>
        <DialogContent className="sm:max-w-md">
          <DialogHeader>
            <DialogTitle>{editing ? 'Edit Holiday' : 'Add Holiday'}</DialogTitle>
          </DialogHeader>
          <div className="space-y-4 py-2">
            {formError && <p className="text-sm text-destructive bg-destructive/10 p-2 rounded">{formError}</p>}
            <div className="space-y-2">
              <Label>Name *</Label>
              <Input value={formName} onChange={(e) => setFormName(e.target.value)} placeholder="e.g. Independence Day" />
            </div>
            <div className="grid grid-cols-2 gap-4">
              <div className="space-y-2">
                <Label>Date *</Label>
                <Input type="date" value={formDate} onChange={(e) => setFormDate(e.target.value)} />
              </div>
              <div className="space-y-2">
                <Label>Type *</Label>
                <Select value={formType} onValueChange={(v) => setFormType(v as HolidayType)}>
                  <SelectTrigger><SelectValue /></SelectTrigger>
                  <SelectContent>
                    {HOLIDAY_TYPE_OPTIONS.map((o) => (
                      <SelectItem key={o.value} value={o.value}>{o.label}</SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>
            </div>
            <div className="space-y-2">
              <Label>Description</Label>
              <Input value={formDesc} onChange={(e) => setFormDesc(e.target.value)} placeholder="Optional description" />
            </div>
            <label className="flex items-center gap-2 text-sm cursor-pointer">
              <input
                type="checkbox"
                checked={formRecurring}
                onChange={(e) => setFormRecurring(e.target.checked)}
                className="h-4 w-4 accent-primary"
              />
              Recurring every year
            </label>
          </div>
          <DialogFooter>
            <DialogClose asChild><Button variant="outline">Cancel</Button></DialogClose>
            <Button onClick={handleSubmit} disabled={saving}>
              {saving ? <Loader2 className="mr-2 h-4 w-4 animate-spin" /> : null}
              {editing ? 'Update' : 'Create'}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  )
}
