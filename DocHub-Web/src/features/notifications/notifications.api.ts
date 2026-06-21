import { apiGet, apiPost } from '@/lib/api/http'

export interface NotificationResponse {
  id: string
  type: string
  payload: string
  read: boolean
  createdAt: string
}

export interface NotificationListResponse {
  notifications: NotificationResponse[]
}

export function listNotifications() {
  return apiGet<NotificationListResponse>('/api/notifications')
}

export function markNotificationRead(notificationId: string) {
  return apiPost<void>(`/api/notifications/${notificationId}/read`)
}
