import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { apiClient } from '@/services/api'
import type { AttendanceCreateRequest } from '@/types'

// ============================================
// Query Keys
// ============================================
export const attendanceKeys = {
  all: ['attendance'] as const,
  list: (page: number, size: number, date?: string, status?: string) =>
    [...attendanceKeys.all, 'list', { page, size, date, status }] as const,
  mySummary: (from?: string, to?: string) =>
    [...attendanceKeys.all, 'mySummary', { from, to }] as const,
  analytics: (from?: string, to?: string) =>
    [...attendanceKeys.all, 'analytics', { from, to }] as const,
}

// ============================================
// Queries
// ============================================

/** Fetch paginated attendance records with optional date/status filters. */
export function useAttendance(page = 0, size = 20, date?: string, status?: string) {
  return useQuery({
    queryKey: attendanceKeys.list(page, size, date, status),
    queryFn: () => apiClient.getAttendance(page, size, date, status),
    select: (res) => res.data,
    placeholderData: (prev) => prev,
  })
}

/** Fetch the current user's attendance summary over a date range. */
export function useAttendanceMySummary(from?: string, to?: string) {
  return useQuery({
    queryKey: attendanceKeys.mySummary(from, to),
    queryFn: () => apiClient.getAttendanceMySummary(from, to),
    select: (res) => res.data,
    enabled: Boolean(from && to),
    placeholderData: (prev) => prev,
  })
}

/** Fetch attendance analytics (manager/HR view) over a date range. */
export function useAttendanceAnalytics(from?: string, to?: string) {
  return useQuery({
    queryKey: attendanceKeys.analytics(from, to),
    queryFn: () => apiClient.getAttendanceAnalytics(from, to),
    select: (res) => res.data,
    enabled: Boolean(from && to),
    placeholderData: (prev) => prev,
  })
}

// ============================================
// Mutations
// ============================================

/** Record a check-in / check-out (or admin-managed attendance entry). */
export function useMarkAttendance() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: (data: AttendanceCreateRequest) => apiClient.markAttendance(data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: attendanceKeys.all })
    },
  })
}
