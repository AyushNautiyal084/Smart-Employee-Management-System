import { useState, useEffect } from 'react'
import { useAppStore } from '@/stores/employeeStore'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import {
  Select, SelectContent, SelectItem, SelectTrigger, SelectValue,
} from '@/components/ui/select'
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle, DialogTrigger } from '@/components/ui/dialog'
import { Plus, Calendar, Clock, CheckCircle, XCircle, AlertCircle } from 'lucide-react'
import { motion } from 'motion/react'

export function LeavePage() {
  const { leaveRequests, leaveBalances, createLeaveRequest, approveLeaveRequest, rejectLeaveRequest, fetchLeaveRequests } = useAppStore()
  const [activeTab, setActiveTab] = useState<'balance' | 'history' | 'pending'>('balance')
  const [isDialogOpen, setIsDialogOpen] = useState(false)

  // Form state
  const [leaveType, setLeaveType] = useState('')
  const [startDate, setStartDate] = useState('')
  const [endDate, setEndDate] = useState('')
  const [reason, setReason] = useState('')

  useEffect(() => { fetchLeaveRequests() }, [fetchLeaveRequests])

  const handleSubmitLeave = () => {
    if (!leaveType || !startDate || !endDate || !reason) {
      alert('Please fill all fields')
      return
    }
    createLeaveRequest({ leaveType, startDate, endDate, reason })
    setIsDialogOpen(false)
    setLeaveType('')
    setStartDate('')
    setEndDate('')
    setReason('')
  }

  const getStatusBadge = (status: string) => {
    const variants: Record<string, 'default' | 'secondary' | 'destructive' | 'success' | 'warning'> = {
      APPROVED: 'success', PENDING: 'warning', REJECTED: 'destructive', CANCELLED: 'secondary',
    }
    return variants[status] || 'default'
  }

  const getStatusIcon = (status: string) => {
    switch (status) {
      case 'APPROVED': return <CheckCircle className="h-4 w-4 text-green-500" />
      case 'PENDING': return <Clock className="h-4 w-4 text-yellow-500" />
      case 'REJECTED': return <XCircle className="h-4 w-4 text-red-500" />
      default: return <AlertCircle className="h-4 w-4 text-gray-500" />
    }
  }

  const pendingCount = leaveRequests.filter(l => l.status === 'PENDING').length

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-3xl font-bold tracking-tight">Leave Management</h1>
          <p className="text-muted-foreground">Apply for leaves and track your balance</p>
        </div>
        <Dialog open={isDialogOpen} onOpenChange={setIsDialogOpen}>
          <DialogTrigger asChild>
            <Button>
              <Plus className="mr-2 h-4 w-4" />
              Apply for Leave
            </Button>
          </DialogTrigger>
          <DialogContent className="sm:max-w-[425px]">
            <DialogHeader>
              <DialogTitle>Apply for Leave</DialogTitle>
              <DialogDescription>Fill in the details for your leave application</DialogDescription>
            </DialogHeader>
            <div className="grid gap-4 py-4">
              <div className="space-y-2">
                <Label>Leave Type *</Label>
                <Select value={leaveType} onValueChange={setLeaveType}>
                  <SelectTrigger><SelectValue placeholder="Select leave type" /></SelectTrigger>
                  <SelectContent>
                    <SelectItem value="Casual Leave">Casual Leave</SelectItem>
                    <SelectItem value="Sick Leave">Sick Leave</SelectItem>
                    <SelectItem value="Privilege Leave">Privilege Leave</SelectItem>
                    <SelectItem value="Earned Leave">Earned Leave</SelectItem>
                    <SelectItem value="Compensatory Off">Compensatory Off</SelectItem>
                  </SelectContent>
                </Select>
              </div>
              <div className="grid grid-cols-2 gap-4">
                <div className="space-y-2">
                  <Label>Start Date *</Label>
                  <Input type="date" value={startDate} onChange={(e) => setStartDate(e.target.value)} />
                </div>
                <div className="space-y-2">
                  <Label>End Date *</Label>
                  <Input type="date" value={endDate} onChange={(e) => setEndDate(e.target.value)} />
                </div>
              </div>
              <div className="space-y-2">
                <Label>Reason *</Label>
                <textarea
                  className="w-full min-h-[80px] rounded-md border border-input bg-background px-3 py-2 text-sm"
                  placeholder="Enter reason for leave..."
                  value={reason}
                  onChange={(e) => setReason(e.target.value)}
                />
              </div>
            </div>
            <DialogFooter>
              <Button variant="outline" onClick={() => setIsDialogOpen(false)}>Cancel</Button>
              <Button onClick={handleSubmitLeave}>Submit Application</Button>
            </DialogFooter>
          </DialogContent>
        </Dialog>
      </div>

      {/* Balance Cards */}
      <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-5">
        {leaveBalances.map((balance, index) => (
          <motion.div key={balance.type} initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: index * 0.05 }}>
            <Card>
              <CardHeader className="pb-2"><CardTitle className="text-sm font-medium">{balance.type}</CardTitle></CardHeader>
              <CardContent>
                <div className="text-2xl font-bold">{balance.available}</div>
                <p className="text-xs text-muted-foreground">of {balance.total} days</p>
                <div className="mt-2 h-2 bg-muted rounded-full overflow-hidden">
                  <div className="h-full bg-primary rounded-full" style={{ width: `${(balance.used / balance.total) * 100}%` }} />
                </div>
                <p className="text-xs text-muted-foreground mt-1">{balance.used} used, {balance.pending} pending</p>
              </CardContent>
            </Card>
          </motion.div>
        ))}
      </div>

      {/* Tabs */}
      <Card>
        <CardHeader>
          <div className="flex items-center gap-2">
            <Button variant={activeTab === 'balance' ? 'default' : 'ghost'} size="sm" onClick={() => setActiveTab('balance')}>
              <Calendar className="mr-2 h-4 w-4" /> Balance
            </Button>
            <Button variant={activeTab === 'history' ? 'default' : 'ghost'} size="sm" onClick={() => setActiveTab('history')}>
              <Clock className="mr-2 h-4 w-4" /> History
            </Button>
            <Button variant={activeTab === 'pending' ? 'default' : 'ghost'} size="sm" onClick={() => setActiveTab('pending')}>
              Pending {pendingCount > 0 && <Badge className="ml-2" variant="warning">{pendingCount}</Badge>}
            </Button>
          </div>
        </CardHeader>
        <CardContent>
          {activeTab === 'balance' && (
            <Table>
              <TableHeader><TableRow><TableHead>Type</TableHead><TableHead>Total</TableHead><TableHead>Used</TableHead><TableHead>Pending</TableHead><TableHead>Available</TableHead></TableRow></TableHeader>
              <TableBody>
                {leaveBalances.map(b => (
                  <TableRow key={b.type}><TableCell className="font-medium">{b.type}</TableCell><TableCell>{b.total}</TableCell><TableCell>{b.used}</TableCell><TableCell>{b.pending}</TableCell><TableCell className="font-medium">{b.available}</TableCell></TableRow>
                ))}
              </TableBody>
            </Table>
          )}
          {activeTab === 'history' && (
            <Table>
              <TableHeader><TableRow><TableHead>Employee</TableHead><TableHead>Type</TableHead><TableHead>Dates</TableHead><TableHead>Days</TableHead><TableHead>Status</TableHead><TableHead>Reason</TableHead></TableRow></TableHeader>
              <TableBody>
                {leaveRequests.map(lr => (
                  <TableRow key={lr.id}>
                    <TableCell className="font-medium">{lr.employeeName}</TableCell>
                    <TableCell>{lr.leaveType}</TableCell>
                    <TableCell className="text-sm">{lr.startDate} to {lr.endDate}</TableCell>
                    <TableCell>{lr.days}</TableCell>
                    <TableCell><div className="flex items-center gap-2">{getStatusIcon(lr.status)}<Badge variant={getStatusBadge(lr.status)}>{lr.status}</Badge></div></TableCell>
                    <TableCell className="text-sm max-w-[200px] truncate">{lr.reason}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
          {activeTab === 'pending' && (
            <div className="space-y-3">
              {leaveRequests.filter(lr => lr.status === 'PENDING').map(lr => (
                <div key={lr.id} className="flex items-center justify-between p-4 rounded-lg border">
                  <div>
                    <p className="font-medium">{lr.employeeName}</p>
                    <p className="text-sm text-muted-foreground">{lr.leaveType} • {lr.startDate} to {lr.endDate} ({lr.days} days)</p>
                    <p className="text-sm text-muted-foreground mt-1">Reason: {lr.reason}</p>
                  </div>
                  <div className="flex gap-2">
                    <Button size="sm" onClick={() => approveLeaveRequest(lr.id)}>
                      <CheckCircle className="mr-1 h-4 w-4" /> Approve
                    </Button>
                    <Button size="sm" variant="destructive" onClick={() => rejectLeaveRequest(lr.id)}>
                      <XCircle className="mr-1 h-4 w-4" /> Reject
                    </Button>
                  </div>
                </div>
              ))}
              {leaveRequests.filter(lr => lr.status === 'PENDING').length === 0 && (
                <p className="text-center py-8 text-muted-foreground">No pending requests</p>
              )}
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  )
}
