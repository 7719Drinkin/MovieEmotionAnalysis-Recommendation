<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { changeMyPassword, fetchMyFavorites, fetchMyProfile, fetchMyRatings, fetchMyReviews, updateMyProfile } from '@/api/user'
import { useAuthStore } from '@/stores/auth'
import type { FavoriteItemVO, PageResponse, UserProfileVO, UserRatingVO, UserReviewVO } from '@/types/api'

const router = useRouter()
const authStore = useAuthStore()

const profile = ref<UserProfileVO | null>(null)
const reviews = ref<PageResponse<UserReviewVO>>({
  pageNo: 1,
  pageSize: 5,
  total: 0,
  totalPages: 0,
  records: [],
})
const ratings = ref<PageResponse<UserRatingVO>>({
  pageNo: 1,
  pageSize: 5,
  total: 0,
  totalPages: 0,
  records: [],
})
const favorites = ref<PageResponse<FavoriteItemVO>>({
  pageNo: 1,
  pageSize: 6,
  total: 0,
  totalPages: 0,
  records: [],
})
const profileForm = ref({
  nickname: '',
  avatarUrl: '',
  bio: '',
  gender: '',
  birthday: '',
  email: '',
  phone: '',
})
const passwordForm = ref({
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
})
const reviewStatus = ref('')
const loading = ref(false)
const profileSaving = ref(false)
const passwordSaving = ref(false)
const errorMessage = ref('')
const successMessage = ref('')

const statusOptions = [
  { label: '全部可见记录', value: '' },
  { label: '待审核', value: 'PENDING' },
  { label: '已通过', value: 'APPROVED' },
  { label: '已驳回', value: 'REJECTED' },
]

const profileInitial = computed(() => profile.value?.nickname?.slice(0, 1) || profile.value?.username?.slice(0, 1) || 'U')

async function loadAll() {
  loading.value = true
  errorMessage.value = ''
  try {
    const [profileResponse, reviewResponse, ratingResponse, favoriteResponse] = await Promise.all([
      fetchMyProfile(),
      fetchMyReviews({ auditStatus: reviewStatus.value || undefined, pageNo: 1, pageSize: reviews.value.pageSize }),
      fetchMyRatings(1, ratings.value.pageSize),
      fetchMyFavorites({ pageNo: 1, pageSize: favorites.value.pageSize }),
    ])
    profile.value = profileResponse
    fillProfileForm(profileResponse)
    reviews.value = reviewResponse
    ratings.value = ratingResponse
    favorites.value = favoriteResponse
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '个人中心数据加载失败'
  } finally {
    loading.value = false
  }
}

async function loadReviews(targetPage = 1) {
  errorMessage.value = ''
  try {
    reviews.value = await fetchMyReviews({
      auditStatus: reviewStatus.value || undefined,
      pageNo: targetPage,
      pageSize: reviews.value.pageSize,
    })
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '我的评论加载失败'
  }
}

async function loadRatings(targetPage = 1) {
  errorMessage.value = ''
  try {
    ratings.value = await fetchMyRatings(targetPage, ratings.value.pageSize)
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '我的评分加载失败'
  }
}

async function loadFavorites(targetPage = 1) {
  errorMessage.value = ''
  try {
    favorites.value = await fetchMyFavorites({ pageNo: targetPage, pageSize: favorites.value.pageSize })
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '我的收藏加载失败'
  }
}

async function submitProfile() {
  profileSaving.value = true
  errorMessage.value = ''
  successMessage.value = ''
  try {
    const updatedProfile = await updateMyProfile({
      nickname: profileForm.value.nickname.trim(),
      avatarUrl: normalizeOptional(profileForm.value.avatarUrl),
      bio: normalizeOptional(profileForm.value.bio),
      gender: normalizeOptional(profileForm.value.gender),
      birthday: normalizeOptional(profileForm.value.birthday),
      email: normalizeOptional(profileForm.value.email),
      phone: normalizeOptional(profileForm.value.phone),
    })
    profile.value = updatedProfile
    fillProfileForm(updatedProfile)
    if (authStore.user) {
      authStore.user = {
        ...authStore.user,
        nickname: updatedProfile.nickname,
        avatarUrl: updatedProfile.avatarUrl,
      }
    }
    successMessage.value = '个人资料已更新'
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '个人资料保存失败'
  } finally {
    profileSaving.value = false
  }
}

async function submitPassword() {
  passwordSaving.value = true
  errorMessage.value = ''
  successMessage.value = ''
  try {
    await changeMyPassword({
      oldPassword: passwordForm.value.oldPassword,
      newPassword: passwordForm.value.newPassword,
      confirmPassword: passwordForm.value.confirmPassword,
    })
    authStore.clearSession()
    await router.push({ name: 'login', query: { redirect: '/me' } })
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '密码修改失败'
  } finally {
    passwordSaving.value = false
  }
}

function fillProfileForm(nextProfile: UserProfileVO) {
  profileForm.value = {
    nickname: nextProfile.nickname ?? '',
    avatarUrl: nextProfile.avatarUrl ?? '',
    bio: nextProfile.bio ?? '',
    gender: nextProfile.gender ?? '',
    birthday: nextProfile.birthday ?? '',
    email: nextProfile.email ?? '',
    phone: nextProfile.phone ?? '',
  }
}

function normalizeOptional(value: string) {
  const normalized = value.trim()
  return normalized.length > 0 ? normalized : null
}

function statusText(status: string) {
  if (status === 'PENDING') return '待审核'
  if (status === 'APPROVED') return '已通过'
  if (status === 'REJECTED') return '已驳回'
  if (status === 'DELETED') return '已删除'
  return status
}

function sentimentText(label?: string | null) {
  if (label === 'POSITIVE') return '正向'
  if (label === 'NEGATIVE') return '负向'
  if (label === 'NEUTRAL') return '中性'
  return '未分析'
}

function formatDate(value?: string | null) {
  if (!value) return '暂无'
  return value.replace('T', ' ').slice(0, 19)
}

onMounted(() => {
  void loadAll()
})
</script>

<template>
  <section
    class="deck-workspace"
    data-e2e="user-center-page"
  >
    <aside class="deck-sidebar-dark deck-sidebar p-5">
      <p class="deck-kicker text-stone-400">User Workspace</p>
      <h2 class="mt-3 font-[var(--font-display)] text-5xl font-black uppercase leading-none tracking-[-0.04em] text-stone-50">
        个人中心
      </h2>
      <p class="mt-4 text-sm leading-7 text-stone-300">
        管理资料、查看评分与评论审核状态。修改密码后当前 JWT 会写入 Redis 黑名单。
      </p>
      <div class="mt-6 rounded-[24px] border border-white/10 bg-white/[0.06] p-4">
        <div class="flex items-center gap-4">
          <img
            v-if="profile?.avatarUrl"
            :alt="profile.nickname"
            class="h-16 w-16 rounded-[22px] object-cover"
            :src="profile.avatarUrl"
          >
          <div
            v-else
            class="flex h-16 w-16 items-center justify-center rounded-[22px] bg-amber-300 text-2xl font-black text-neutral-950"
          >
            {{ profileInitial }}
          </div>
          <div class="min-w-0">
            <p class="truncate text-lg font-black text-stone-50">{{ profile?.nickname || authStore.user?.nickname || '当前用户' }}</p>
            <p class="mt-1 text-sm text-stone-400">{{ profile?.username }} · {{ profile?.roleCode }}</p>
          </div>
        </div>
        <div class="mt-5 grid grid-cols-3 gap-2 text-center">
          <div class="rounded-[18px] bg-white/[0.08] p-3">
            <p class="text-2xl font-black text-amber-200">{{ profile?.reviewCount ?? 0 }}</p>
            <p class="mt-1 text-xs text-stone-400">评论</p>
          </div>
          <div class="rounded-[18px] bg-white/[0.08] p-3">
            <p class="text-2xl font-black text-amber-200">{{ profile?.ratingCount ?? 0 }}</p>
            <p class="mt-1 text-xs text-stone-400">评分</p>
          </div>
          <div class="rounded-[18px] bg-white/[0.08] p-3">
            <p class="text-2xl font-black text-amber-200">{{ profile?.favoriteCount ?? 0 }}</p>
            <p class="mt-1 text-xs text-stone-400">收藏</p>
          </div>
        </div>
      </div>
      <button
        class="deck-button deck-button-warning mt-5 w-full"
        :disabled="loading"
        type="button"
        @click="loadAll"
      >
        {{ loading ? '刷新中...' : '刷新个人数据' }}
      </button>
    </aside>

    <div class="space-y-4">
      <section class="deck-panel-strong p-5 sm:p-6">
        <p class="deck-kicker">Account Console</p>
        <h3 class="mt-2 deck-heading">资料、互动记录与安全设置</h3>
        <p class="mt-3 deck-copy">
          右侧工作区按维护、评论、评分、收藏分组，保持个人数据查看路径清晰。
        </p>
      </section>

    <p
      v-if="errorMessage"
      class="deck-alert deck-alert-error"
    >
      {{ errorMessage }}
    </p>
    <p
      v-if="successMessage"
      class="deck-alert deck-alert-success"
    >
      {{ successMessage }}
    </p>

    <div
      v-if="loading"
      class="rounded-[28px] border border-[var(--app-border)] bg-white/75 p-8 text-sm text-[var(--app-muted)]"
    >
      正在加载个人中心数据...
    </div>

    <div
      v-else
      class="grid gap-5 xl:grid-cols-[0.95fr_1.05fr]"
    >
      <div class="space-y-5">
        <form
          class="rounded-[30px] border border-[var(--app-border)] bg-[var(--app-surface)] p-6 shadow-[0_16px_50px_rgba(120,53,15,0.06)]"
          @submit.prevent="submitProfile"
        >
          <div class="flex items-center justify-between gap-4">
            <div>
              <p class="text-xs font-semibold uppercase tracking-[0.28em] text-[var(--app-muted)]">Profile</p>
              <h3 class="mt-2 text-2xl font-semibold text-slate-950">资料维护</h3>
            </div>
            <button
              class="rounded-2xl bg-[var(--app-accent-strong)] px-5 py-3 text-sm font-semibold text-white transition hover:bg-[var(--app-accent)] disabled:cursor-not-allowed disabled:opacity-50"
              :disabled="profileSaving"
              type="submit"
            >
              {{ profileSaving ? '保存中...' : '保存资料' }}
            </button>
          </div>

          <div class="mt-5 grid gap-4 md:grid-cols-2">
            <label class="block text-sm font-semibold text-slate-800">
              昵称
              <input
                v-model="profileForm.nickname"
                class="mt-2 w-full rounded-2xl border border-[var(--app-border)] bg-white px-4 py-3 text-sm outline-none transition focus:border-amber-400"
                maxlength="24"
                minlength="2"
                required
              >
            </label>
            <label class="block text-sm font-semibold text-slate-800">
              头像 URL
              <input
                v-model="profileForm.avatarUrl"
                class="mt-2 w-full rounded-2xl border border-[var(--app-border)] bg-white px-4 py-3 text-sm outline-none transition focus:border-amber-400"
                maxlength="512"
              >
            </label>
            <label class="block text-sm font-semibold text-slate-800">
              邮箱
              <input
                v-model="profileForm.email"
                class="mt-2 w-full rounded-2xl border border-[var(--app-border)] bg-white px-4 py-3 text-sm outline-none transition focus:border-amber-400"
                maxlength="128"
                type="email"
              >
            </label>
            <label class="block text-sm font-semibold text-slate-800">
              手机号
              <input
                v-model="profileForm.phone"
                class="mt-2 w-full rounded-2xl border border-[var(--app-border)] bg-white px-4 py-3 text-sm outline-none transition focus:border-amber-400"
                maxlength="32"
              >
            </label>
            <label class="block text-sm font-semibold text-slate-800">
              性别
              <input
                v-model="profileForm.gender"
                class="mt-2 w-full rounded-2xl border border-[var(--app-border)] bg-white px-4 py-3 text-sm outline-none transition focus:border-amber-400"
                maxlength="16"
                placeholder="可选"
              >
            </label>
            <label class="block text-sm font-semibold text-slate-800">
              生日
              <input
                v-model="profileForm.birthday"
                class="mt-2 w-full rounded-2xl border border-[var(--app-border)] bg-white px-4 py-3 text-sm outline-none transition focus:border-amber-400"
                type="date"
              >
            </label>
          </div>

          <label class="mt-4 block text-sm font-semibold text-slate-800">
            简介
            <textarea
              v-model="profileForm.bio"
              class="mt-2 min-h-24 w-full rounded-2xl border border-[var(--app-border)] bg-white px-4 py-3 text-sm outline-none transition focus:border-amber-400"
              maxlength="255"
              placeholder="写一点观影偏好或个人说明"
            ></textarea>
          </label>
        </form>

        <form
          class="rounded-[30px] border border-[var(--app-border)] bg-[var(--app-surface)] p-6"
          @submit.prevent="submitPassword"
        >
          <p class="text-xs font-semibold uppercase tracking-[0.28em] text-[var(--app-muted)]">Security</p>
          <h3 class="mt-2 text-2xl font-semibold text-slate-950">修改密码</h3>
          <p class="mt-3 text-sm leading-6 text-[var(--app-muted)]">
            新密码要求 8 到 20 位，并同时包含字母和数字。修改后需要重新登录。
          </p>
          <div class="mt-5 space-y-4">
            <input
              v-model="passwordForm.oldPassword"
              autocomplete="current-password"
              class="w-full rounded-2xl border border-[var(--app-border)] bg-white px-4 py-3 text-sm outline-none transition focus:border-amber-400"
              placeholder="原密码"
              required
              type="password"
            >
            <input
              v-model="passwordForm.newPassword"
              autocomplete="new-password"
              class="w-full rounded-2xl border border-[var(--app-border)] bg-white px-4 py-3 text-sm outline-none transition focus:border-amber-400"
              placeholder="新密码"
              required
              type="password"
            >
            <input
              v-model="passwordForm.confirmPassword"
              autocomplete="new-password"
              class="w-full rounded-2xl border border-[var(--app-border)] bg-white px-4 py-3 text-sm outline-none transition focus:border-amber-400"
              placeholder="确认新密码"
              required
              type="password"
            >
            <button
              class="w-full rounded-2xl bg-slate-950 px-5 py-3 text-sm font-semibold text-white transition hover:bg-slate-800 disabled:cursor-not-allowed disabled:opacity-50"
              :disabled="passwordSaving"
              type="submit"
            >
              {{ passwordSaving ? '修改中...' : '修改密码并重新登录' }}
            </button>
          </div>
        </form>
      </div>

      <div class="space-y-5">
        <section class="rounded-[30px] border border-[var(--app-border)] bg-[var(--app-surface)] p-6">
          <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
            <div>
              <p class="text-xs font-semibold uppercase tracking-[0.28em] text-[var(--app-muted)]">My Reviews</p>
              <h3 class="mt-2 text-2xl font-semibold text-slate-950">我的评论</h3>
            </div>
            <select
              v-model="reviewStatus"
              class="rounded-2xl border border-[var(--app-border)] bg-white px-4 py-3 text-sm outline-none transition focus:border-amber-400"
              @change="loadReviews(1)"
            >
              <option
                v-for="option in statusOptions"
                :key="option.value || 'ALL'"
                :value="option.value"
              >
                {{ option.label }}
              </option>
            </select>
          </div>

          <div
            v-if="reviews.records.length === 0"
            class="mt-5 rounded-2xl border border-dashed border-amber-300 bg-amber-50/70 p-5 text-sm text-amber-900"
          >
            暂无评论记录。
          </div>
          <div
            v-else
            class="mt-5 space-y-3"
          >
            <article
              v-for="review in reviews.records"
              :key="review.reviewId"
              class="rounded-2xl border border-[var(--app-border)] bg-white/75 p-4"
            >
              <div class="flex flex-wrap items-center gap-2">
                <span class="rounded-full bg-blue-100 px-3 py-1 text-xs font-semibold text-blue-800">
                  {{ statusText(review.auditStatus) }}
                </span>
                <span class="rounded-full bg-slate-100 px-3 py-1 text-xs font-semibold text-slate-700">
                  {{ sentimentText(review.sentimentLabel) }}
                </span>
                <span class="text-xs text-[var(--app-muted)]">{{ formatDate(review.createdAt) }}</span>
              </div>
              <RouterLink
                class="mt-3 block text-lg font-semibold text-slate-950 transition hover:text-[var(--app-accent-strong)]"
                :to="`/movies/${review.movieId}`"
              >
                {{ review.movieTitle }}
              </RouterLink>
              <p class="mt-2 line-clamp-3 text-sm leading-6 text-slate-700">{{ review.content }}</p>
              <p class="mt-3 text-xs text-[var(--app-muted)]">
                评分 {{ review.score ?? '未评分' }} · {{ review.likeCount }} 赞 · 更新于 {{ formatDate(review.updatedAt) }}
              </p>
            </article>
          </div>

          <div class="mt-5 flex justify-between text-sm text-[var(--app-muted)]">
            <span>第 {{ reviews.pageNo }} / {{ reviews.totalPages || 1 }} 页，共 {{ reviews.total }} 条</span>
            <div class="flex gap-2">
              <button
                class="rounded-xl border border-[var(--app-border)] bg-white px-3 py-1.5 font-semibold text-slate-700 disabled:opacity-50"
                :disabled="reviews.pageNo <= 1"
                type="button"
                @click="loadReviews(reviews.pageNo - 1)"
              >
                上一页
              </button>
              <button
                class="rounded-xl border border-[var(--app-border)] bg-white px-3 py-1.5 font-semibold text-slate-700 disabled:opacity-50"
                :disabled="reviews.pageNo >= reviews.totalPages"
                type="button"
                @click="loadReviews(reviews.pageNo + 1)"
              >
                下一页
              </button>
            </div>
          </div>
        </section>

        <section class="rounded-[30px] border border-[var(--app-border)] bg-[var(--app-surface)] p-6">
          <p class="text-xs font-semibold uppercase tracking-[0.28em] text-[var(--app-muted)]">My Ratings</p>
          <h3 class="mt-2 text-2xl font-semibold text-slate-950">我的评分</h3>

          <div
            v-if="ratings.records.length === 0"
            class="mt-5 rounded-2xl border border-dashed border-amber-300 bg-amber-50/70 p-5 text-sm text-amber-900"
          >
            暂无评分记录。
          </div>
          <div
            v-else
            class="mt-5 grid gap-3 sm:grid-cols-2"
          >
            <RouterLink
              v-for="rating in ratings.records"
              :key="rating.ratingId"
              class="rounded-2xl border border-[var(--app-border)] bg-white/75 p-4 transition hover:-translate-y-0.5 hover:bg-white"
              :to="`/movies/${rating.movieId}`"
            >
              <p class="text-lg font-semibold text-slate-950">{{ rating.movieTitle }}</p>
              <p class="mt-2 text-3xl font-semibold text-[var(--app-accent-strong)]">{{ rating.score }}</p>
              <p class="mt-2 text-xs text-[var(--app-muted)]">更新于 {{ formatDate(rating.updatedAt) }}</p>
            </RouterLink>
          </div>

          <div class="mt-5 flex justify-between text-sm text-[var(--app-muted)]">
            <span>第 {{ ratings.pageNo }} / {{ ratings.totalPages || 1 }} 页，共 {{ ratings.total }} 条</span>
            <div class="flex gap-2">
              <button
                class="rounded-xl border border-[var(--app-border)] bg-white px-3 py-1.5 font-semibold text-slate-700 disabled:opacity-50"
                :disabled="ratings.pageNo <= 1"
                type="button"
                @click="loadRatings(ratings.pageNo - 1)"
              >
                上一页
              </button>
              <button
                class="rounded-xl border border-[var(--app-border)] bg-white px-3 py-1.5 font-semibold text-slate-700 disabled:opacity-50"
                :disabled="ratings.pageNo >= ratings.totalPages"
                type="button"
                @click="loadRatings(ratings.pageNo + 1)"
              >
                下一页
              </button>
            </div>
          </div>
        </section>

        <section class="rounded-[30px] border border-[var(--app-border)] bg-[var(--app-surface)] p-6">
          <p class="text-xs font-semibold uppercase tracking-[0.28em] text-[var(--app-muted)]">My Favorites</p>
          <h3 class="mt-2 text-2xl font-semibold text-slate-950">我的收藏</h3>

          <div
            v-if="favorites.records.length === 0"
            class="mt-5 rounded-2xl border border-dashed border-amber-300 bg-amber-50/70 p-5 text-sm text-amber-900"
          >
            暂无收藏记录。进入电影详情页可以收藏电影。
          </div>
          <div
            v-else
            class="mt-5 grid gap-3 sm:grid-cols-2"
          >
            <RouterLink
              v-for="favorite in favorites.records"
              :key="favorite.favoriteId"
              class="group overflow-hidden rounded-2xl border border-[var(--app-border)] bg-white/75 transition hover:-translate-y-0.5 hover:bg-white"
              :to="`/movies/${favorite.targetId}`"
            >
              <div class="h-36 bg-slate-200">
                <img
                  v-if="favorite.coverUrl"
                  :alt="favorite.title"
                  class="h-full w-full object-cover transition group-hover:scale-[1.03]"
                  :src="favorite.coverUrl"
                >
              </div>
              <div class="p-4">
                <p class="text-base font-semibold text-slate-950">{{ favorite.title }}</p>
                <p class="mt-2 text-xs text-[var(--app-muted)]">收藏于 {{ formatDate(favorite.createdAt) }}</p>
              </div>
            </RouterLink>
          </div>

          <div class="mt-5 flex justify-between text-sm text-[var(--app-muted)]">
            <span>第 {{ favorites.pageNo }} / {{ favorites.totalPages || 1 }} 页，共 {{ favorites.total }} 条</span>
            <div class="flex gap-2">
              <button
                class="rounded-xl border border-[var(--app-border)] bg-white px-3 py-1.5 font-semibold text-slate-700 disabled:opacity-50"
                :disabled="favorites.pageNo <= 1"
                type="button"
                @click="loadFavorites(favorites.pageNo - 1)"
              >
                上一页
              </button>
              <button
                class="rounded-xl border border-[var(--app-border)] bg-white px-3 py-1.5 font-semibold text-slate-700 disabled:opacity-50"
                :disabled="favorites.pageNo >= favorites.totalPages"
                type="button"
                @click="loadFavorites(favorites.pageNo + 1)"
              >
                下一页
              </button>
            </div>
          </div>
        </section>
      </div>
    </div>
    </div>
  </section>
</template>
