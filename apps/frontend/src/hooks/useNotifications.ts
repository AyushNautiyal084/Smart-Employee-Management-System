import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { apiClient } from '@/services/api'

// ============================================
// Query Keys
// ============================================
export const notificationKeys = {
  all: ['notifications'] as const,
  lists: () => [...notificationKeys.all, 'list'] as const,
  list: (page: number, size: number) => [...notificationKeys.lists(), { page, size }] as const,
  unreadCount: () => [...notificationKeys.all, 'unreadCount'] as const,
}

// ============================================
// Queries
// ============================================

/** Fetch paginated notifications for the current user. */
export function useNotifications(page = 0, size = 20) {
  return useQuery({
    queryKey: notificationKeys.list(page, size),
    queryFn: () => apiClient.getNotifications(page, size),
    select: (res) => res.data,
    placeholderData: (prev) => prev,
  })
}

/** Fetch the unread notification count. */
export function useUnreadNotificationCount() {
  return useQuery({
    queryKey: notificationKeys.unreadCount(),
    queryFn: () => apiClient.getUnreadNotificationCount(),
    select: (res) => res.data.count,
    refetchInterval: 30_000, // poll every 30 seconds
  })
}

// ============================================
// Mutations
// ============================================

/** Mark a single notification as read. */
export function useMarkNotificationAsRead() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: number) => apiClient.markNotificationAsRead(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: notificationKeys.all })
    },
  })
}

/** Mark all notifications as read for the current user. */
export function useMarkAllNotificationsAsRead() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: () => apiClient.markAllNotificationsAsRead(),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: notificationKeys.all })
    },
  })
}
