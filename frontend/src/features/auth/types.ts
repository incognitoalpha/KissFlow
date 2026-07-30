export interface User {
  id: string
  email: string
  displayName: string
  role: 'ADMIN' | 'EDITOR' | 'VIEWER'
}

export interface LoginRequest {
  email: string
  password: string
}

export interface RegisterRequest {
  email: string
  password: string
  displayName: string
}

export interface AuthResponse {
  accessToken: string
  refreshToken: string
  user: User
}

export interface RefreshRequest {
  refreshToken: string
}
