import type { BadgeProps } from '@/components/ui/badge'
import type { LeaveStatus, LeaveType } from '@/types'

// ============================================
// Leave type display helpers
// ============================================
export const LEAVE_TYPE_OPTIONS: { value: LeaveType; label: string }[] = [
  { value: 'CL', label: 'Casual Leave' },
  { value: 'PL', label: 'Privilege Leave' },
  { value: 'SL', label: 'Sick Leave' },
  { value: 'EL', label: 'Earned Leave' },
  { value: 'ML', label: 'Maternity Leave' },
  { value: 'LWP', label: 'Leave Without Pay' },
  { value: 'RH', label: 'Restricted Holiday' },
  { value: 'OPTIONAL', label: 'Optional Holiday' },
]

const LEAVE_TYPE_LABELS: Record<string, string> = Object.fromEntries(
  LEAVE_TYPE_OPTIONS.map((o) => [o.value, o.label])
)

/** Resolve a leave type code (CL, PL, ...) to a human-readable name. */
export function getLeaveTypeLabel(type: string | undefined | null): string {
  if (!type) return '—'
  return LEAVE_TYPE_LABELS[type] ?? type
}

/** Map a leave status to a Badge variant for colored pills. */
export function getLeaveStatusBadge(status: LeaveStatus | string): BadgeProps['variant'] {
  switch (status) {
    case 'APPROVED':
      return 'success'
    case 'PENDING':
      return 'warning'
    case 'REJECTED':
      return 'destructive'
    case 'CANCELLED':
    case 'WITHDRAWN':
      return 'secondary'
    default:
      return 'outline'
  }
}

/** Format an ISO date string (yyyy-mm-dd) as a friendly date. */
export function formatDisplayDate(iso?: string | null): string {
  if (!iso) return '—'
  const d = new Date(`${iso}T00:00:00`)
  if (Number.isNaN(d.getTime())) return iso
  return d.toLocaleDateString(undefined, { year: 'numeric', month: 'short', day: 'numeric' })
}
