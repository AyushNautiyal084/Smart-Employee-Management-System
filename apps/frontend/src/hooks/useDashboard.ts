import { useQuery } from '@tanstack/react-query'
import { apiClient } from '@/services/api'
import { useAuthStore } from '@/stores/authStore'
import {
  DEMO_DASHBOARD_STATS,
  DEMO_MANAGER_DASHBOARD_STATS,
  DEMO_MY_DASHBOARD_STATS,
  DEMO_RECENT_ACTIVITY,
  DEMO_ATTENDANCE_ANALYTICS,
  DEMO_LEAVE_ANALYTICS,
} from '@/services/demoData'
import type {
  DashboardStats,
  ManagerDashboardStats,
  MyDashboardStats,
  DashboardActivityItem,
  AttendanceAnalytics,
  LeaveAnalytics,
} from '@/types'

// ============================================
// Query Keys
// ============================================
export const dashboardKeys = {
  all: ['dashboard'] as const,
  stats: () => [...dashboardKeys.all, 'stats'] as const,
  managerStats: () => [...dashboardKeys.all, 'manager-stats'] as const,
  myStats: () => [...dashboardKeys.all, 'my-stats'] as const,
  recentActivity: () => [...dashboardKeys.all, 'recent-activity'] as const,
  leaveAnalytics: (year?: number) => [...dashboardKeys.all, 'leave-analytics', year] as const,
  attendanceAnalytics: (from?: string, to?: string) =>
    [...dashboardKeys.all, 'attendance-analytics', from, to] as const,
}

// ============================================
// Role derivation hook
// ============================================
export type DashboardRole = 'hr' | 'manager' | 'employee'

/**
 * Derives the current user's dashboard role from their roles array.
 * - ADMIN / HR → 'hr' (org-wide dashboard)
 * - MANAGER     → 'manager' (team dashboard)
 * - EMPLOYEE    → 'employee' (personal dashboard)
 * - default     → 'employee'
 */
export function useDashboardRole(): DashboardRole {
  const user = useAuthStore((s) => s.user)
  const roles = user?.roles ?? []

  if (roles.includes('ADMIN') || roles.includes('SUPER_ADMIN') || roles.includes('HR')) {
    return 'hr'
  }
  if (roles.includes('MANAGER')) {
    return 'manager'
  }
  return 'employee'
}

// ============================================
// Dashboard stats hooks (role-specific)
// ============================================

/** Org-wide stats — used by HR / Admin dashboard. */
export function useDashboardStats() {
  const isDemo = useAuthStore((s) => s.isDemoMode)
  return useQuery<DashboardStats>({
    queryKey: dashboardKeys.stats(),
    queryFn: async () => {
      const res = await apiClient.getDashboardStats()
      return res.data
    },
    enabled: !isDemo,
    placeholderData: isDemo ? DEMO_DASHBOARD_STATS : undefined,
  })
}

/** Team stats — used by Manager dashboard. */
export function useManagerDashboardStats() {
  const isDemo = useAuthStore((s) => s.isDemoMode)
  return useQuery<ManagerDashboardStats>({
    queryKey: dashboardKeys.managerStats(),
    queryFn: async () => {
      const res = await apiClient.getManagerDashboardStats()
      return res.data
    },
    enabled: !isDemo,
    placeholderData: isDemo ? DEMO_MANAGER_DASHBOARD_STATS : undefined,
  })
}

/** Personal stats — used by Employee dashboard. */
export function useMyDashboardStats() {
  const isDemo = useAuthStore((s) => s.isDemoMode)
  return useQuery<MyDashboardStats>({
    queryKey: dashboardKeys.myStats(),
    queryFn: async () => {
      const res = await apiClient.getMyDashboardStats()
      return res.data
    },
    enabled: !isDemo,
    placeholderData: isDemo ? DEMO_MY_DASHBOARD_STATS : undefined,
  })
}

// ============================================
// Activity feed
// ============================================

/** Recent activity — role-scoped by backend. */
export function useRecentActivity() {
  const isDemo = useAuthStore((s) => s.isDemoMode)
  return useQuery<DashboardActivityItem[]>({
    queryKey: dashboardKeys.recentActivity(),
    queryFn: async () => {
      const res = await apiClient.getRecentActivity()
      return res.data
    },
    enabled: !isDemo,
    placeholderData: isDemo ? DEMO_RECENT_ACTIVITY : undefined,
  })
}

// ============================================
// Leave analytics (org-wide)
// ============================================

/** Leave analytics for a given year. */
export function useLeaveAnalytics(year?: number) {
  const isDemo = useAuthStore((s) => s.isDemoMode)
  return useQuery<LeaveAnalytics>({
    queryKey: dashboardKeys.leaveAnalytics(year),
    queryFn: async () => {
      const res = await apiClient.getLeaveAnalytics(year)
      return res.data
    },
    enabled: !isDemo,
    placeholderData: isDemo ? DEMO_LEAVE_ANALYTICS : undefined,
  })
}

// ============================================
// Attendance analytics
// ============================================

/** Attendance analytics over a date range. */
export function useAttendanceAnalytics(from?: string, to?: string) {
  const isDemo = useAuthStore((s) => s.isDemoMode)
  return useQuery<AttendanceAnalytics>({
    queryKey: dashboardKeys.attendanceAnalytics(from, to),
    queryFn: async () => {
      const res = await apiClient.getAttendanceAnalytics(from, to)
      return res.data
    },
    enabled: !isDemo,
    placeholderData: isDemo ? DEMO_ATTENDANCE_ANALYTICS : undefined,
  })
}
