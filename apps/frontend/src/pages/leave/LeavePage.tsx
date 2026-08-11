import { useState } from 'react'
import {
  Tabs, TabsContent, TabsList, TabsTrigger,
} from '@/components/ui/tabs'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import {
  Table, TableBody, TableCell, TableHead, TableHeader, TableRow,
} from '@/components/ui/table'
import {
  Select, SelectContent, SelectItem, SelectTrigger, SelectValue,
} from '@/components/ui/select'
import {
  Dialog, DialogContent, DialogHeader, DialogTitle, DialogFooter, DialogClose,
} from '@/components/ui/dialog'
import { PageLoader } from '@/components/common/LoadingSpinner'
import { motion } from 'motion/react'
import {
  CalendarDays, Clock, CheckCircle, XCircle, Ban, Loader2, ChevronLeft, ChevronRight,
} from 'lucide-react'
import {
  useMyLeaves,
  useLeaveBalance,
  usePendingApprovals,
  useApplyLeave,
  useCancelLeave,
  useApproveLeave,
  useRejectLeave,
} from '@/hooks/useLeave'
import { LEAVE_TYPE_OPTIONS, getLeaveStatusBadge, getLeaveTypeLabel, formatDisplayDate } from '@/lib/leave'
import type { LeaveRequest as LeaveRequestType, LeaveType } from '@/types'

const HALF_DAY_OPTIONS = [
  { value: 'FIRST_HALF', label: 'First Half' },
  { value: 'SECOND_HALF', label: 'Second Half' },
]

// ============================================
// Apply Leave form
// ============================================
function ApplyLeaveForm() {
  const applyLeave = useApplyLeave()

  const [leaveType, setLeaveType] = useState<LeaveType>('CL')
  const [startDate, setStartDate] = useState('')
  const [endDate, setEndDate] = useState('')
  const [reason, setReason] = useState('')
  const [isHalfDay, setIsHalfDay] = useState(false)
  const [halfDayType, setHalfDayType] = useState<'FIRST_HALF' | 'SECOND_HALF'>('FIRST_HALF')
  const [contactNumber, setContactNumber] = useState('')
  const [address, setAddress] = useState('')
  const [error, setError] = useState<string | null>(null)

  const reset = () => {
    setLeaveType('CL')
    setStartDate('')
    setEndDate('')
    setReason('')
    setIsHalfDay(false)
    setHalfDayType('FIRST_HALF')
    setContactNumber('')
    setAddress('')
    setError(null)
  }

  const handleSubmit = () => {
    if (!startDate || !endDate) {
      setError('Start date and end date are required.')
      return
    }
    if (startDate > endDate) {
      setError('Start date cannot be after end date.')
      return
    }
    if (isHalfDay && startDate !== endDate) {
      setError('Half-day leave must be for a single day.')
      return
    }

    setError(null)
    applyLeave.mutate(
      {
        leaveTypeId: leaveType,
        startDate,
        endDate,
        reason: reason.trim() || undefined,
        isHalfDay: isHalfDay || undefined,
        halfDayType: isHalfDay ? halfDayType : undefined,
        contactNumber: contactNumber.trim() || undefined,
        addressDuringLeave: address.trim() || undefined,
      },
      { onSuccess: reset }
    )
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>Apply for Leave</CardTitle>
      </CardHeader>
      <CardContent>
        <div className="grid gap-4">
          {error && <p className="text-sm text-destructive bg-destructive/10 p-2 rounded">{error}</p>}
          {applyLeave.isError && (
            <p className="text-sm text-destructive bg-destructive/10 p-2 rounded">
              {(applyLeave.error as any)?.message || 'Failed to submit leave request.'}
            </p>
          )}
          {applyLeave.isSuccess && (
            <p className="text-sm text-emerald-600 bg-emerald-50 dark:bg-emerald-900/20 p-2 rounded">
              Leave request submitted successfully!
            </p>
          )}

          <div className="grid gap-4 md:grid-cols-2">
            <div className="space-y-2">
              <Label>Leave Type *</Label>
              <Select value={leaveType} onValueChange={(v) => setLeaveType(v as LeaveType)}>
                <SelectTrigger><SelectValue /></SelectTrigger>
                <SelectContent>
                  {LEAVE_TYPE_OPTIONS.map((o) => (
                    <SelectItem key={o.value} value={o.value}>{o.label}</SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
            <div className="space-y-2">
              <Label>Reason *</Label>
              <Input
                placeholder="e.g. Family function"
                value={reason}
                onChange={(e) => setReason(e.target.value)}
              />
            </div>
            <div className="space-y-2">
              <Label>Start Date *</Label>
              <Input type="date" value={startDate} onChange={(e) => setStartDate(e.target.value)} />
            </div>
            <div className="space-y-2">
              <Label>End Date *</Label>
              <Input type="date" value={endDate} onChange={(e) => setEndDate(e.target.value)} />
            </div>
            <div className="space-y-2">
              <Label>Contact Number</Label>
              <Input
                placeholder="During leave"
                value={contactNumber}
                onChange={(e) => setContactNumber(e.target.value)}
              />
            </div>
            <div className="space-y-2">
              <Label>Address During Leave</Label>
              <Input
                placeholder="Where you can be reached"
                value={address}
                onChange={(e) => setAddress(e.target.value)}
              />
            </div>
          </div>

          <div className="flex items-center gap-6 rounded-lg border p-3">
            <label className="flex items-center gap-2 text-sm cursor-pointer">
              <input
                type="checkbox"
                checked={isHalfDay}
                onChange={(e) => setIsHalfDay(e.target.checked)}
                className="h-4 w-4 accent-primary"
              />
              Half-day leave
            </label>
            {isHalfDay && (
              <Select value={halfDayType} onValueChange={(v) => setHalfDayType(v as 'FIRST_HALF' | 'SECOND_HALF')}>
                <SelectTrigger className="w-40"><SelectValue /></SelectTrigger>
                <SelectContent>
                  {HALF_DAY_OPTIONS.map((o) => (
                    <SelectItem key={o.value} value={o.value}>{o.label}</SelectItem>
                  ))}
                </SelectContent>
              </Select>
            )}
          </div>

          <div className="flex justify-end gap-2">
            <Button variant="outline" onClick={reset}>Reset</Button>
            <Button onClick={handleSubmit} disabled={applyLeave.isPending}>
              {applyLeave.isPending && <Loader2 className="mr-2 h-4 w-4 animate-spin" />}
              Submit Application
            </Button>
          </div>
        </div>
      </CardContent>
    </Card>
  )
}

// ============================================
// My Leave list
// ============================================
function MyLeaveList() {
  const [page, setPage] = useState(0)
  const { data, isLoading } = useMyLeaves({ page, size: 10, sortBy: 'createdAt', sortDir: 'desc' })
  const cancelLeave = useCancelLeave()

  const leaves = data?.content ?? []
  const totalPages = data?.totalPages ?? 0
  const totalElements = data?.totalElements ?? 0

  const handleCancel = (lr: LeaveRequestType) => {
    if (window.confirm(`Cancel this ${getLeaveTypeLabel(lr.leaveType)} request?`)) {
      cancelLeave.mutate({ id: lr.id })
    }
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>My Leave Requests</CardTitle>
      </CardHeader>
      <CardContent>
        <div className="rounded-md border">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Type</TableHead>
                <TableHead>Dates</TableHead>
                <TableHead>Days</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Reason</TableHead>
                <TableHead className="text-right">Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {isLoading ? (
                <TableRow><TableCell colSpan={6} className="py-8"><PageLoader message="Loading leaves..." /></TableCell></TableRow>
              ) : leaves.length === 0 ? (
                <TableRow><TableCell colSpan={6} className="text-center py-12 text-muted-foreground">No leave requests found</TableCell></TableRow>
              ) : leaves.map((lr, i) => (
                <motion.tr key={lr.id} initial={{ opacity: 0 }} animate={{ opacity: 1 }} transition={{ delay: i * 0.02 }} className="border-b hover:bg-muted/50">
                  <TableCell className="font-medium">{getLeaveTypeLabel(lr.leaveType)}</TableCell>
                  <TableCell className="text-sm">
                    {formatDisplayDate(lr.startDate)}
                    {lr.endDate !== lr.startDate && ` → ${formatDisplayDate(lr.endDate)}`}
                  </TableCell>
                  <TableCell>{lr.totalDays}</TableCell>
                  <TableCell>
                    <Badge variant={getLeaveStatusBadge(lr.status)}>{lr.status}</Badge>
                  </TableCell>
                  <TableCell className="text-sm text-muted-foreground max-w-[220px] truncate">{lr.reason || '—'}</TableCell>
                  <TableCell className="text-right">
                    {lr.status === 'PENDING' && (
                      <Button size="sm" variant="outline" onClick={() => handleCancel(lr)} disabled={cancelLeave.isPending}>
                        <Ban className="mr-1 h-3.5 w-3.5" /> Cancel
                      </Button>
                    )}
                  </TableCell>
                </motion.tr>
              ))}
            </TableBody>
          </Table>
        </div>

        {totalPages > 1 && (
          <div className="flex items-center justify-between mt-4">
            <p className="text-sm text-muted-foreground">
              Showing {totalElements === 0 ? 0 : page * 10 + 1} to {Math.min((page + 1) * 10, totalElements)} of {totalElements}
            </p>
            <div className="flex items-center gap-2">
              <Button variant="outline" size="sm" disabled={page === 0} onClick={() => setPage((p) => Math.max(0, p - 1))}>
                <ChevronLeft className="h-4 w-4" />
              </Button>
              <span className="text-sm">Page {page + 1} of {totalPages}</span>
              <Button variant="outline" size="sm" disabled={page >= totalPages - 1} onClick={() => setPage((p) => Math.min(totalPages - 1, p + 1))}>
                <ChevronRight className="h-4 w-4" />
              </Button>
            </div>
          </div>
        )}
      </CardContent>
    </Card>
  )
}

// ============================================
// Leave Balance
// ============================================
function LeaveBalanceView() {
  const { data, isLoading } = useLeaveBalance()

  if (isLoading) return <PageLoader message="Loading balance..." />
  const balances = data ?? []

  return (
    <div className="space-y-6">
      <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-4">
        {balances.map((balance, index) => {
          const total = balance.openingBalance + balance.credited + balance.carriedForward
          const pct = total > 0 ? Math.min(100, ((balance.used + balance.pending) / total) * 100) : 0
          return (
            <motion.div key={balance.leaveType} initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: index * 0.04 }}>
              <Card>
                <CardHeader className="pb-2">
                  <CardTitle className="text-sm font-medium">{balance.leaveTypeName}</CardTitle>
                </CardHeader>
                <CardContent>
                  <div className="text-3xl font-bold">{balance.available}</div>
                  <p className="text-xs text-muted-foreground">days available</p>
                  <div className="mt-3 h-2 bg-muted rounded-full overflow-hidden">
                    <div className="h-full bg-primary rounded-full" style={{ width: `${pct}%` }} />
                  </div>
                  <p className="text-xs text-muted-foreground mt-1">
                    {balance.used} used · {balance.pending} pending
                  </p>
                </CardContent>
              </Card>
            </motion.div>
          )
        })}
      </div>

      <Card>
        <CardHeader><CardTitle>Balance Details</CardTitle></CardHeader>
        <CardContent>
          <div className="rounded-md border">
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Type</TableHead>
                  <TableHead>Opening</TableHead>
                  <TableHead>Credited</TableHead>
                  <TableHead>Carried Fwd</TableHead>
                  <TableHead>Used</TableHead>
                  <TableHead>Pending</TableHead>
                  <TableHead>Available</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {balances.map((balance) => (
                  <TableRow key={balance.leaveType}>
                    <TableCell className="font-medium">{balance.leaveTypeName}</TableCell>
                    <TableCell>{balance.openingBalance}</TableCell>
                    <TableCell>{balance.credited}</TableCell>
                    <TableCell>{balance.carriedForward}</TableCell>
                    <TableCell>{balance.used}</TableCell>
                    <TableCell>{balance.pending}</TableCell>
                    <TableCell className="font-semibold">{balance.available}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </div>
        </CardContent>
      </Card>
    </div>
  )
}

// ============================================
// Pending Approvals
// ============================================
function PendingApprovalsView() {
  const [page, setPage] = useState(0)
  const { data, isLoading } = usePendingApprovals({ page, size: 10, sortBy: 'createdAt', sortDir: 'asc' })
  const approveLeave = useApproveLeave()
  const rejectLeave = useRejectLeave()

  const [actionTarget, setActionTarget] = useState<LeaveRequestType | null>(null)
  const [actionMode, setActionMode] = useState<'approve' | 'reject'>('approve')
  const [remarks, setRemarks] = useState('')
  const [dialogError, setDialogError] = useState<string | null>(null)

  const leaves = data?.content ?? []
  const totalPages = data?.totalPages ?? 0
  const totalElements = data?.totalElements ?? 0

  const openAction = (lr: LeaveRequestType, mode: 'approve' | 'reject') => {
    setActionTarget(lr)
    setActionMode(mode)
    setRemarks('')
    setDialogError(null)
  }

  const submitAction = () => {
    if (!actionTarget) return
    const payload =
      actionMode === 'approve'
        ? { id: actionTarget.id, data: { approvalRemarks: remarks.trim() || undefined } }
        : { id: actionTarget.id, data: { rejectionReason: remarks.trim() || 'Rejected' } }

    const mutation = actionMode === 'approve' ? approveLeave : rejectLeave
    mutation.mutate(payload, {
      onSuccess: () => {
        setActionTarget(null)
        setRemarks('')
      },
      onError: (err: any) => setDialogError(err.message || 'Action failed'),
    })
  }

  const actionPending = approveLeave.isPending || rejectLeave.isPending

  return (
    <Card>
      <CardHeader>
        <CardTitle>Pending Approvals</CardTitle>
      </CardHeader>
      <CardContent>
        <div className="rounded-md border">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Employee</TableHead>
                <TableHead>Department</TableHead>
                <TableHead>Type</TableHead>
                <TableHead>Dates</TableHead>
                <TableHead>Days</TableHead>
                <TableHead>Reason</TableHead>
                <TableHead className="text-right">Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {isLoading ? (
                <TableRow><TableCell colSpan={7} className="py-8"><PageLoader message="Loading approvals..." /></TableCell></TableRow>
              ) : leaves.length === 0 ? (
                <TableRow><TableCell colSpan={7} className="text-center py-12 text-muted-foreground">No pending approvals</TableCell></TableRow>
              ) : leaves.map((lr, i) => (
                <motion.tr key={lr.id} initial={{ opacity: 0 }} animate={{ opacity: 1 }} transition={{ delay: i * 0.02 }} className="border-b hover:bg-muted/50">
                  <TableCell className="font-medium">{lr.employeeName}</TableCell>
                  <TableCell className="text-sm">{lr.departmentName || '—'}</TableCell>
                  <TableCell className="text-sm">{getLeaveTypeLabel(lr.leaveType)}</TableCell>
                  <TableCell className="text-sm">
                    {formatDisplayDate(lr.startDate)}
                    {lr.endDate !== lr.startDate && ` → ${formatDisplayDate(lr.endDate)}`}
                  </TableCell>
                  <TableCell>{lr.totalDays}</TableCell>
                  <TableCell className="text-sm text-muted-foreground max-w-[220px] truncate">{lr.reason || '—'}</TableCell>
                  <TableCell className="text-right whitespace-nowrap">
                    <Button size="sm" variant="outline" className="mr-2" onClick={() => openAction(lr, 'approve')}>
                      <CheckCircle className="mr-1 h-3.5 w-3.5 text-emerald-500" /> Approve
                    </Button>
                    <Button size="sm" variant="outline" onClick={() => openAction(lr, 'reject')}>
                      <XCircle className="mr-1 h-3.5 w-3.5 text-destructive" /> Reject
                    </Button>
                  </TableCell>
                </motion.tr>
              ))}
            </TableBody>
          </Table>
        </div>

        {totalPages > 1 && (
          <div className="flex items-center justify-between mt-4">
            <p className="text-sm text-muted-foreground">
              Showing {totalElements === 0 ? 0 : page * 10 + 1} to {Math.min((page + 1) * 10, totalElements)} of {totalElements}
            </p>
            <div className="flex items-center gap-2">
              <Button variant="outline" size="sm" disabled={page === 0} onClick={() => setPage((p) => Math.max(0, p - 1))}>
                <ChevronLeft className="h-4 w-4" />
              </Button>
              <span className="text-sm">Page {page + 1} of {totalPages}</span>
              <Button variant="outline" size="sm" disabled={page >= totalPages - 1} onClick={() => setPage((p) => Math.min(totalPages - 1, p + 1))}>
                <ChevronRight className="h-4 w-4" />
              </Button>
            </div>
          </div>
        )}
      </CardContent>

      {/* Approve / Reject Dialog */}
      <Dialog open={actionTarget != null} onOpenChange={(open) => { if (!open) setActionTarget(null) }}>
        <DialogContent className="sm:max-w-md">
          <DialogHeader>
            <DialogTitle>
              {actionMode === 'approve' ? 'Approve Leave Request' : 'Reject Leave Request'}
            </DialogTitle>
          </DialogHeader>
          {actionTarget && (
            <div className="space-y-4 py-2">
              <div className="rounded-lg border p-3 text-sm space-y-1">
                <p><span className="font-medium">{actionTarget.employeeName}</span> — {getLeaveTypeLabel(actionTarget.leaveType)}</p>
                <p className="text-muted-foreground">
                  {formatDisplayDate(actionTarget.startDate)}
                  {actionTarget.endDate !== actionTarget.startDate && ` → ${formatDisplayDate(actionTarget.endDate)}`}
                  {' '}· {actionTarget.totalDays} day(s)
                </p>
                {actionTarget.reason && <p className="text-muted-foreground">Reason: {actionTarget.reason}</p>}
              </div>
              {dialogError && <p className="text-sm text-destructive bg-destructive/10 p-2 rounded">{dialogError}</p>}
              <div className="space-y-2">
                <Label>{actionMode === 'approve' ? 'Approval Remarks' : 'Rejection Reason'} *</Label>
                <textarea
                  className="w-full min-h-[80px] rounded-md border border-input bg-background px-3 py-2 text-sm"
                  placeholder={actionMode === 'approve' ? 'Optional remarks...' : 'Please provide a reason for rejection'}
                  value={remarks}
                  onChange={(e) => setRemarks(e.target.value)}
                />
              </div>
            </div>
          )}
          <DialogFooter>
            <DialogClose asChild><Button variant="outline">Cancel</Button></DialogClose>
            <Button
              variant={actionMode === 'reject' ? 'destructive' : 'default'}
              onClick={submitAction}
              disabled={actionPending || (actionMode === 'reject' && !remarks.trim())}
            >
              {actionPending && <Loader2 className="mr-2 h-4 w-4 animate-spin" />}
              {actionMode === 'approve' ? 'Approve' : 'Reject'}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </Card>
  )
}

// ============================================
// LeavePage shell
// ============================================
export function LeavePage() {
  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-3xl font-bold tracking-tight">Leave Management</h1>
        <p className="text-muted-foreground">Apply for leaves, track balances, and manage approvals</p>
      </div>

      <Tabs defaultValue="apply">
        <TabsList>
          <TabsTrigger value="apply"><CalendarDays className="mr-2 h-4 w-4" /> Apply</TabsTrigger>
          <TabsTrigger value="balance"><Clock className="mr-2 h-4 w-4" /> Balance</TabsTrigger>
          <TabsTrigger value="my-leaves"><Ban className="mr-2 h-4 w-4" /> My Leaves</TabsTrigger>
          <TabsTrigger value="approvals"><CheckCircle className="mr-2 h-4 w-4" /> Approvals</TabsTrigger>
        </TabsList>
        <TabsContent value="apply"><ApplyLeaveForm /></TabsContent>
        <TabsContent value="balance"><LeaveBalanceView /></TabsContent>
        <TabsContent value="my-leaves"><MyLeaveList /></TabsContent>
        <TabsContent value="approvals"><PendingApprovalsView /></TabsContent>
      </Tabs>
    </div>
  )
}
