import { defineStore } from 'pinia'
import { setAccessToken } from '@/lib/api/http'
import { refreshSession, logout as apiLogout, type UserResponse } from '@/features/auth/auth.api'

const USER_KEY = 'dochub.user'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    accessToken: null as string | null,
    user: JSON.parse(localStorage.getItem(USER_KEY) ?? 'null') as UserResponse | null,
    hydrated: false,
    _hydration: null as Promise<boolean> | null,
  }),
  getters: {
    isAuthenticated: (state) => Boolean(state.accessToken),
  },
  actions: {
    setSession(accessToken: string, user: UserResponse) {
      this.accessToken = accessToken
      this.user = user
      this.hydrated = true
      setAccessToken(accessToken)
      localStorage.setItem(USER_KEY, JSON.stringify(user))
    },
    updateUser(patch: Partial<UserResponse>) {
      if (!this.user) return
      this.user = { ...this.user, ...patch }
      localStorage.setItem(USER_KEY, JSON.stringify(this.user))
    },
    clearSession() {
      this.accessToken = null
      this.user = null
      this.hydrated = true
      setAccessToken(null)
      localStorage.removeItem(USER_KEY)
    },
    /**
     * Restore the session from the httpOnly refresh cookie. Runs at most once;
     * subsequent calls return the same in-flight/resolved promise. The router
     * guard awaits this before deciding whether a route is accessible.
     */
    ensureHydrated(): Promise<boolean> {
      if (this.accessToken) return Promise.resolve(true)
      if (this._hydration) return this._hydration
      this._hydration = (async () => {
        try {
          const res = await refreshSession()
          this.setSession(res.accessToken, res.user)
          return true
        } catch {
          this.clearSession()
          return false
        }
      })()
      return this._hydration
    },
    async logout() {
      try {
        await apiLogout()
      } catch {
        /* best-effort: clear locally even if the network call fails */
      } finally {
        this.clearSession()
      }
    },
  },
})
