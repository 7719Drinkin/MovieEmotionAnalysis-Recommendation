<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { APP_TITLE, PRIMARY_NAV } from '@/constants/app'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const authStore = useAuthStore()

const pageTitle = computed(() => (route.meta.title as string | undefined) ?? APP_TITLE)
const navItems = computed(() => {
  const visibleItems = PRIMARY_NAV.filter((item) => item.to !== '/admin' || authStore.isAdmin)
  if (!authStore.isAuthenticated) {
    return visibleItems
  }
  return [...visibleItems, { label: '个人中心', to: '/me' }]
})

onMounted(() => {
  void authStore.ensureLoaded()
})
</script>

<template>
  <div class="relative min-h-screen overflow-hidden">
    <div class="pointer-events-none absolute inset-0 opacity-70">
      <div class="absolute left-[-6rem] top-[-4rem] h-56 w-56 rounded-full bg-amber-300/30 blur-3xl"></div>
      <div class="absolute bottom-[-5rem] right-[-4rem] h-64 w-64 rounded-full bg-orange-300/30 blur-3xl"></div>
    </div>

    <div class="relative mx-auto flex min-h-screen max-w-7xl flex-col px-4 pb-8 pt-5 sm:px-6 lg:px-8">
      <header class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] px-5 py-4 shadow-[0_24px_80px_rgba(120,53,15,0.08)] backdrop-blur">
        <div class="flex flex-col gap-4 lg:flex-row lg:items-center lg:justify-between">
          <div class="space-y-1">
            <div class="flex items-center gap-3">
              <div class="flex h-11 w-11 items-center justify-center rounded-2xl bg-[var(--app-accent-strong)] text-lg font-semibold text-white">
                影
              </div>
              <div>
                <p class="text-xs uppercase tracking-[0.3em] text-[var(--app-muted)]">TMDb · Redis · Python ETL</p>
                <h1 class="text-xl font-semibold text-slate-900">{{ APP_TITLE }}</h1>
              </div>
            </div>
            <p class="text-sm text-[var(--app-muted)]">
              当前页面：<span class="font-medium text-slate-800">{{ pageTitle }}</span>
            </p>
          </div>

          <nav class="flex flex-wrap items-center gap-2">
            <RouterLink
              v-for="item in navItems"
              :key="item.to"
              :to="item.to"
              class="rounded-full border border-transparent px-4 py-2 text-sm font-medium text-slate-700 transition hover:border-amber-200 hover:bg-white/90 hover:text-[var(--app-accent-strong)]"
              active-class="border-amber-300 bg-white text-[var(--app-accent-strong)] shadow-sm"
            >
              {{ item.label }}
            </RouterLink>
          </nav>

          <div class="flex flex-wrap items-center gap-2">
            <RouterLink
              v-if="authStore.isAuthenticated"
              class="rounded-2xl border border-amber-200 bg-white/80 px-4 py-2 text-sm text-slate-700"
              to="/me"
            >
              <span class="font-semibold text-slate-950">{{ authStore.user?.nickname }}</span>
              <span class="ml-2 rounded-full bg-amber-100 px-2 py-0.5 text-xs font-semibold text-amber-900">
                {{ authStore.user?.roleCode }}
              </span>
            </RouterLink>
            <button
              v-if="authStore.isAuthenticated"
              class="rounded-full border border-slate-200 bg-white/80 px-4 py-2 text-sm font-semibold text-slate-700 transition hover:bg-white"
              type="button"
              @click="authStore.logout()"
            >
              退出
            </button>
            <RouterLink
              v-else
              class="rounded-full bg-slate-950 px-4 py-2 text-sm font-semibold text-white transition hover:bg-slate-800"
              to="/login"
            >
              登录
            </RouterLink>
          </div>
        </div>
      </header>

      <main class="flex-1 py-6">
        <RouterView />
      </main>
    </div>
  </div>
</template>
