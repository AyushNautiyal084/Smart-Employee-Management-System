import { useDashboardRole } from '@/hooks/useDashboard'
import { useAuthStore } from '@/stores/authStore'
import { HrDashboard } from './HrDashboard'
import { ManagerDashboard } from './ManagerDashboard'
import { EmployeeDashboard } from './EmployeeDashboard'

const WELCOME_MESSAGES: Record<string, string> = {
  hr: 'Welcome back! Here is an overview of your organization.',
  manager: 'Welcome back! Here is your team at a glance.',
  employee: 'Welcome back! Here is your personal attendance summary.',
}

export function DashboardPage() {
  const role = useDashboardRole()
  const user = useAuthStore((s) => s.user)
  const firstName = user?.firstName ?? user?.username ?? ''

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-3xl font-bold tracking-tight">Dashboard</h1>
        <p className="text-muted-foreground">
          {firstName ? `Welcome back, ${firstName}! ` : ''}
          {WELCOME_MESSAGES[role]}
        </p>
      </div>

      {role === 'hr' && <HrDashboard />}
      {role === 'manager' && <ManagerDashboard />}
      {role === 'employee' && <EmployeeDashboard />}
    </div>
  )
}
