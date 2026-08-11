import { Link } from 'react-router-dom'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { ArrowRight } from 'lucide-react'
import type { DashboardActivityItem } from '@/types'

interface RecentActivityListProps {
  activities: DashboardActivityItem[]
  maxItems?: number
  viewAllLink?: string
}

/** Color map for activity dot backgrounds. */
const COLOR_MAP: Record<string, string> = {
  primary:     'bg-blue-500',
  success:     'bg-green-500',
  warning:     'bg-amber-500',
  destructive: 'bg-red-500',
  muted:       'bg-slate-400',
}

/** Format an ISO timestamp to relative time (e.g., "2 hours ago"). */
function relativeTime(ts: string): string {
  const diff = Date.now() - new Date(ts).getTime()
  const secs = Math.floor(diff / 1000)
  if (secs < 60) return 'just now'
  const mins = Math.floor(secs / 60)
  if (mins < 60) return `${mins}m ago`
  const hrs = Math.floor(mins / 60)
  if (hrs < 24) return `${hrs}h ago`
  const days = Math.floor(hrs / 24)
  return `${days}d ago`
}

/**
 * Renders a list of activity feed items as a card.
 * Each item shows a colored dot, action label, description, and relative timestamp.
 */
export function RecentActivityList({
  activities,
  maxItems = 10,
  viewAllLink,
}: RecentActivityListProps) {
  const visible = activities.slice(0, maxItems)

  return (
    <Card>
      <CardHeader>
        <div className="flex items-center justify-between">
          <CardTitle>Recent Activity</CardTitle>
          {viewAllLink && (
            <Button variant="ghost" size="sm" asChild>
              <Link to={viewAllLink}>
                View All <ArrowRight className="ml-1 h-4 w-4" />
              </Link>
            </Button>
          )}
        </div>
      </CardHeader>
      <CardContent>
        <div className="space-y-4">
          {visible.length === 0 && (
            <p className="text-sm text-muted-foreground">No recent activity</p>
          )}
          {visible.map((item) => (
            <div key={item.id} className="flex items-start gap-3">
              <div
                className={`mt-1.5 h-2 w-2 rounded-full flex-shrink-0 ${
                  COLOR_MAP[item.color ?? ''] ?? 'bg-primary'
                }`}
              />
              <div className="flex-1 min-w-0">
                <p className="text-sm font-medium">{item.action.replace(/_/g, ' ')}</p>
                <p className="text-sm text-muted-foreground truncate">
                  {item.description}
                </p>
              </div>
              <span className="text-xs text-muted-foreground whitespace-nowrap flex-shrink-0">
                {relativeTime(item.timestamp)}
              </span>
            </div>
          ))}
        </div>
      </CardContent>
    </Card>
  )
}
