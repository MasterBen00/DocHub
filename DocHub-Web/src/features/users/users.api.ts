import { apiGet, apiPut, apiUpload, API_BASE_URL } from '@/lib/api/http'

export interface ProfileResponse {
  id: string
  email: string
  displayName: string
  avatarUrl?: string | null
}

export function getProfile() {
  return apiGet<ProfileResponse>('/api/users/me')
}

export function updateProfile(displayName: string) {
  return apiPut<ProfileResponse>('/api/users/me', { displayName })
}

export function uploadAvatar(file: File) {
  const form = new FormData()
  form.append('file', file)
  return apiUpload<ProfileResponse>('/api/users/me/avatar', form)
}

/** Resolve a stored file path (e.g. /api/files/<key>) to a loadable URL. */
export function fileUrl(path?: string | null): string | undefined {
  if (!path) return undefined
  if (path.startsWith('http')) return path
  return `${API_BASE_URL}${path}`
}
