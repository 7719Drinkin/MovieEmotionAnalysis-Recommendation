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
  <div class="relative min-h-screen overflow-hidden px-3 py-3 text-[var(--app-text)] sm:px-5 sm:py-5">
    <div class="pointer-events-none absolute left-0 top-0 hidden h-full w-[22vw] min-w-72 border-r border-white/10 bg-black/15 lg:block"></div>

    <div class="relative mx-auto grid min-h-[calc(100vh-1.5rem)] max-w-[1540px] gap-4 lg:grid-cols-[280px_1fr]">
      <aside class="panel-dark scanline rounded-[30px] p-4 lg:sticky lg:top-5 lg:h-[calc(100vh-2.5rem)]">
        <RouterLink
          class="group block rounded-[24px] border border-[var(--app-border-strong)] bg-white/[0.04] p-5 hover:-translate-y-0.5 hover:bg-white/[0.07]"
          to="/"
        >
          <div class="flex items-center gap-3">
            <div class="grid h-[3.25rem] w-[3.25rem] place-items-center rounded-[18px] border border-amber-300/40 bg-amber-300 text-2xl font-black text-neutral-950 shadow-[0_0_34px_rgba(236,188,75,0.36)]">
              影
            </div>
            <div class="min-w-0">
              <p class="film-label text-amber-200/80">Movie Ops</p>
              <h1 class="mt-1 truncate text-lg font-black tracking-tight text-stone-50">{{ APP_TITLE }}</h1>
            </div>
          </div>
          <div class="mt-5 grid grid-cols-3 gap-2 text-center font-[var(--font-mono)] text-[0.64rem] uppercase tracking-[0.16em] text-stone-300">
            <span class="rounded-full border border-white/10 bg-white/[0.04] py-2">TMDb</span>
            <span class="rounded-full border border-white/10 bg-white/[0.04] py-2">Redis</span>
            <span class="rounded-full border border-white/10 bg-white/[0.04] py-2">ETL</span>
          </div>
        </RouterLink>

        <nav class="mt-5 space-y-2">
          <RouterLink
            v-for="(item, index) in navItems"
            :key="item.to"
            :to="item.to"
            class="group flex items-center justify-between rounded-[18px] border border-transparent px-4 py-3 text-sm font-bold text-stone-300 hover:border-amber-300/30 hover:bg-amber-300/10 hover:text-amber-100"
            active-class="border-amber-300/60 bg-amber-300 text-neutral-950 shadow-[0_18px_46px_rgba(0,0,0,0.28)]"
          >
            <span>{{ item.label }}</span>
            <span class="font-[var(--font-mono)] text-[0.62rem] opacity-55">{{ String(index + 1).padStart(2, '0') }}</span>
          </RouterLink>
        </nav>

        <div class="mt-5 rounded-[22px] border border-white/10 bg-black/20 p-4">
          <p class="film-label text-stone-400">Current Frame</p>
          <p class="mt-2 text-2xl font-black leading-tight text-stone-50">{{ pageTitle }}</p>
          <div class="mt-4 h-1 overflow-hidden rounded-full bg-white/10">
            <div class="h-full w-2/3 rounded-full bg-amber-300"></div>
          </div>
        </div>

        <div class="mt-5 rounded-[22px] border border-white/10 bg-white/[0.04] p-4">
          <RouterLink
            v-if="authStore.isAuthenticated"
            class="block rounded-[18px] border border-white/10 bg-black/20 px-4 py-3 hover:border-amber-300/40"
            to="/me"
          >
            <p class="film-label text-stone-400">Operator</p>
            <p class="mt-1 truncate text-sm font-black text-stone-50">{{ authStore.user?.nickname }}</p>
            <span class="mt-3 inline-flex rounded-full bg-amber-300 px-3 py-1 text-xs font-black text-neutral-950">
              {{ authStore.user?.roleCode }}
            </span>
          </RouterLink>
          <button
            v-if="authStore.isAuthenticated"
            class="mt-3 w-full rounded-[18px] border border-white/10 bg-white/[0.05] px-4 py-3 text-sm font-black text-stone-200 hover:bg-white/[0.1]"
            type="button"
            @click="authStore.logout()"
          >
            退出登录
          </button>
          <RouterLink
            v-else
            class="block rounded-[18px] bg-amber-300 px-4 py-3 text-center text-sm font-black text-neutral-950 shadow-[0_18px_46px_rgba(0,0,0,0.24)] hover:-translate-y-0.5"
            to="/login"
          >
            登录控制台
          </RouterLink>
        </div>
      </aside>

      <div class="min-w-0">
        <header class="panel-industrial rounded-[30px] px-5 py-4">
          <div class="relative z-10 flex flex-col gap-4 xl:flex-row xl:items-center xl:justify-between">
            <div>
              <p class="film-label text-[var(--app-muted)]">Frame / {{ pageTitle }}</p>
              <h2 class="mt-2 font-[var(--font-display)] text-4xl font-black uppercase leading-none tracking-[-0.04em] text-neutral-950 sm:text-5xl">
                Cinema Intelligence Deck
              </h2>
            </div>
            <div class="grid grid-cols-3 gap-2 text-xs font-bold text-neutral-800 sm:min-w-[420px]">
              <div class="rounded-2xl border border-black/10 bg-white/60 p-3">
                <p class="film-label text-[0.58rem] text-[var(--app-muted)]">Source</p>
                <p class="mt-1">TMDb zh-CN</p>
              </div>
              <div class="rounded-2xl border border-black/10 bg-white/60 p-3">
                <p class="film-label text-[0.58rem] text-[var(--app-muted)]">Cache</p>
                <p class="mt-1">Redis Live</p>
              </div>
              <div class="rounded-2xl border border-black/10 bg-white/60 p-3">
                <p class="film-label text-[0.58rem] text-[var(--app-muted)]">Model</p>
                <p class="mt-1">SnowNLP</p>
              </div>
            </div>
          </div>
        </header>

        <main class="py-4">
          <RouterView />
        </main>
      </div>
    </div>
  </div>
</template>
