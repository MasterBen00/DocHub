export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080'

/** WebSocket origin derived from the API base (http→ws, https→wss). */
export function wsBaseUrl(): string {
  if (API_BASE_URL.startsWith('https')) return API_BASE_URL.replace(/^https/, 'wss')
  if (API_BASE_URL.startsWith('http')) return API_BASE_URL.replace(/^http/, 'ws')
  // relative base (single-origin deploy): use current page origin
  const origin = window.location.origin
  return origin.replace(/^http/, 'ws') + API_BASE_URL
}

// Access token lives in memory only — never localStorage — so XSS cannot exfiltrate
// it and it naturally clears on tab close. The refresh token is an httpOnly cookie.
let accessToken: string | null = null

export function setAccessToken(token: string | null) {
  accessToken = token
}

export function getAccessToken() {
  return accessToken
}

const CSRF_HEADER = 'X-DocHub-Request'

interface TokenRefreshResult {
  accessToken: string
  user: unknown
}

let refreshInFlight: Promise<string | null> | null = null

/** Single-flight silent refresh using the httpOnly cookie. */
export function refreshAccessToken(): Promise<string | null> {
  if (refreshInFlight) return refreshInFlight
  refreshInFlight = (async () => {
    try {
      const res = await fetch(`${API_BASE_URL}/api/auth/refresh`, {
        method: 'POST',
        credentials: 'include',
        headers: { Accept: 'application/json', [CSRF_HEADER]: '1' },
      })
      if (!res.ok) {
        accessToken = null
        return null
      }
      const data = (await res.json()) as TokenRefreshResult
      accessToken = data.accessToken
      return accessToken
    } catch {
      accessToken = null
      return null
    } finally {
      refreshInFlight = null
    }
  })()
  return refreshInFlight
}

export async function apiGet<T>(path: string): Promise<T> {
  return apiRequest<T>(path)
}

export async function apiPost<T>(path: string, body?: unknown): Promise<T> {
  return apiRequest<T>(path, {
    method: 'POST',
    body: body === undefined ? undefined : JSON.stringify(body),
  })
}

export async function apiPut<T>(path: string, body?: unknown): Promise<T> {
  return apiRequest<T>(path, {
    method: 'PUT',
    body: body === undefined ? undefined : JSON.stringify(body),
  })
}

/** Multipart upload. Lets the browser set the multipart Content-Type/boundary. */
export async function apiUpload<T>(path: string, form: FormData): Promise<T> {
  const send = (): Promise<Response> =>
    fetch(`${API_BASE_URL}${path}`, {
      method: 'POST',
      credentials: 'include',
      headers: {
        Accept: 'application/json',
        [CSRF_HEADER]: '1',
        ...(accessToken ? { Authorization: `Bearer ${accessToken}` } : {}),
      },
      body: form,
    })

  let response = await send()
  if (response.status === 401) {
    const refreshed = await refreshAccessToken()
    if (refreshed) response = await send()
  }
  if (!response.ok) {
    const error = await response.json().catch(() => undefined)
    throw new Error(error?.message ?? `Upload failed with ${response.status}`)
  }
  return response.json() as Promise<T>
}

function buildHeaders(init: RequestInit): HeadersInit {
  return {
    Accept: 'application/json',
    'Content-Type': 'application/json',
    [CSRF_HEADER]: '1',
    ...(accessToken ? { Authorization: `Bearer ${accessToken}` } : {}),
    ...init.headers,
  }
}

async function apiRequest<T>(path: string, init: RequestInit = {}, isRetry = false): Promise<T> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...init,
    credentials: 'include',
    headers: buildHeaders(init),
  })

  // Transparently refresh the access token once on 401, then retry.
  if (response.status === 401 && !isRetry && !path.startsWith('/api/auth/')) {
    const refreshed = await refreshAccessToken()
    if (refreshed) {
      return apiRequest<T>(path, init, true)
    }
  }

  if (!response.ok) {
    const error = await response.json().catch(() => undefined)
    throw new Error(error?.message ?? `API request failed with ${response.status}`)
  }

  if (response.status === 204) {
    return undefined as T
  }

  return response.json() as Promise<T>
}
