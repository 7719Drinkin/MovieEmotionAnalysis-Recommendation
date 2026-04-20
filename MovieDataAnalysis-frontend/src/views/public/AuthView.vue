<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const account = ref('')
const username = ref('')
const nickname = ref('')
const email = ref('')
const phone = ref('')
const password = ref('')
const loading = ref(false)
const errorMessage = ref('')

const isRegister = computed(() => route.name === 'register')
const pageTitle = computed(() => (isRegister.value ? '创建账号' : '登录系统'))
const submitText = computed(() => {
  if (loading.value) {
    return isRegister.value ? '注册中...' : '登录中...'
  }
  return isRegister.value ? '注册并登录' : '登录'
})

async function submit() {
  loading.value = true
  errorMessage.value = ''
  try {
    if (isRegister.value) {
      await authStore.register({
        username: username.value.trim(),
        password: password.value,
        nickname: nickname.value.trim() || undefined,
        email: email.value.trim() || undefined,
        phone: phone.value.trim() || undefined,
      })
    } else {
      await authStore.login({
        account: account.value.trim(),
        password: password.value,
      })
    }
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/'
    await router.push(redirect)
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '认证请求失败'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <section class="mx-auto grid max-w-5xl gap-5 lg:grid-cols-[0.9fr_1.1fr]">
    <article class="rounded-[32px] border border-[var(--app-border)] bg-slate-950 p-7 text-white shadow-[0_24px_80px_rgba(15,23,42,0.18)]">
      <p class="text-xs uppercase tracking-[0.32em] text-amber-200">JWT Access Control</p>
      <h2 class="mt-4 text-4xl font-semibold">{{ pageTitle }}</h2>
      <p class="mt-5 text-sm leading-7 text-slate-300">
        当前版本已使用正式 JWT 认证替代开发期 X-User-Id。评分、评论、点赞会绑定登录用户，管理后台只允许 ADMIN 角色访问。
      </p>
      <div class="mt-7 rounded-[24px] border border-white/10 bg-white/10 p-5 text-sm leading-7 text-slate-200">
        <p class="font-semibold text-white">本地 seed 默认账号</p>
        <p class="mt-2">管理员：`seed_admin / admin123456`</p>
        <p>普通用户：`dev_user / movie123456`</p>
      </div>
    </article>

    <article class="rounded-[32px] border border-[var(--app-border)] bg-[var(--app-surface)] p-6">
      <div class="flex gap-2 rounded-2xl bg-amber-50 p-1">
        <RouterLink
          class="flex-1 rounded-xl px-4 py-2 text-center text-sm font-semibold text-slate-700 transition"
          active-class="bg-white text-[var(--app-accent-strong)] shadow-sm"
          :to="{ name: 'login', query: route.query }"
        >
          登录
        </RouterLink>
        <RouterLink
          class="flex-1 rounded-xl px-4 py-2 text-center text-sm font-semibold text-slate-700 transition"
          active-class="bg-white text-[var(--app-accent-strong)] shadow-sm"
          :to="{ name: 'register', query: route.query }"
        >
          注册
        </RouterLink>
      </div>

      <form
        class="mt-6 space-y-4"
        @submit.prevent="submit"
      >
        <label
          v-if="!isRegister"
          class="block text-sm font-semibold text-slate-800"
        >
          账号
          <input
            v-model="account"
            autocomplete="username"
            class="mt-2 w-full rounded-2xl border border-[var(--app-border)] bg-white px-4 py-3 text-sm outline-none transition focus:border-amber-400"
            placeholder="用户名 / 邮箱 / 手机号"
          >
        </label>

        <template v-else>
          <label class="block text-sm font-semibold text-slate-800">
            用户名
            <input
              v-model="username"
              autocomplete="username"
              class="mt-2 w-full rounded-2xl border border-[var(--app-border)] bg-white px-4 py-3 text-sm outline-none transition focus:border-amber-400"
              placeholder="4-32 位字母、数字或下划线"
            >
          </label>
          <label class="block text-sm font-semibold text-slate-800">
            昵称
            <input
              v-model="nickname"
              class="mt-2 w-full rounded-2xl border border-[var(--app-border)] bg-white px-4 py-3 text-sm outline-none transition focus:border-amber-400"
              placeholder="可选"
            >
          </label>
          <label class="block text-sm font-semibold text-slate-800">
            邮箱
            <input
              v-model="email"
              autocomplete="email"
              class="mt-2 w-full rounded-2xl border border-[var(--app-border)] bg-white px-4 py-3 text-sm outline-none transition focus:border-amber-400"
              placeholder="可选"
              type="email"
            >
          </label>
          <label class="block text-sm font-semibold text-slate-800">
            手机号
            <input
              v-model="phone"
              class="mt-2 w-full rounded-2xl border border-[var(--app-border)] bg-white px-4 py-3 text-sm outline-none transition focus:border-amber-400"
              placeholder="可选"
            >
          </label>
        </template>

        <label class="block text-sm font-semibold text-slate-800">
          密码
          <input
            v-model="password"
            autocomplete="current-password"
            class="mt-2 w-full rounded-2xl border border-[var(--app-border)] bg-white px-4 py-3 text-sm outline-none transition focus:border-amber-400"
            placeholder="至少 6 位"
            type="password"
          >
        </label>

        <p
          v-if="errorMessage"
          class="rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
        >
          {{ errorMessage }}
        </p>

        <button
          class="w-full rounded-2xl bg-[var(--app-accent-strong)] px-4 py-3 text-sm font-semibold text-white transition hover:bg-[var(--app-accent)] disabled:cursor-not-allowed disabled:opacity-50"
          :disabled="loading"
          type="submit"
        >
          {{ submitText }}
        </button>
      </form>
    </article>
  </section>
</template>
