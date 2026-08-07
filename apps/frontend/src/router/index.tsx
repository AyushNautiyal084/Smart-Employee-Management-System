import { lazy, Suspense } from 'react'
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom'
import { PageLoader } from '@/components/common/LoadingSpinner'
import { ErrorBoundary } from '@/components/common/ErrorBoundary'

// ============================================
// Lazy-loaded route components
// ============================================
const LoginPage = lazy(() => import('@/pages/auth/LoginPage').then(m => ({ default: m.LoginPage })))
const ForgotPasswordPage = lazy(() => import('@/pages/auth/ForgotPasswordPage').then(m => ({ default: m.ForgotPasswordPage })))
const DashboardLayout = lazy(() => import('@/components/layout/DashboardLayout').then(m => ({ default: m.DashboardLayout })))
const DashboardPage = lazy(() => import('@/pages/dashboard/DashboardPage').then(m => ({ default: m.DashboardPage })))
const EmployeeListPage = lazy(() => import('@/pages/employees/EmployeeListPage').then(m => ({ default: m.EmployeeListPage })))
const EmployeeDetailPage = lazy(() => import('@/pages/employees/EmployeeDetailPage').then(m => ({ default: m.EmployeeDetailPage })))
const EmployeeFormPage = lazy(() => import('@/pages/employees/EmployeeFormPage').then(m => ({ default: m.EmployeeFormPage })))
const AttendancePage = lazy(() => import('@/pages/attendance/AttendancePage').then(m => ({ default: m.AttendancePage })))
const LeavePage = lazy(() => import('@/pages/leave/LeavePage').then(m => ({ default: m.LeavePage })))
const ReportsPage = lazy(() => import('@/pages/reports/ReportsPage').then(m => ({ default: m.ReportsPage })))
const SettingsPage = lazy(() => import('@/pages/settings/SettingsPage').then(m => ({ default: m.SettingsPage })))

const ProtectedRoute = lazy(() => import('@/components/common/ProtectedRoute').then(m => ({ default: m.ProtectedRoute })))

function withSuspense(Component: React.ComponentType) {
  return (
    <Suspense fallback={<PageLoader />}>
      <Component />
    </Suspense>
  )
}

export function AppRoutes() {
  return (
    <BrowserRouter>
      <ErrorBoundary>
        <Routes>
          {/* Public Routes */}
          <Route path="/login" element={withSuspense(LoginPage)} />
          <Route path="/forgot-password" element={withSuspense(ForgotPasswordPage)} />

          {/* Protected Routes */}
          <Route
            element={
              <Suspense fallback={<PageLoader />}>
                <ProtectedRoute>
                  <DashboardLayout />
                </ProtectedRoute>
              </Suspense>
            }
          >
            <Route path="/dashboard" element={withSuspense(DashboardPage)} />
            <Route path="/employees" element={withSuspense(EmployeeListPage)} />
            <Route path="/employees/new" element={withSuspense(EmployeeFormPage)} />
            <Route path="/employees/:id" element={withSuspense(EmployeeDetailPage)} />
            <Route path="/employees/:id/edit" element={withSuspense(EmployeeFormPage)} />
            <Route path="/attendance" element={withSuspense(AttendancePage)} />
            <Route path="/leave" element={withSuspense(LeavePage)} />
            <Route path="/reports" element={withSuspense(ReportsPage)} />
            <Route path="/settings" element={withSuspense(SettingsPage)} />
          </Route>

          {/* Fallback Routes */}
          <Route path="/" element={<Navigate to="/dashboard" replace />} />
          <Route path="*" element={<Navigate to="/dashboard" replace />} />
        </Routes>
      </ErrorBoundary>
    </BrowserRouter>
  )
}
