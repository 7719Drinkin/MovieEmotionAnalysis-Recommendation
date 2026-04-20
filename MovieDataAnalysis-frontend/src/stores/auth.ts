import { defineStore } from 'pinia'
import { fetchCurrentUser, login, logout, register } from '@/api/auth'
import {
  clearAuthTokens,
  getStoredAccessToken,
  getStoredRefreshToken,
  storeAuthTokens,
} from '@/stores/auth-storage'
import type { AuthUserVO, LoginRequest, RegisterRequest } from '@/types/api'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    accessToken: getStoredAccessToken(),
    refreshToken: getStoredRefreshToken(),
    user: null as AuthUserVO | null,
    loaded: false,
    loading: false,
  }),
  getters: {
    isAuthenticated: (state) => Boolean(state.accessToken && state.user),
    isAdmin: (state) => state.user?.roleCode === 'ADMIN',
  },
  actions: {
    async login(payload: LoginRequest) {
      const response = await login(payload)
      this.applyLoginResponse(response)
    },
    async register(payload: RegisterRequest) {
      await register(payload)
      await this.login({
        account: payload.username,
        password: payload.password,
      })
    },
    async ensureLoaded() {
      if (this.loaded || !this.accessToken) {
        this.loaded = true
        return
      }
      this.loading = true
      try {
        this.user = await fetchCurrentUser()
      } catch {
        this.clearSession()
      } finally {
        this.loading = false
        this.loaded = true
      }
    },
    async logout() {
      const refreshTokenValue = this.refreshToken ?? undefined
      try {
        if (this.accessToken) {
          await logout(refreshTokenValue)
        }
      } finally {
        this.clearSession()
      }
    },
    applyLoginResponse(response: Awaited<ReturnType<typeof login>>) {
      this.accessToken = response.tokenPair.accessToken
      this.refreshToken = response.tokenPair.refreshToken
      this.user = response.user
      this.loaded = true
      storeAuthTokens(response.tokenPair.accessToken, response.tokenPair.refreshToken)
    },
    clearSession() {
      this.accessToken = null
      this.refreshToken = null
      this.user = null
      this.loaded = true
      clearAuthTokens()
    },
  },
})
