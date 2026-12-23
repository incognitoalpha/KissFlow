import { create } from 'zustand'
import { persist } from 'zustand/middleware'
import type { User } from './types'
import { configureAuthHandlers, setAuthToken } from '@/api/client'

interface AuthState {
  user: User | null
  accessToken: string | null
  refreshToken: string | null
  setAuth: (accessToken: string, refreshToken: string, user: User) => void
  clearAuth: () => void
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set) => ({
      user: null,
      accessToken: null,
      refreshToken: null,
      setAuth: (accessToken, refreshToken, user) => {
        setAuthToken(accessToken)
        set({ accessToken, refreshToken, user })
      },
      clearAuth: () => {
        setAuthToken(null)
        set({ user: null, accessToken: null, refreshToken: null })
      },
    }),
    { name: 'auth-storage' }
  )
)

configureAuthHandlers({
  getAccessToken: () => useAuthStore.getState().accessToken,
  getRefreshToken: () => useAuthStore.getState().refreshToken,
  onRefreshed: (auth) => {
    useAuthStore.getState().setAuth(auth.accessToken, auth.refreshToken, auth.user)
  },
  onAuthFailure: () => {
    useAuthStore.getState().clearAuth()
  },
})
