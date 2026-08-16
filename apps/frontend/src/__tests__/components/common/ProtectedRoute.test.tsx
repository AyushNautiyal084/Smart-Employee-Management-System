import { describe, it, expect, beforeEach } from 'vitest'
import { render, screen } from '@testing-library/react'
import { MemoryRouter, Routes, Route } from 'react-router-dom'
import { ProtectedRoute } from '@/components/common/ProtectedRoute'
import { useAuthStore } from '@/stores/authStore'

interface RenderOptions {
  initialEntry?: string
  path?: string
  requiredRoles?: string[]
  requiredPermissions?: string[]
}

function renderProtected(options: RenderOptions = {}) {
  const { initialEntry = '/app', path = '/app', requiredRoles, requiredPermissions } = options

  return render(
    <MemoryRouter initialEntries={[initialEntry]}>
      <Routes>
        <Route path="/login" element={<div>Login Page</div>} />
        <Route path="/dashboard" element={<div>Dashboard Page</div>} />
        <Route
          path={path}
          element={
            <ProtectedRoute requiredRoles={requiredRoles} requiredPermissions={requiredPermissions}>
              <div>Protected Content</div>
            </ProtectedRoute>
          }
        />
      </Routes>
    </MemoryRouter>
  )
}

function setAuthState(partial: Partial<ReturnType<typeof useAuthStore.getState>>): void {
  useAuthStore.setState({
    user: null,
    isAuthenticated: false,
    isLoading: false,
    error: null,
    isDemoMode: false,
    ...partial,
  })
}

describe('ProtectedRoute', () => {
  beforeEach(() => {
    setAuthState({})
    localStorage.clear()
  })

  it('renders children when the user is authenticated', () => {
    setAuthState({
      isAuthenticated: true,
      isLoading: false,
      user: { id: 1, username: 'admin', email: 'admin@thdc.co.in', employeeId: null, roles: ['ADMIN'] },
    })

    renderProtected()

    expect(screen.getByText('Protected Content')).toBeInTheDocument()
    expect(screen.queryByText('Login Page')).not.toBeInTheDocument()
  })

  it('redirects to /login when the user is not authenticated', () => {
    renderProtected()

    expect(screen.getByText('Login Page')).toBeInTheDocument()
    expect(screen.queryByText('Protected Content')).not.toBeInTheDocument()
  })

  it('redirects to /login when authenticated but the user object is missing', () => {
    setAuthState({ isAuthenticated: true, isLoading: false, user: null })

    renderProtected()

    expect(screen.getByText('Login Page')).toBeInTheDocument()
  })

  it('shows the loading state while authentication is being checked', () => {
    setAuthState({ isAuthenticated: false, isLoading: true, user: null })

    renderProtected()

    expect(screen.getByText('Checking authentication...')).toBeInTheDocument()
    expect(screen.queryByText('Protected Content')).not.toBeInTheDocument()
    expect(screen.queryByText('Login Page')).not.toBeInTheDocument()
  })

  it('allows access when the user has one of the required roles', () => {
    setAuthState({
      isAuthenticated: true,
      isLoading: false,
      user: { id: 4, username: 'employee', email: 'e@thdc.co.in', employeeId: 3, roles: ['EMPLOYEE'] },
    })

    renderProtected({ path: '/leave', initialEntry: '/leave', requiredRoles: ['EMPLOYEE', 'HR'] })

    expect(screen.getByText('Protected Content')).toBeInTheDocument()
  })

  it('redirects to /dashboard when the user lacks the required role', () => {
    setAuthState({
      isAuthenticated: true,
      isLoading: false,
      user: { id: 4, username: 'employee', email: 'e@thdc.co.in', employeeId: 3, roles: ['EMPLOYEE'] },
    })

    renderProtected({ path: '/admin', initialEntry: '/admin', requiredRoles: ['ADMIN'] })

    expect(screen.getByText('Dashboard Page')).toBeInTheDocument()
    expect(screen.queryByText('Protected Content')).not.toBeInTheDocument()
  })
})
