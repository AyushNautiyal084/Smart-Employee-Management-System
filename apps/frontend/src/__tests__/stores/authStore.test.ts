import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { useAuthStore } from '@/stores/authStore'
import type { User } from '@/types'

const adminUser: User = {
  id: 1,
  username: 'admin',
  email: 'admin@thdc.co.in',
  employeeId: null,
  firstName: 'System',
  lastName: 'Admin',
  roles: ['ADMIN', 'HR'],
}

function resetStore(): void {
  useAuthStore.setState({
    user: null,
    isAuthenticated: false,
    isLoading: false,
    error: null,
    isDemoMode: false,
  })
}

describe('authStore', () => {
  beforeEach(() => {
    localStorage.clear()
    resetStore()
  })

  afterEach(() => {
    vi.useRealTimers()
    vi.unstubAllGlobals()
  })

  it('has the expected initial state', () => {
    const state = useAuthStore.getState()
    expect(state.user).toBeNull()
    expect(state.isAuthenticated).toBe(false)
    expect(state.isLoading).toBe(false)
    expect(state.error).toBeNull()
    expect(state.isDemoMode).toBe(false)
  })

  describe('login', () => {
    it('sets isLoading during a backend login and succeeds', async () => {
      vi.stubGlobal('fetch', vi.fn((url: string) => {
        if (url.includes('/actuator/health')) {
          return Promise.resolve({ ok: true, json: async () => ({}) })
        }
        if (url.includes('/auth/login')) {
          return Promise.resolve({
            ok: true,
            status: 200,
            json: async () => ({
              success: true,
              message: 'Login successful',
              data: {
                accessToken: 'real-access-token',
                refreshToken: 'real-refresh-token',
                tokenType: 'Bearer',
                expiresIn: 3600,
                user: adminUser,
              },
            }),
          })
        }
        return Promise.resolve({ ok: true, json: async () => ({}) })
      }))

      const loginPromise = useAuthStore.getState().login('admin', 'Admin@123')
      // isLoading is set synchronously before the first await resolves.
      expect(useAuthStore.getState().isLoading).toBe(true)

      await loginPromise

      const state = useAuthStore.getState()
      expect(state.isLoading).toBe(false)
      expect(state.isAuthenticated).toBe(true)
      expect(state.isDemoMode).toBe(false)
      expect(state.error).toBeNull()
      expect(state.user).toEqual(adminUser)
      expect(localStorage.getItem('accessToken')).toBe('real-access-token')
    })

    it('falls back to demo mode when the backend is unreachable', async () => {
      vi.useFakeTimers()
      vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')))

      const loginPromise = useAuthStore.getState().login('admin', 'Admin@123')
      await vi.advanceTimersByTimeAsync(800)
      await loginPromise

      const state = useAuthStore.getState()
      expect(state.isAuthenticated).toBe(true)
      expect(state.isDemoMode).toBe(true)
      expect(state.isLoading).toBe(false)
      expect(state.error).toBeNull()
      expect(state.user?.username).toBe('admin')
      expect(state.user?.roles).toEqual(['ADMIN', 'HR'])
      expect(localStorage.getItem('accessToken')).toBe('demo-token')
      expect(localStorage.getItem('refreshToken')).toBe('demo-refresh-token')
    })

    it('rejects invalid demo credentials when the backend is unreachable', async () => {
      vi.useFakeTimers()
      vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')))

      const loginPromise = useAuthStore.getState().login('admin', 'WrongPass')
      await expect(loginPromise).rejects.toThrow(/Invalid username or password/)

      const state = useAuthStore.getState()
      expect(state.isAuthenticated).toBe(false)
      // isDemoMode is only flipped to true on a *successful* demo login.
      expect(state.isDemoMode).toBe(false)
      expect(state.isLoading).toBe(false)
      expect(state.error).toContain('Invalid username or password')
    })

    it('rejects unknown demo users when the backend is unreachable', async () => {
      vi.useFakeTimers()
      vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')))

      const loginPromise = useAuthStore.getState().login('nobody', 'Whatever@1')
      await expect(loginPromise).rejects.toThrow(/Invalid username or password/)
      expect(useAuthStore.getState().error).toContain('Invalid username or password')
    })

    it('records the API error message when a backend login fails', async () => {
      vi.stubGlobal('fetch', vi.fn((url: string) => {
        if (url.includes('/actuator/health')) {
          return Promise.resolve({ ok: true, json: async () => ({}) })
        }
        if (url.includes('/auth/login')) {
          return Promise.resolve({ ok: false, status: 401, json: async () => ({ message: 'Bad credentials' }) })
        }
        return Promise.resolve({ ok: true, json: async () => ({}) })
      }))

      const loginPromise = useAuthStore.getState().login('admin', 'Admin@123')
      await expect(loginPromise).rejects.toMatchObject({ status: 401 })

      const state = useAuthStore.getState()
      expect(state.isAuthenticated).toBe(false)
      expect(state.isLoading).toBe(false)
      expect(state.error).toBe('Bad credentials')
    })
  })

  describe('logout', () => {
    it('clears the user, auth state, and stored tokens', () => {
      useAuthStore.setState({
        user: adminUser,
        isAuthenticated: true,
        isDemoMode: true,
      })
      localStorage.setItem('accessToken', 'demo-token')
      localStorage.setItem('refreshToken', 'demo-refresh-token')

      useAuthStore.getState().logout()

      const state = useAuthStore.getState()
      expect(state.user).toBeNull()
      expect(state.isAuthenticated).toBe(false)
      expect(state.isDemoMode).toBe(false)
      expect(state.error).toBeNull()
      expect(localStorage.getItem('accessToken')).toBeNull()
      expect(localStorage.getItem('refreshToken')).toBeNull()
    })
  })

  describe('clearError', () => {
    it('resets the error to null', () => {
      useAuthStore.setState({ error: 'Something went wrong' })
      useAuthStore.getState().clearError()
      expect(useAuthStore.getState().error).toBeNull()
    })
  })

  describe('setUser', () => {
    it('updates the current user', () => {
      useAuthStore.getState().setUser(adminUser)
      expect(useAuthStore.getState().user?.username).toBe('admin')

      useAuthStore.getState().setUser(null)
      expect(useAuthStore.getState().user).toBeNull()
    })
  })
})
