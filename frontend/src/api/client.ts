import axios, { type AxiosError, type InternalAxiosRequestConfig } from 'axios'
import type { AuthResponse, LoginRequest, RegisterRequest, RefreshRequest } from '@/features/auth/types'

interface AuthHandlers {
  getAccessToken: () => string | null
  getRefreshToken: () => string | null
  onRefreshed: (auth: AuthResponse) => void
  onAuthFailure: () => void
}

let authHandlers: AuthHandlers | null = null
let refreshPromise: Promise<AuthResponse> | null = null

export const configureAuthHandlers = (handlers: AuthHandlers) => {
  authHandlers = handlers
}

const api = axios.create({
  baseURL: '/api',
})

api.interceptors.request.use((config) => {
  const token = authHandlers?.getAccessToken()
  if (token) {
    config.headers.set('Authorization', `Bearer ${token}`)
  }
  return config
})

const refreshAuthToken = (): Promise<AuthResponse> => {
  if (!refreshPromise) {
    const refreshToken = authHandlers?.getRefreshToken()
    if (!refreshToken) {
      return Promise.reject(new Error('No refresh token available'))
    }
    refreshPromise = axios
      .post<AuthResponse>('/api/auth/refresh', { refreshToken })
      .then((response) => {
        authHandlers?.onRefreshed(response.data)
        return response.data
      })
      .finally(() => {
        refreshPromise = null
      })
  }
  return refreshPromise
}

type RetriableConfig = InternalAxiosRequestConfig & { _retry?: boolean }

api.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const original = error.config as RetriableConfig | undefined
    const isAuthRequest = original?.url?.startsWith('/auth/') ?? false
    if (error.response?.status === 401 && original && !isAuthRequest) {
      if (original._retry) {
        authHandlers?.onAuthFailure()
        return Promise.reject(error)
      }
      if (authHandlers?.getRefreshToken()) {
        original._retry = true
        try {
          const refreshed = await refreshAuthToken()
          original.headers.set('Authorization', `Bearer ${refreshed.accessToken}`)
          return api(original)
        } catch {
          authHandlers.onAuthFailure()
        }
      }
    }
    return Promise.reject(error)
  }
)

export const authApi = {
  login: (data: LoginRequest) =>
    api.post<AuthResponse>('/auth/login', data).then(r => r.data),

  register: (data: RegisterRequest) =>
    api.post<AuthResponse>('/auth/register', data).then(r => r.data),

  refresh: (data: RefreshRequest) =>
    api.post<AuthResponse>('/auth/refresh', data).then(r => r.data),
}

export const setAuthToken = (token: string | null) => {
  if (token) {
    api.defaults.headers.common['Authorization'] = `Bearer ${token}`
  } else {
    delete api.defaults.headers.common['Authorization']
  }
}

export default api
