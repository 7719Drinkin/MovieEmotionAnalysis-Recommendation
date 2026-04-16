<template>
  <section class="mx-auto flex min-h-screen max-w-3xl items-center justify-center px-6">
    <div class="rounded-[32px] border border-[var(--app-border)] bg-[var(--app-surface-strong)] p-10 text-center shadow-[0_18px_60px_rgba(120,53,15,0.08)]">
      <p class="text-sm font-medium uppercase tracking-[0.28em] text-[var(--app-muted)]">404</p>
      <h1 class="mt-4 text-3xl font-semibold text-slate-900">页面不存在</h1>
      <p class="mt-4 text-sm leading-7 text-[var(--app-muted)]">
        当前路由不在骨架规划范围内，请返回首页继续开发。
      </p>
      <RouterLink
        to="/"
        class="mt-6 inline-flex rounded-full bg-[var(--app-accent-strong)] px-5 py-3 text-sm font-medium text-white transition hover:bg-[var(--app-accent)]"
      >
        返回首页
      </RouterLink>
    </div>
  </section>
</template>
