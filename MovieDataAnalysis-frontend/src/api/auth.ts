import { http, unwrapResponse } from '@/api/http'
import type {
  AuthUserVO,
  LoginRequest,
  LoginResponseVO,
  RefreshTokenRequest,
  RegisterRequest,
  TokenPairVO,
} from '@/types/api'

export function register(payload: RegisterRequest): Promise<AuthUserVO> {
  return unwrapResponse<AuthUserVO>(http.post('/auth/register', payload))
}

export function login(payload: LoginRequest): Promise<LoginResponseVO> {
  return unwrapResponse<LoginResponseVO>(http.post('/auth/login', payload))
}

export function refreshToken(payload: RefreshTokenRequest): Promise<TokenPairVO> {
  return unwrapResponse<TokenPairVO>(http.post('/auth/refresh', payload))
}

export function logout(refreshTokenValue?: string): Promise<void> {
  return unwrapResponse<void>(http.post('/auth/logout', { refreshToken: refreshTokenValue }))
}

export function fetchCurrentUser(): Promise<AuthUserVO> {
  return unwrapResponse<AuthUserVO>(http.get('/auth/me'))
}
