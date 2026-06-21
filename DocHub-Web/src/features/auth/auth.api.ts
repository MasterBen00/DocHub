import { apiGet, apiPost } from '@/lib/api/http'

export interface UserResponse {
  id: string
  email: string
  displayName: string
  avatarUrl?: string
}

export interface TokenResponse {
  accessToken: string
  // Refresh token is delivered as an httpOnly cookie, not in the body.
  refreshToken?: string | null
  user: UserResponse
}

export interface RequestMagicLinkResponse {
  message: string
  devMagicLink?: string
}

export interface SessionsResponse {
  sessions: Array<{
    id: string
    deviceLabel: string
    createdAt: string
    lastSeenAt: string
    expiresAt: string
  }>
}

export function requestMagicLink(email: string) {
  return apiPost<RequestMagicLinkResponse>('/api/auth/magic-link/request', { email })
}

export function verifyMagicLink(token: string) {
  return apiPost<TokenResponse>('/api/auth/magic-link/verify', { token })
}

/** Exchange the httpOnly refresh cookie for a fresh access token + user. */
export function refreshSession() {
  return apiPost<TokenResponse>('/api/auth/refresh')
}

export function listSessions() {
  return apiGet<SessionsResponse>('/api/auth/sessions')
}

export function logout() {
  return apiPost<void>('/api/auth/logout')
}

export function logoutAll() {
  return apiPost<void>('/api/auth/logout-all')
}
