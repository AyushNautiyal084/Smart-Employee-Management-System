import { create } from 'zustand'
import { persist } from 'zustand/middleware'
import type { User } from '@/types'

// ============================================
// Demo Users (used when backend is not running)
// ============================================
const DEMO_USERS: Record<string, { password: string; user: User }> = {
  admin: {
    password: 'Admin@123',
    user: {
      id: 1,
      username: 'admin',
      email: 'admin@thdc.co.in',
      employeeId: null,
      firstName: 'System',
      lastName: 'Admin',
      roles: ['ADMIN', 'HR'],
    }
  },
  hr: {
    password: 'Hr@123',
    user: {
      id: 2,
      username: 'hr',
      email: 'hr@thdc.co.in',
      employeeId: 1,
      firstName: 'HR',
      lastName: 'Manager',
      roles: ['HR'],
    }
  },
  manager: {
    password: 'Manager@123',
    user: {
      id: 3,
      username: 'manager',
      email: 'manager@thdc.co.in',
      employeeId: 2,
      firstName: 'Team',
      lastName: 'Manager',
      roles: ['MANAGER'],
    }
  },
  employee: {
    password: 'Employee@123',
    user: {
      id: 4,
      username: 'employee',
      email: 'employee@thdc.co.in',
      employeeId: 3,
      firstName: 'John',
      lastName: 'Doe',
      roles: ['EMPLOYEE'],
    }
  }
}

// Check if backend is available
async function isBackendAvailable(): Promise<boolean> {
  try {
    const response = await fetch('http://localhost:8080/actuator/health', {
      method: 'GET',
      signal: AbortSignal.timeout(2000)
    })
    return response.ok
  } catch {
    return false
  }
}

interface AuthState {
  user: User | null
  isAuthenticated: boolean
  isLoading: boolean
  error: string | null
  isDemoMode: boolean
  login: (username: string, password: string) => Promise<void>
  logout: () => void
  clearError: () => void
  setUser: (user: User | null) => void
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set) => ({
      user: null,
      isAuthenticated: false,
      isLoading: false,
      error: null,
      isDemoMode: false,

      login: async (username: string, password: string) => {
        set({ isLoading: true, error: null })

        try {
          // Check if backend is available
          const backendAvailable = await isBackendAvailable()

          if (backendAvailable) {
            // Use real API
            const { apiClient } = await import('@/services/api')
            const response = await apiClient.login({ username, password })
            set({
              user: response.data.user,
              isAuthenticated: true,
              isLoading: false,
              isDemoMode: false,
              error: null
            })
          } else {
            // Use demo mode
            const demoUser = DEMO_USERS[username.toLowerCase()]

            if (!demoUser || demoUser.password !== password) {
              throw new Error('Invalid username or password. Try: admin / Admin@123')
            }

            // Simulate API delay
            await new Promise(resolve => setTimeout(resolve, 800))

            // Store a fake token for demo
            localStorage.setItem('accessToken', 'demo-token')
            localStorage.setItem('refreshToken', 'demo-refresh-token')

            set({
              user: demoUser.user,
              isAuthenticated: true,
              isLoading: false,
              isDemoMode: true,
              error: null
            })
          }
        } catch (error: any) {
          set({
            isLoading: false,
            error: error.message || 'Login failed'
          })
          throw error
        }
      },

      logout: () => {
        localStorage.removeItem('accessToken')
        localStorage.removeItem('refreshToken')
        set({
          user: null,
          isAuthenticated: false,
          error: null,
          isDemoMode: false
        })
      },

      clearError: () => set({ error: null }),

      setUser: (user) => set({ user })
    }),
    {
      name: 'auth-storage',
      partialize: (state) => ({
        user: state.user,
        isAuthenticated: state.isAuthenticated,
        isDemoMode: state.isDemoMode
      })
    }
  )
)
