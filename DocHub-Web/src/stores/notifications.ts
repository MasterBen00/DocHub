import { defineStore } from 'pinia'
import {
  listNotifications,
  markNotificationRead,
  type NotificationResponse,
} from '@/features/notifications/notifications.api'

export const useNotificationsStore = defineStore('notifications', {
  state: () => ({
    items: [] as NotificationResponse[],
    loading: false,
    loaded: false,
    error: null as string | null,
  }),
  getters: {
    unreadCount: (state) => state.items.filter((n) => !n.read).length,
  },
  actions: {
    async load(force = false) {
      if (this.loaded && !force) return
      this.loading = true
      this.error = null
      try {
        this.items = (await listNotifications()).notifications
        this.loaded = true
      } catch (err) {
        this.error = err instanceof Error ? err.message : 'Failed to load notifications'
      } finally {
        this.loading = false
      }
    },
    async markRead(id: string) {
      await markNotificationRead(id)
      const item = this.items.find((n) => n.id === id)
      if (item) item.read = true
    },
    async markAllRead() {
      const unread = this.items.filter((n) => !n.read)
      await Promise.all(unread.map((n) => markNotificationRead(n.id)))
      unread.forEach((n) => (n.read = true))
    },
  },
})
