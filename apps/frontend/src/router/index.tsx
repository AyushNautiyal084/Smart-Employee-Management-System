import { lazy, Suspense } from 'react'
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom'
import { PageLoader } from '@/components/common/LoadingSpinner'
import { ErrorBoundary } from '@/components/common/ErrorBoundary'

// ============================================
// Lazy-loaded route components
// ============================================
const LoginPage = lazy(() => import('@/pages/auth/LoginPage').then(m => ({ default: m.LoginPage })))
const ForgotPasswordPage = lazy(() => import('@/pages/auth/ForgotPasswordPage').then(m => ({ default: m.ForgotPasswordPage })))
const ResetPasswordPage = lazy(() => import('@/pages/auth/ResetPasswordPage').then(m => ({ default: m.ResetPasswordPage })))
const DashboardLayout = lazy(() => import('@/components/layout/DashboardLayout').then(m => ({ default: m.DashboardLayout })))
const DashboardPage = lazy(() => import('@/pages/dashboard/DashboardPage').then(m => ({ default: m.DashboardPage })))
const EmployeeListPage = lazy(() => import('@/pages/employees/EmployeeListPage').then(m => ({ default: m.EmployeeListPage })))
const EmployeeDetailPage = lazy(() => import('@/pages/employees/EmployeeDetailPage').then(m => ({ default: m.EmployeeDetailPage })))
const EmployeeFormPage = lazy(() => import('@/pages/employees/EmployeeFormPage').then(m => ({ default: m.EmployeeFormPage })))
const AttendancePage = lazy(() => import('@/pages/attendance/AttendancePage').then(m => ({ default: m.AttendancePage })))
const LeavePage = lazy(() => import('@/pages/leave/LeavePage').then(m => ({ default: m.LeavePage })))
const LeaveCalendarPage = lazy(() => import('@/pages/leave/LeaveCalendarPage').then(m => ({ default: m.LeaveCalendarPage })))
const HolidaysPage = lazy(() => import('@/pages/leave/HolidaysPage').then(m => ({ default: m.HolidaysPage })))
const NotificationsPage = lazy(() => import('@/pages/notifications/NotificationsPage').then(m => ({ default: m.NotificationsPage })))
const ReportsPage = lazy(() => import('@/pages/reports/ReportsPage').then(m => ({ default: m.ReportsPage })))
const DepartmentListPage = lazy(() => import('@/pages/departments/DepartmentListPage').then(m => ({ default: m.DepartmentListPage })))
const DesignationListPage = lazy(() => import('@/pages/designations/DesignationListPage').then(m => ({ default: m.DesignationListPage })))
const SettingsPage = lazy(() => import('@/pages/settings/SettingsPage').then(m => ({ default: m.SettingsPage })))
const RolePermissionsPage = lazy(() => import('@/pages/settings/RolePermissionsPage').then(m => ({ default: m.RolePermissionsPage })))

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
          <Route path="/reset-password" element={withSuspense(ResetPasswordPage)} />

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
            <Route path="/departments" element={withSuspense(DepartmentListPage)} />
            <Route path="/designations" element={withSuspense(DesignationListPage)} />
            <Route path="/attendance" element={withSuspense(AttendancePage)} />
            <Route path="/leave" element={withSuspense(LeavePage)} />
            <Route path="/leave/calendar" element={withSuspense(LeaveCalendarPage)} />
            <Route path="/leave/holidays" element={withSuspense(HolidaysPage)} />
            <Route path="/notifications" element={withSuspense(NotificationsPage)} />
            <Route path="/reports" element={withSuspense(ReportsPage)} />
            <Route path="/settings" element={withSuspense(SettingsPage)} />
            <Route path="/settings/roles" element={withSuspense(RolePermissionsPage)} />
          </Route>

          {/* Fallback Routes */}
          <Route path="/" element={<Navigate to="/dashboard" replace />} />
          <Route path="*" element={<Navigate to="/dashboard" replace />} />
        </Routes>
      </ErrorBoundary>
    </BrowserRouter>
  )
}
