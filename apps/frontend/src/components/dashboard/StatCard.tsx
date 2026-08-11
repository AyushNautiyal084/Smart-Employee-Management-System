import type { LucideIcon } from 'lucide-react'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { motion } from 'motion/react'

interface StatCardProps {
  title: string
  value: string | number
  description?: string
  icon: LucideIcon
  color?: string
  bgColor?: string
  delay?: number
  /** Optional trend badge: +12% or -5% */
  trend?: { value: number; positive?: boolean }
}

/**
 * Reusable KPI stat card with icon, large value, and description.
 * Used across all three dashboard variants.
 */
export function StatCard({
  title,
  value,
  description,
  icon: Icon,
  color = 'text-blue-500',
  bgColor = 'bg-blue-500/10',
  delay = 0,
  trend,
}: StatCardProps) {
  return (
    <motion.div
      initial={{ opacity: 0, y: 20 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.5, delay }}
    >
      <Card className="hover:shadow-md transition-shadow">
        <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
          <CardTitle className="text-sm font-medium">{title}</CardTitle>
          <div className={`p-2 rounded-lg ${bgColor}`}>
            <Icon className={`h-4 w-4 ${color}`} />
          </div>
        </CardHeader>
        <CardContent>
          <div className="flex items-baseline gap-2">
            <span className="text-2xl font-bold">{value}</span>
            {trend && (
              <span
                className={`text-xs font-medium ${
                  trend.positive !== false ? 'text-green-600' : 'text-red-600'
                }`}
              >
                {trend.positive !== false ? '+' : ''}
                {trend.value}%
              </span>
            )}
          </div>
          {description && (
            <p className="text-xs text-muted-foreground mt-1">{description}</p>
          )}
        </CardContent>
      </Card>
    </motion.div>
  )
}
