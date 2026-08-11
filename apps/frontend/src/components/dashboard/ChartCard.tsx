import type { ReactNode } from 'react'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { ResponsiveContainer } from 'recharts'
import { motion } from 'motion/react'

interface ChartCardProps {
  title: string
  description?: string
  children: ReactNode
  className?: string
  /** Height of the chart container in px (default: 300) */
  height?: number
  delay?: number
}

/**
 * Reusable card wrapper for Recharts charts.
 * Provides title, optional description, and ResponsiveContainer.
 * Matches the pattern used in ReportsPage.
 */
export function ChartCard({
  title,
  description,
  children,
  className,
  height = 300,
  delay = 0,
}: ChartCardProps) {
  return (
    <motion.div
      initial={{ opacity: 0, y: 20 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.5, delay }}
      className={className}
    >
      <Card>
        <CardHeader>
          <CardTitle>{title}</CardTitle>
          {description && <CardDescription>{description}</CardDescription>}
        </CardHeader>
        <CardContent>
          <div style={{ height: `${height}px` }}>
            <ResponsiveContainer width="100%" height="100%">
              {children as any}
            </ResponsiveContainer>
          </div>
        </CardContent>
      </Card>
    </motion.div>
  )
}
