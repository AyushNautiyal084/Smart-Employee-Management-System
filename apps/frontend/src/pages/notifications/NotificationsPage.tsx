import { useState } from 'react'
import {
  Bell, BellOff, CheckCircle2, ChevronLeft, ChevronRight, Loader2,
} from 'lucide-react'
import {
  useNotifications,
  useMarkNotificationAsRead,
  useMarkAllNotificationsAsRead,
} from '@/hooks/useNotifications'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
import { PageLoader } from '@/components/common/LoadingSpinner'
import { motion } from 'motion/react'
import { cn } from '@/lib/utils'
import type { Notification } from '@/types'

const PRIORITY_STYLES: Record<string, string> = {
  URGENT: 'bg-red-100 text-red-700 dark:bg-red-900/40 dark:text-red-300',
  HIGH: 'bg-amber-100 text-amber-700 dark:bg-amber-900/40 dark:text-amber-300',
  NORMAL: '',
  LOW: 'bg-stone-100 text-stone-600 dark:bg-stone-800 dark:text-stone-400',
}

export function NotificationsPage() {
  const [page, setPage] = useState(0)
  const pageSize = 15

  const { data, isLoading } = useNotifications(page, pageSize)
  const markAsRead = useMarkNotificationAsRead()
  const markAllAsRead = useMarkAllNotificationsAsRead()

  const notifications: Notification[] = data?.content ?? []
  const totalPages = data?.totalPages ?? 0
  const totalElements = data?.totalElements ?? 0

  const unreadCount = notifications.filter((n) => n.status === 'UNREAD').length

  const formatTime = (iso?: string) => {
    if (!iso) return ''
    const d = new Date(iso)
    if (Number.isNaN(d.getTime())) return iso
    const now = new Date()
    const diffMs = now.getTime() - d.getTime()
    const diffMin = Math.floor(diffMs / 60_000)
    if (diffMin < 1) return 'Just now'
    if (diffMin < 60) return `${diffMin}m ago`
    const diffHr = Math.floor(diffMin / 60)
    if (diffHr < 24) return `${diffHr}h ago`
    const diffDay = Math.floor(diffHr / 24)
    if (diffDay < 7) return `${diffDay}d ago`
    return d.toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' })
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-3xl font-bold tracking-tight">Notifications</h1>
          <p className="text-muted-foreground">
            {totalElements} notification{totalElements !== 1 && 's'}
            {unreadCount > 0 && ` · ${unreadCount} unread`}
          </p>
        </div>
        {unreadCount > 0 && (
          <Button
            variant="outline"
            onClick={() => markAllAsRead.mutate()}
            disabled={markAllAsRead.isPending}
          >
            {markAllAsRead.isPending ? (
              <Loader2 className="mr-2 h-4 w-4 animate-spin" />
            ) : (
              <CheckCircle2 className="mr-2 h-4 w-4" />
            )}
            Mark all as read
          </Button>
        )}
      </div>

      <Card>
        <CardHeader>
          <CardTitle className="flex items-center gap-2">
            <Bell className="h-5 w-5" />
            Notifications
          </CardTitle>
        </CardHeader>
        <CardContent>
          {isLoading ? (
            <PageLoader message="Loading notifications..." />
          ) : notifications.length === 0 ? (
            <div className="flex flex-col items-center justify-center py-16 gap-3 text-muted-foreground">
              <BellOff className="h-10 w-10" />
              <p className="text-sm">No notifications yet</p>
            </div>
          ) : (
            <>
              <div className="space-y-1">
                {notifications.map((notification) => {
                  const isUnread = notification.status === 'UNREAD'
                  return (
                    <motion.button
                      key={notification.id}
                      initial={{ opacity: 0, y: 8 }}
                      animate={{ opacity: 1, y: 0 }}
                      className={cn(
                        'w-full text-left flex items-start gap-3 p-3 rounded-lg transition-colors border border-transparent',
                        isUnread
                          ? 'bg-primary/5 hover:bg-primary/10 border-primary/20'
                          : 'hover:bg-muted/50 opacity-75'
                      )}
                      onClick={() => {
                        if (isUnread) markAsRead.mutate(notification.id)
                      }}
                    >
                      <div className={cn(
                        'mt-1 h-2.5 w-2.5 rounded-full flex-shrink-0',
                        isUnread ? 'bg-primary' : 'bg-transparent'
                      )} />
                      <div className="flex-1 min-w-0">
                        <div className="flex items-center gap-2">
                          <p className={cn('text-sm font-medium truncate', !isUnread && 'font-normal')}>
                            {notification.title}
                          </p>
                          {notification.priority && notification.priority !== 'NORMAL' && (
                            <Badge
                              className={cn('text-[10px] px-1.5 py-0 h-5 border-0', PRIORITY_STYLES[notification.priority] ?? '')}
                            >
                              {notification.priority}
                            </Badge>
                          )}
                        </div>
                        <p className="text-sm text-muted-foreground mt-0.5 line-clamp-2">{notification.message}</p>
                        <p className="text-xs text-muted-foreground/70 mt-1">{formatTime(notification.createdAt)}</p>
                      </div>
                    </motion.button>
                  )
                })}
              </div>

              {totalPages > 1 && (
                <div className="flex items-center justify-between mt-4 pt-3 border-t">
                  <p className="text-sm text-muted-foreground">
                    Showing {totalElements === 0 ? 0 : page * pageSize + 1} to {Math.min((page + 1) * pageSize, totalElements)} of {totalElements}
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
            </>
          )}
        </CardContent>
      </Card>
    </div>
  )
}
