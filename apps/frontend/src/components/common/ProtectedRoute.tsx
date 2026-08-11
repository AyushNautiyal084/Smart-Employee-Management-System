import { Navigate, useLocation } from 'react-router-dom'
import { useAuthStore } from '@/stores/authStore'
import { PageLoader } from './LoadingSpinner'

interface ProtectedRouteProps {
  children: React.ReactNode
  requiredRoles?: string[]
  requiredPermissions?: string[]
}

export function ProtectedRoute({
  children,
  requiredRoles,
  requiredPermissions
}: ProtectedRouteProps) {
  const { isAuthenticated, isLoading, user } = useAuthStore()
  const location = useLocation()

  // Show loading while checking auth status
  if (isLoading) {
    return <PageLoader message="Checking authentication..." />
  }

  // Redirect to login if not authenticated
  if (!isAuthenticated || !user) {
    return <Navigate to="/login" state={{ from: location }} replace />
  }

  // Role-based access control — redirect to dashboard when the user lacks any required role
  if (requiredRoles?.length && !requiredRoles.some((r) => (user.roles ?? []).includes(r))) {
    return <Navigate to="/dashboard" state={{ from: location }} replace />
  }

  // Permission-based access control — permissions are not modeled on the user yet,
  // so this is reserved for future use once they are added to the auth response.
  if (requiredPermissions?.length) {
    // TODO: enforce once permissions are added to the User type
  }

  return <>{children}</>
}
