import axios from 'axios'
import type { LoginRequest, RegisterRequest, AuthResponse, RefreshRequest } from './types'

const api = axios.create({
  baseURL: '/api',
})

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
