<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import {
  changeAdminUserRole,
  disableAdminUser,
  enableAdminUser,
  fetchAdminUserBehaviors,
  fetchAdminUserDetail,
  fetchAdminUsers,
} from '@/api/admin'
import type { EntityId, PageResponse, UserAdminDetailVO, UserAdminVO, UserBehaviorVO } from '@/types/api'

const statusOptions = [
  { label: '全部状态', value: '' },
  { label: '正常', value: 'ACTIVE' },
  { label: '已禁用', value: 'DISABLED' },
  { label: '已锁定', value: 'LOCKED' },
]
const roleOptions = [
  { label: '全部角色', value: '' },
  { label: '普通用户', value: 'USER' },
  { label: '管理员', value: 'ADMIN' },
]

const page = ref<PageResponse<UserAdminVO>>({
  pageNo: 1,
  pageSize: 10,
  total: 0,
  totalPages: 0,
  records: [],
})
const behaviorPage = ref<PageResponse<UserBehaviorVO>>({
  pageNo: 1,
  pageSize: 10,
  total: 0,
  totalPages: 0,
  records: [],
})

const keyword = ref('')
const status = ref('')
const roleCode = ref('')
const behaviorType = ref('')
const targetType = ref('')
const loading = ref(false)
const detailLoading = ref(false)
const behaviorLoading = ref(false)
const actionUserId = ref<EntityId | null>(null)
const selectedUser = ref<UserAdminDetailVO | null>(null)
const errorMessage = ref('')
const actionMessage = ref('')
const reasonDrafts = ref<Record<string, string>>({})
const roleDrafts = ref<Record<string, string>>({})

const hasPrev = computed(() => page.value.pageNo > 1)
const hasNext = computed(() => page.value.pageNo < page.value.totalPages)
const behaviorHasPrev = computed(() => behaviorPage.value.pageNo > 1)
const behaviorHasNext = computed(() => behaviorPage.value.pageNo < behaviorPage.value.totalPages)

async function loadUsers(targetPage = 1) {
  loading.value = true
  errorMessage.value = ''
  try {
    page.value = await fetchAdminUsers({
      keyword: keyword.value.trim() || undefined,
      status: status.value || undefined,
      roleCode: roleCode.value || undefined,
      pageNo: targetPage,
      pageSize: page.value.pageSize,
    })
    for (const user of page.value.records) {
      const id = String(user.userId)
      roleDrafts.value[id] = roleDrafts.value[id] || user.roleCode
    }
    if (!selectedUser.value && page.value.records[0]) {
      await selectUser(page.value.records[0].userId)
    }
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '用户列表加载失败'
  } finally {
    loading.value = false
  }
}

async function selectUser(userId: EntityId) {
  detailLoading.value = true
  errorMessage.value = ''
  try {
    selectedUser.value = await fetchAdminUserDetail(userId)
    roleDrafts.value[String(userId)] = selectedUser.value.roleCode
    await loadBehaviors(1)
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '用户详情加载失败'
  } finally {
    detailLoading.value = false
  }
}

async function loadBehaviors(targetPage = 1) {
  if (!selectedUser.value) return
  behaviorLoading.value = true
  errorMessage.value = ''
  try {
    behaviorPage.value = await fetchAdminUserBehaviors(selectedUser.value.userId, {
      behaviorType: behaviorType.value.trim() || undefined,
      targetType: targetType.value.trim() || undefined,
      pageNo: targetPage,
      pageSize: behaviorPage.value.pageSize,
    })
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '用户行为轨迹加载失败'
  } finally {
    behaviorLoading.value = false
  }
}

async function submitStatus(user: UserAdminVO, targetStatus: 'ACTIVE' | 'DISABLED') {
  actionUserId.value = user.userId
  errorMessage.value = ''
  actionMessage.value = ''
  const reason = reasonDrafts.value[String(user.userId)]?.trim() || undefined
  try {
    if (targetStatus === 'ACTIVE') {
      await enableAdminUser(user.userId, { reason })
      actionMessage.value = `用户 ${user.username} 已启用`
    } else {
      await disableAdminUser(user.userId, { reason })
      actionMessage.value = `用户 ${user.username} 已禁用`
    }
    reasonDrafts.value[String(user.userId)] = ''
    await loadUsers(page.value.pageNo)
    if (selectedUser.value?.userId === user.userId) {
      await selectUser(user.userId)
    }
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '用户状态变更失败'
  } finally {
    actionUserId.value = null
  }
}

async function submitRole(user: UserAdminVO) {
  const targetRole = roleDrafts.value[String(user.userId)] || user.roleCode
  actionUserId.value = user.userId
  errorMessage.value = ''
  actionMessage.value = ''
  const reason = reasonDrafts.value[String(user.userId)]?.trim() || undefined
  try {
    await changeAdminUserRole(user.userId, { targetRole, reason })
    actionMessage.value = `用户 ${user.username} 已调整为 ${roleText(targetRole)}`
    reasonDrafts.value[String(user.userId)] = ''
    await loadUsers(page.value.pageNo)
    if (selectedUser.value?.userId === user.userId) {
      await selectUser(user.userId)
    }
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '用户角色变更失败'
  } finally {
    actionUserId.value = null
  }
}

function statusText(value: string) {
  if (value === 'ACTIVE') return '正常'
  if (value === 'DISABLED') return '已禁用'
  if (value === 'LOCKED') return '已锁定'
  return value
}

function roleText(value: string) {
  if (value === 'ADMIN') return '管理员'
  if (value === 'USER') return '普通用户'
  return value
}

function statusClass(value: string) {
  if (value === 'ACTIVE') return 'bg-emerald-100 text-emerald-800'
  if (value === 'DISABLED') return 'bg-red-100 text-red-800'
  if (value === 'LOCKED') return 'bg-orange-100 text-orange-800'
  return 'bg-slate-100 text-slate-700'
}

function roleClass(value: string) {
  return value === 'ADMIN' ? 'bg-slate-950 text-white' : 'bg-amber-100 text-amber-900'
}

function formatTarget(behavior: UserBehaviorVO) {
  if (!behavior.targetId) return behavior.targetType
  return `${behavior.targetType} #${behavior.targetId}`
}

onMounted(() => {
  void loadUsers()
})
</script>

<template>
  <section
    class="space-y-5"
    data-e2e="admin-users-page"
  >
    <div class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface-strong)] p-6 shadow-[0_18px_60px_rgba(120,53,15,0.08)]">
      <div class="flex flex-col gap-4 lg:flex-row lg:items-end lg:justify-between">
        <div>
          <p class="text-sm font-medium uppercase tracking-[0.28em] text-[var(--app-muted)]">User Governance</p>
          <h2 class="mt-3 text-3xl font-semibold text-slate-900">用户管理与行为追踪</h2>
          <p class="mt-4 max-w-2xl text-sm leading-7 text-[var(--app-muted)]">
            管理员可检索用户、查看账号画像与行为轨迹，并对账号状态和角色进行可审计变更。
          </p>
        </div>
        <RouterLink
          class="rounded-2xl border border-[var(--app-border)] bg-white/80 px-4 py-3 text-sm font-semibold text-slate-700 transition hover:bg-white"
          to="/admin"
        >
          返回管理首页
        </RouterLink>
      </div>
    </div>

    <div class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
      <div class="grid gap-3 lg:grid-cols-[1fr_150px_150px_auto]">
        <input
          v-model="keyword"
          class="rounded-2xl border border-[var(--app-border)] bg-white/80 px-4 py-3 text-sm text-slate-800 outline-none focus:border-amber-400"
          placeholder="按用户 ID、用户名、昵称、邮箱或手机号搜索"
          type="search"
          @keyup.enter="loadUsers(1)"
        >
        <select
          v-model="status"
          class="rounded-2xl border border-[var(--app-border)] bg-white/80 px-4 py-3 text-sm text-slate-800 outline-none focus:border-amber-400"
        >
          <option
            v-for="option in statusOptions"
            :key="option.value || 'ALL_STATUS'"
            :value="option.value"
          >
            {{ option.label }}
          </option>
        </select>
        <select
          v-model="roleCode"
          class="rounded-2xl border border-[var(--app-border)] bg-white/80 px-4 py-3 text-sm text-slate-800 outline-none focus:border-amber-400"
        >
          <option
            v-for="option in roleOptions"
            :key="option.value || 'ALL_ROLE'"
            :value="option.value"
          >
            {{ option.label }}
          </option>
        </select>
        <button
          class="rounded-2xl bg-[var(--app-accent-strong)] px-5 py-3 text-sm font-semibold text-white transition hover:bg-[var(--app-accent)] disabled:cursor-not-allowed disabled:opacity-50"
          :disabled="loading"
          type="button"
          @click="loadUsers(1)"
        >
          {{ loading ? '加载中...' : '查询用户' }}
        </button>
      </div>
    </div>

    <p
      v-if="errorMessage"
      class="rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
    >
      {{ errorMessage }}
    </p>
    <p
      v-if="actionMessage"
      class="rounded-2xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-700"
    >
      {{ actionMessage }}
    </p>

    <div class="grid gap-5 xl:grid-cols-[1.1fr_0.9fr]">
      <section class="space-y-4">
        <div
          v-if="loading"
          class="rounded-[28px] border border-[var(--app-border)] bg-white/75 p-8 text-sm text-[var(--app-muted)]"
        >
          正在加载用户列表...
        </div>

        <div
          v-else-if="page.records.length === 0"
          class="rounded-[28px] border border-dashed border-amber-300 bg-amber-50/70 p-8 text-sm text-amber-900"
          data-e2e="admin-users-empty"
        >
          当前筛选条件下没有用户。
        </div>

        <div
          v-else
          class="space-y-4"
          data-e2e="admin-users-list"
        >
          <article
            v-for="user in page.records"
            :key="String(user.userId)"
            :class="[
              'rounded-[28px] border bg-[var(--app-surface)] p-5 shadow-[0_16px_50px_rgba(120,53,15,0.06)] transition',
              selectedUser?.userId === user.userId ? 'border-amber-400' : 'border-[var(--app-border)]',
            ]"
          >
            <div class="flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
              <button
                class="min-w-0 flex-1 text-left"
                type="button"
                @click="selectUser(user.userId)"
              >
                <div class="flex flex-wrap items-center gap-2">
                  <span :class="['rounded-full px-3 py-1 text-xs font-semibold', statusClass(user.status)]">
                    {{ statusText(user.status) }}
                  </span>
                  <span :class="['rounded-full px-3 py-1 text-xs font-semibold', roleClass(user.roleCode)]">
                    {{ roleText(user.roleCode) }}
                  </span>
                  <span class="text-xs text-[var(--app-muted)]">#{{ user.userId }}</span>
                </div>
                <h3 class="mt-3 text-xl font-semibold text-slate-950">{{ user.nickname || user.username }}</h3>
                <p class="mt-1 text-sm text-[var(--app-muted)]">{{ user.username }} · {{ user.email || '无邮箱' }} · {{ user.phone || '无手机号' }}</p>
                <div class="mt-4 grid grid-cols-2 gap-2 text-xs text-[var(--app-muted)] sm:grid-cols-5">
                  <span>{{ user.reviewCount }} 评论</span>
                  <span>{{ user.ratingCount }} 评分</span>
                  <span>{{ user.favoriteCount }} 收藏</span>
                  <span>{{ user.topicCount }} 话题</span>
                  <span>{{ user.behaviorCount }} 行为</span>
                </div>
              </button>

              <div class="w-full shrink-0 space-y-3 lg:w-72">
                <input
                  v-model="reasonDrafts[String(user.userId)]"
                  class="w-full rounded-2xl border border-[var(--app-border)] bg-white/80 px-4 py-3 text-sm text-slate-800 outline-none focus:border-amber-400"
                  placeholder="操作原因，将写入审计日志"
                  type="text"
                >
                <div class="grid grid-cols-2 gap-2">
                  <button
                    class="rounded-2xl bg-emerald-600 px-3 py-2 text-sm font-semibold text-white transition hover:bg-emerald-700 disabled:cursor-not-allowed disabled:opacity-50"
                    :disabled="actionUserId === user.userId || user.status === 'ACTIVE'"
                    type="button"
                    @click="submitStatus(user, 'ACTIVE')"
                  >
                    启用
                  </button>
                  <button
                    class="rounded-2xl bg-red-600 px-3 py-2 text-sm font-semibold text-white transition hover:bg-red-700 disabled:cursor-not-allowed disabled:opacity-50"
                    :disabled="actionUserId === user.userId || user.status === 'DISABLED'"
                    type="button"
                    @click="submitStatus(user, 'DISABLED')"
                  >
                    禁用
                  </button>
                </div>
                <div class="grid grid-cols-[1fr_auto] gap-2">
                  <select
                    v-model="roleDrafts[String(user.userId)]"
                    class="rounded-2xl border border-[var(--app-border)] bg-white/80 px-3 py-2 text-sm text-slate-800 outline-none focus:border-amber-400"
                  >
                    <option value="USER">普通用户</option>
                    <option value="ADMIN">管理员</option>
                  </select>
                  <button
                    class="rounded-2xl bg-slate-950 px-3 py-2 text-sm font-semibold text-white transition hover:bg-slate-800 disabled:cursor-not-allowed disabled:opacity-50"
                    :disabled="actionUserId === user.userId || roleDrafts[String(user.userId)] === user.roleCode"
                    type="button"
                    @click="submitRole(user)"
                  >
                    调整
                  </button>
                </div>
              </div>
            </div>
          </article>
        </div>

        <div class="flex items-center justify-between rounded-[24px] border border-[var(--app-border)] bg-white/70 px-4 py-3 text-sm text-[var(--app-muted)]">
          <span>第 {{ page.pageNo }} / {{ page.totalPages || 1 }} 页，共 {{ page.total }} 位用户</span>
          <div class="flex gap-2">
            <button
              class="rounded-xl border border-[var(--app-border)] px-3 py-2 disabled:cursor-not-allowed disabled:opacity-40"
              :disabled="!hasPrev || loading"
              type="button"
              @click="loadUsers(page.pageNo - 1)"
            >
              上一页
            </button>
            <button
              class="rounded-xl border border-[var(--app-border)] px-3 py-2 disabled:cursor-not-allowed disabled:opacity-40"
              :disabled="!hasNext || loading"
              type="button"
              @click="loadUsers(page.pageNo + 1)"
            >
              下一页
            </button>
          </div>
        </div>
      </section>

      <aside class="space-y-5">
        <section class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
          <div v-if="detailLoading" class="text-sm text-[var(--app-muted)]">正在加载用户详情...</div>
          <div v-else-if="selectedUser">
            <p class="text-xs uppercase tracking-[0.24em] text-[var(--app-muted)]">Profile Snapshot</p>
            <h3 class="mt-2 text-2xl font-semibold text-slate-950">{{ selectedUser.nickname || selectedUser.username }}</h3>
            <p class="mt-2 text-sm text-[var(--app-muted)]">{{ selectedUser.username }} · {{ roleText(selectedUser.roleCode) }} · {{ statusText(selectedUser.status) }}</p>
            <dl class="mt-5 grid grid-cols-2 gap-3 text-sm">
              <div class="rounded-2xl bg-white/75 p-4">
                <dt class="text-[var(--app-muted)]">邮箱</dt>
                <dd class="mt-1 font-semibold text-slate-900">{{ selectedUser.email || '未填写' }}</dd>
              </div>
              <div class="rounded-2xl bg-white/75 p-4">
                <dt class="text-[var(--app-muted)]">手机</dt>
                <dd class="mt-1 font-semibold text-slate-900">{{ selectedUser.phone || '未填写' }}</dd>
              </div>
              <div class="rounded-2xl bg-white/75 p-4">
                <dt class="text-[var(--app-muted)]">最近登录</dt>
                <dd class="mt-1 font-semibold text-slate-900">{{ selectedUser.lastLoginAt || '暂无' }}</dd>
              </div>
              <div class="rounded-2xl bg-white/75 p-4">
                <dt class="text-[var(--app-muted)]">注册时间</dt>
                <dd class="mt-1 font-semibold text-slate-900">{{ selectedUser.createdAt }}</dd>
              </div>
            </dl>
            <p class="mt-4 rounded-2xl bg-slate-50 p-4 text-sm leading-7 text-slate-700">
              {{ selectedUser.bio || '用户暂未填写个性签名。' }}
            </p>
          </div>
          <div v-else class="text-sm text-[var(--app-muted)]">选择一位用户查看详情。</div>
        </section>

        <section class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
          <div class="flex items-start justify-between gap-3">
            <div>
              <p class="text-xs uppercase tracking-[0.24em] text-[var(--app-muted)]">Behavior Trace</p>
              <h3 class="mt-1 text-xl font-semibold text-slate-900">用户行为轨迹</h3>
            </div>
            <button
              class="rounded-2xl border border-[var(--app-border)] bg-white/80 px-3 py-2 text-sm font-semibold text-slate-700 transition hover:bg-white"
              :disabled="!selectedUser || behaviorLoading"
              type="button"
              @click="loadBehaviors(1)"
            >
              刷新
            </button>
          </div>

          <div class="mt-4 grid gap-2 sm:grid-cols-2">
            <input
              v-model="behaviorType"
              class="rounded-2xl border border-[var(--app-border)] bg-white/80 px-4 py-3 text-sm text-slate-800 outline-none focus:border-amber-400"
              placeholder="行为类型，如 VIEW_MOVIE"
              type="search"
              @keyup.enter="loadBehaviors(1)"
            >
            <input
              v-model="targetType"
              class="rounded-2xl border border-[var(--app-border)] bg-white/80 px-4 py-3 text-sm text-slate-800 outline-none focus:border-amber-400"
              placeholder="目标类型，如 MOVIE"
              type="search"
              @keyup.enter="loadBehaviors(1)"
            >
          </div>

          <div
            v-if="behaviorLoading"
            class="mt-5 rounded-2xl bg-white/70 p-5 text-sm text-[var(--app-muted)]"
          >
            正在加载行为轨迹...
          </div>
          <div
            v-else-if="behaviorPage.records.length === 0"
            class="mt-5 rounded-2xl border border-dashed border-amber-300 bg-amber-50/70 p-5 text-sm text-amber-900"
          >
            暂无匹配行为。
          </div>
          <div
            v-else
            class="mt-5 space-y-3"
            data-e2e="admin-user-behaviors"
          >
            <article
              v-for="behavior in behaviorPage.records"
              :key="String(behavior.behaviorId)"
              class="rounded-[22px] border border-[var(--app-border)] bg-white/80 p-4"
            >
              <div class="flex items-start justify-between gap-3">
                <div>
                  <p class="font-semibold text-slate-950">{{ behavior.behaviorType }}</p>
                  <p class="mt-1 text-sm text-[var(--app-muted)]">{{ formatTarget(behavior) }}</p>
                </div>
                <span class="text-xs text-[var(--app-muted)]">{{ behavior.createdAt }}</span>
              </div>
              <p class="mt-3 break-all rounded-2xl bg-slate-50 p-3 text-xs leading-6 text-slate-600">
                {{ behavior.extraJson || behavior.traceId || '无扩展信息' }}
              </p>
            </article>
          </div>

          <div class="mt-4 flex items-center justify-between text-sm text-[var(--app-muted)]">
            <span>第 {{ behaviorPage.pageNo }} / {{ behaviorPage.totalPages || 1 }} 页，共 {{ behaviorPage.total }} 条</span>
            <div class="flex gap-2">
              <button
                class="rounded-xl border border-[var(--app-border)] px-3 py-2 disabled:cursor-not-allowed disabled:opacity-40"
                :disabled="!behaviorHasPrev || behaviorLoading"
                type="button"
                @click="loadBehaviors(behaviorPage.pageNo - 1)"
              >
                上一页
              </button>
              <button
                class="rounded-xl border border-[var(--app-border)] px-3 py-2 disabled:cursor-not-allowed disabled:opacity-40"
                :disabled="!behaviorHasNext || behaviorLoading"
                type="button"
                @click="loadBehaviors(behaviorPage.pageNo + 1)"
              >
                下一页
              </button>
            </div>
          </div>
        </section>
      </aside>
    </div>
  </section>
</template>
