import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { apiClient } from '@/services/api'
import type {
  LeaveRequestCreateRequest,
  LeaveActionRequest,
  LeaveFilters,
} from '@/types'

// ============================================
// Query Keys
// ============================================
export const leaveKeys = {
  all: ['leave'] as const,
  myLeaves: (filters: LeaveFilters) => [...leaveKeys.all, 'myLeaves', filters] as const,
  teamLeaves: (filters: LeaveFilters) => [...leaveKeys.all, 'teamLeaves', filters] as const,
  pendingApprovals: (filters: LeaveFilters) => [...leaveKeys.all, 'pendingApprovals', filters] as const,
  balance: (year?: number) => [...leaveKeys.all, 'balance', year] as const,
  calendar: (month: number, year: number) => [...leaveKeys.all, 'calendar', { month, year }] as const,
  report: (year?: number) => [...leaveKeys.all, 'report', year] as const,
  reportByDepartment: (departmentId: number, year?: number) =>
    [...leaveKeys.all, 'reportByDepartment', departmentId, year] as const,
}

// ============================================
// Queries
// ============================================

/** Fetch the current user's leave requests. */
export function useMyLeaves(filters: LeaveFilters = {}) {
  return useQuery({
    queryKey: leaveKeys.myLeaves(filters),
    queryFn: () => apiClient.getMyLeaves(filters),
    select: (res) => res.data,
    placeholderData: (prev) => prev,
  })
}

/** Fetch team leave requests (employees reporting to current user). */
export function useTeamLeaves(filters: LeaveFilters = {}) {
  return useQuery({
    queryKey: leaveKeys.teamLeaves(filters),
    queryFn: () => apiClient.getTeamLeaves(filters),
    select: (res) => res.data,
    placeholderData: (prev) => prev,
  })
}

/** Fetch pending approvals for the current user. */
export function usePendingApprovals(filters: LeaveFilters = {}) {
  return useQuery({
    queryKey: leaveKeys.pendingApprovals(filters),
    queryFn: () => apiClient.getPendingApprovals(filters),
    select: (res) => res.data,
    placeholderData: (prev) => prev,
  })
}

/** Fetch leave balance for the current user. */
export function useLeaveBalance(year?: number) {
  return useQuery({
    queryKey: leaveKeys.balance(year),
    queryFn: () => apiClient.getLeaveBalance(year),
    select: (res) => res.data,
  })
}

/** Fetch the leave calendar for a given month/year. */
export function useLeaveCalendar(month: number, year: number) {
  return useQuery({
    queryKey: leaveKeys.calendar(month, year),
    queryFn: () => apiClient.getLeaveCalendar(month, year),
    select: (res) => res.data,
  })
}

/** Fetch leave summary report for all employees. */
export function useLeaveSummaryReport(year?: number) {
  return useQuery({
    queryKey: leaveKeys.report(year),
    queryFn: () => apiClient.getLeaveSummaryReport(year),
    select: (res) => res.data,
  })
}

/** Fetch leave summary report by department. */
export function useLeaveSummaryByDepartment(departmentId: number | undefined, year?: number) {
  return useQuery({
    queryKey: leaveKeys.reportByDepartment(departmentId!, year),
    queryFn: () => apiClient.getLeaveSummaryByDepartment(departmentId!, year),
    enabled: departmentId != null,
    select: (res) => res.data,
  })
}

// ============================================
// Mutations
// ============================================

/** Apply for leave. */
export function useApplyLeave() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (data: LeaveRequestCreateRequest) => apiClient.applyLeave(data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: leaveKeys.all })
    },
  })
}

/** Approve a leave request. */
export function useApproveLeave() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, data }: { id: number; data: LeaveActionRequest }) =>
      apiClient.approveLeaveRequest(id, data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: leaveKeys.all })
    },
  })
}

/** Reject a leave request. */
export function useRejectLeave() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, data }: { id: number; data: LeaveActionRequest }) =>
      apiClient.rejectLeaveRequest(id, data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: leaveKeys.all })
    },
  })
}

/** Cancel the current user's pending leave request. */
export function useCancelLeave() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, reason }: { id: number; reason?: string }) =>
      apiClient.cancelLeaveRequest(id, reason),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: leaveKeys.all })
    },
  })
}
