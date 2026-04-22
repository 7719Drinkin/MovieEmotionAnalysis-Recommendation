<script setup lang="ts">
import { onMounted, ref } from 'vue'
import {
  fetchHotRecommendations,
  fetchPersonalizedRecommendations,
  submitRecommendationFeedback,
} from '@/api/recommendation'
import { useAuthStore } from '@/stores/auth'
import type { RecommendationItemVO } from '@/types/api'

type ActiveFeedbackType = 'NOT_INTERESTED' | 'ALREADY_WATCHED'

const authStore = useAuthStore()
const hotRecommendations = ref<RecommendationItemVO[]>([])
const personalRecommendations = ref<RecommendationItemVO[]>([])
const recommendationLoading = ref(false)
const recommendationError = ref('')
const recommendationNotice = ref('')
const activeFeedbackKeys = ref(new Set<string>())
const reportedExposureKeys = new Set<string>()

const activeFeedbackOptions: Array<{ type: ActiveFeedbackType, label: string }> = [
  { type: 'NOT_INTERESTED', label: '不感兴趣' },
  { type: 'ALREADY_WATCHED', label: '已看过' },
]

const metrics = [
  { label: '主数据来源', value: 'TMDb API', note: '中文参数 zh-CN' },
  { label: '缓存层', value: 'Redis', note: '详情页与推荐结果缓存' },
  { label: 'ETL 执行', value: 'Python', note: '管理员可实时触发' },
  { label: '情感分析', value: 'SnowNLP', note: '中文评论一期基线模型' },
]

const workstreams = [
  'Spring Boot 4 + MyBatis + Redis 的基础分层',
  'Vue 3 + TypeScript + Tailwind + Element Plus 页面骨架',
  'TMDb 同步、任务协议、错误码与缓存规约',
]

async function loadRecommendations() {
  recommendationLoading.value = true
  recommendationError.value = ''
  recommendationNotice.value = ''
  try {
    await authStore.ensureLoaded()
    hotRecommendations.value = await fetchHotRecommendations({ scene: 'HOME', limit: 6 })
    if (authStore.isAuthenticated) {
      personalRecommendations.value = await fetchPersonalizedRecommendations({ limit: 6 })
    } else {
      personalRecommendations.value = []
    }
    reportRecommendationExposures(hotRecommendations.value, 'HOME_HOT')
    reportRecommendationExposures(personalRecommendations.value, 'HOME_PERSONAL')
  } catch (error) {
    recommendationError.value = error instanceof Error ? error.message : '推荐结果加载失败'
  } finally {
    recommendationLoading.value = false
  }
}

function formatScore(score: string | number) {
  const value = Number(score)
  return Number.isFinite(value) ? value.toFixed(1) : '0.0'
}

function reportRecommendationClick(movie: RecommendationItemVO) {
  if (!authStore.isAuthenticated) {
    return
  }
  void submitRecommendationFeedback({
    recommendationId: movie.recommendationId,
    feedbackType: 'CLICK',
    targetMovieId: movie.movieId,
  }).catch(() => undefined)
}

function reportRecommendationExposures(items: RecommendationItemVO[], sceneCode: string) {
  if (!authStore.isAuthenticated || items.length === 0) {
    return
  }
  const tasks = items
    .filter((item) => {
      const key = `${sceneCode}:${item.movieId}`
      if (reportedExposureKeys.has(key)) {
        return false
      }
      reportedExposureKeys.add(key)
      return true
    })
    .map((item) => submitRecommendationFeedback({
      recommendationId: item.recommendationId,
      feedbackType: 'EXPOSURE',
      targetMovieId: item.movieId,
    }))
  void Promise.allSettled(tasks)
}

async function submitActiveRecommendationFeedback(
  movie: RecommendationItemVO,
  feedbackType: ActiveFeedbackType,
  sceneCode: string,
) {
  if (!authStore.isAuthenticated) {
    recommendationNotice.value = '请先登录后再反馈推荐结果。'
    return
  }
  const key = feedbackKey(movie.movieId, feedbackType, sceneCode)
  if (activeFeedbackKeys.value.has(key)) {
    return
  }
  markFeedbackSubmitting(key)
  recommendationError.value = ''
  recommendationNotice.value = ''
  try {
    await submitRecommendationFeedback({
      recommendationId: movie.recommendationId,
      feedbackType,
      targetMovieId: movie.movieId,
    })
    removeRecommendationFromHome(movie.movieId)
    recommendationNotice.value = feedbackType === 'NOT_INTERESTED'
      ? '已记录“不感兴趣”，并从当前推荐中移除。'
      : '已记录“已看过”，并从当前推荐中移除。'
  } catch (error) {
    recommendationError.value = error instanceof Error ? error.message : '推荐反馈提交失败'
  } finally {
    unmarkFeedbackSubmitting(key)
  }
}

function isSubmittingFeedback(movieId: number, feedbackType: ActiveFeedbackType, sceneCode: string) {
  return activeFeedbackKeys.value.has(feedbackKey(movieId, feedbackType, sceneCode))
}

function feedbackKey(movieId: number, feedbackType: ActiveFeedbackType, sceneCode: string) {
  return `${sceneCode}:${movieId}:${feedbackType}`
}

function markFeedbackSubmitting(key: string) {
  const next = new Set(activeFeedbackKeys.value)
  next.add(key)
  activeFeedbackKeys.value = next
}

function unmarkFeedbackSubmitting(key: string) {
  const next = new Set(activeFeedbackKeys.value)
  next.delete(key)
  activeFeedbackKeys.value = next
}

function removeRecommendationFromHome(movieId: number) {
  hotRecommendations.value = hotRecommendations.value.filter((item) => item.movieId !== movieId)
  personalRecommendations.value = personalRecommendations.value.filter((item) => item.movieId !== movieId)
}

onMounted(() => {
  void loadRecommendations()
})
</script>

<template>
  <section class="space-y-6">
    <div class="grid gap-5 lg:grid-cols-[1.1fr_0.9fr]">
      <div class="rounded-[32px] border border-[var(--app-border)] bg-[var(--app-surface-strong)] p-6 shadow-[0_18px_60px_rgba(120,53,15,0.08)]">
        <p class="text-sm font-medium uppercase tracking-[0.28em] text-[var(--app-muted)]">Project Baseline</p>
        <h2 class="mt-4 max-w-3xl text-4xl font-semibold leading-tight text-slate-900">
          电影数据分析与推荐系统的前后端骨架已经围绕原始需求文档收束到同一条技术线。
        </h2>
        <p class="mt-4 max-w-3xl text-sm leading-7 text-[var(--app-muted)]">
          当前骨架只解决“结构、依赖、目录、环境和未来接口承载方式”，不提前透支真实业务实现。这样后续接 MyBatis、任务调度、推荐算法和分析图表时不会被模板代码反向绑架。
        </p>

        <div class="mt-6 flex flex-wrap gap-3">
          <span class="rounded-full bg-amber-100 px-4 py-2 text-sm font-medium text-amber-900">Spring Boot 4.0.5</span>
          <span class="rounded-full bg-emerald-100 px-4 py-2 text-sm font-medium text-emerald-900">Vue 3 + TypeScript</span>
          <span class="rounded-full bg-sky-100 px-4 py-2 text-sm font-medium text-sky-900">Tailwind CSS 4</span>
          <span class="rounded-full bg-rose-100 px-4 py-2 text-sm font-medium text-rose-900">TMDb + Redis + Python ETL</span>
        </div>
      </div>

      <div class="rounded-[32px] bg-slate-900 p-6 text-white shadow-[0_22px_80px_rgba(15,23,42,0.25)]">
        <p class="text-sm font-medium uppercase tracking-[0.28em] text-amber-200/85">Current Focus</p>
        <ol class="mt-4 space-y-4 text-sm leading-7 text-slate-200">
          <li v-for="item in workstreams" :key="item" class="rounded-2xl bg-white/8 px-4 py-3">
            {{ item }}
          </li>
        </ol>
      </div>
    </div>

    <div class="grid gap-4 md:grid-cols-2 xl:grid-cols-4">
      <article
        v-for="metric in metrics"
        :key="metric.label"
        class="rounded-[24px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5"
      >
        <p class="text-sm text-[var(--app-muted)]">{{ metric.label }}</p>
        <h3 class="mt-3 text-2xl font-semibold text-slate-900">{{ metric.value }}</h3>
        <p class="mt-2 text-sm leading-6 text-[var(--app-muted)]">{{ metric.note }}</p>
      </article>
    </div>

    <section
      class="rounded-[32px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5"
      data-e2e="recommendation-home"
    >
      <div class="flex flex-col gap-3 lg:flex-row lg:items-end lg:justify-between">
        <div>
          <p class="text-xs uppercase tracking-[0.26em] text-[var(--app-muted)]">Recommendation Rules</p>
          <h2 class="mt-2 text-2xl font-semibold text-slate-950">规则推荐第一版</h2>
          <p class="mt-3 max-w-3xl text-sm leading-7 text-[var(--app-muted)]">
            当前推荐由评分、评分人数、收藏、评论热度和用户类型偏好实时计算，并写入 Redis 缓存。后续离线任务接入后，接口语义保持不变。
          </p>
        </div>
        <button
          class="rounded-2xl border border-[var(--app-border)] bg-white/80 px-4 py-2 text-sm font-semibold text-slate-700 transition hover:bg-white disabled:cursor-not-allowed disabled:opacity-50"
          :disabled="recommendationLoading"
          type="button"
          @click="loadRecommendations"
        >
          {{ recommendationLoading ? '刷新中...' : '刷新推荐' }}
        </button>
      </div>

      <p
        v-if="recommendationError"
        class="mt-4 rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
      >
        {{ recommendationError }}
      </p>
      <p
        v-if="recommendationNotice"
        class="mt-4 rounded-2xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-700"
      >
        {{ recommendationNotice }}
      </p>

      <div
        v-if="recommendationLoading"
        class="mt-5 rounded-2xl border border-dashed border-amber-300 bg-amber-50/70 p-5 text-sm text-amber-900"
      >
        正在加载推荐结果...
      </div>

      <div
        v-else
        class="mt-5 grid gap-5 xl:grid-cols-2"
      >
        <div>
          <div class="flex items-center justify-between">
            <h3 class="text-lg font-semibold text-slate-900">热门推荐</h3>
            <RouterLink
              class="text-sm font-semibold text-[var(--app-accent-strong)]"
              to="/movies"
            >
              浏览更多
            </RouterLink>
          </div>
          <div
            v-if="hotRecommendations.length === 0"
            class="mt-3 rounded-2xl border border-dashed border-slate-300 bg-white/70 p-4 text-sm text-[var(--app-muted)]"
          >
            暂无推荐结果。请先同步 TMDb 电影数据。
          </div>
          <div
            v-else
            class="mt-3 space-y-3"
          >
            <article
              v-for="movie in hotRecommendations"
              :key="`hot-${movie.movieId}`"
              class="rounded-[22px] border border-[var(--app-border)] bg-white/80 p-3 transition hover:-translate-y-0.5 hover:bg-white"
            >
              <RouterLink
                class="grid grid-cols-[76px_1fr] gap-3"
                :to="`/movies/${movie.movieId}`"
                @click="reportRecommendationClick(movie)"
              >
                <div class="h-28 overflow-hidden rounded-2xl bg-slate-200">
                  <img
                    v-if="movie.posterUrl"
                    :alt="movie.title"
                    :src="movie.posterUrl"
                    class="h-full w-full object-cover"
                  >
                </div>
                <div class="min-w-0">
                  <div class="flex items-start justify-between gap-3">
                    <h4 class="line-clamp-2 font-semibold text-slate-950">{{ movie.title }}</h4>
                    <span class="rounded-full bg-slate-950 px-3 py-1 text-xs font-semibold text-white">
                      {{ formatScore(movie.avgScore) }}
                    </span>
                  </div>
                  <p class="mt-2 line-clamp-2 text-sm leading-6 text-[var(--app-muted)]">{{ movie.reason }}</p>
                </div>
              </RouterLink>
              <div
                v-if="authStore.isAuthenticated"
                class="mt-3 flex flex-wrap gap-2 border-t border-slate-100 pt-3"
              >
                <button
                  v-for="option in activeFeedbackOptions"
                  :key="`hot-${movie.movieId}-${option.type}`"
                  class="rounded-full border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-slate-600 transition hover:border-amber-300 hover:text-amber-900 disabled:cursor-not-allowed disabled:opacity-50"
                  :data-e2e="`home-rec-feedback-${option.type.toLowerCase()}`"
                  :disabled="isSubmittingFeedback(movie.movieId, option.type, 'HOME_HOT')"
                  type="button"
                  @click="submitActiveRecommendationFeedback(movie, option.type, 'HOME_HOT')"
                >
                  {{ isSubmittingFeedback(movie.movieId, option.type, 'HOME_HOT') ? '提交中...' : option.label }}
                </button>
              </div>
            </article>
          </div>
        </div>

        <div>
          <div class="flex items-center justify-between">
            <h3 class="text-lg font-semibold text-slate-900">个性化推荐</h3>
            <RouterLink
              v-if="!authStore.isAuthenticated"
              class="text-sm font-semibold text-[var(--app-accent-strong)]"
              to="/login"
            >
              登录后查看
            </RouterLink>
          </div>
          <div
            v-if="!authStore.isAuthenticated"
            class="mt-3 rounded-2xl border border-dashed border-amber-300 bg-amber-50/70 p-5 text-sm leading-7 text-amber-900"
          >
            登录并完成评分、收藏或评论后，系统会根据你的类型偏好生成个人推荐。
          </div>
          <div
            v-else-if="personalRecommendations.length === 0"
            class="mt-3 rounded-2xl border border-dashed border-slate-300 bg-white/70 p-4 text-sm text-[var(--app-muted)]"
          >
            暂无个人推荐结果，继续浏览、评分或收藏电影后会逐步生成。
          </div>
          <div
            v-else
            class="mt-3 space-y-3"
          >
            <article
              v-for="movie in personalRecommendations"
              :key="`personal-${movie.movieId}`"
              class="rounded-[22px] border border-[var(--app-border)] bg-white/80 p-3 transition hover:-translate-y-0.5 hover:bg-white"
            >
              <RouterLink
                class="grid grid-cols-[76px_1fr] gap-3"
                :to="`/movies/${movie.movieId}`"
                @click="reportRecommendationClick(movie)"
              >
                <div class="h-28 overflow-hidden rounded-2xl bg-slate-200">
                  <img
                    v-if="movie.posterUrl"
                    :alt="movie.title"
                    :src="movie.posterUrl"
                    class="h-full w-full object-cover"
                  >
                </div>
                <div class="min-w-0">
                  <div class="flex items-start justify-between gap-3">
                    <h4 class="line-clamp-2 font-semibold text-slate-950">{{ movie.title }}</h4>
                    <span class="rounded-full bg-amber-100 px-3 py-1 text-xs font-semibold text-amber-900">
                      {{ formatScore(movie.score) }}
                    </span>
                  </div>
                  <p class="mt-2 line-clamp-2 text-sm leading-6 text-[var(--app-muted)]">{{ movie.reason }}</p>
                </div>
              </RouterLink>
              <div
                v-if="authStore.isAuthenticated"
                class="mt-3 flex flex-wrap gap-2 border-t border-slate-100 pt-3"
              >
                <button
                  v-for="option in activeFeedbackOptions"
                  :key="`personal-${movie.movieId}-${option.type}`"
                  class="rounded-full border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-slate-600 transition hover:border-amber-300 hover:text-amber-900 disabled:cursor-not-allowed disabled:opacity-50"
                  :data-e2e="`home-rec-feedback-${option.type.toLowerCase()}`"
                  :disabled="isSubmittingFeedback(movie.movieId, option.type, 'HOME_PERSONAL')"
                  type="button"
                  @click="submitActiveRecommendationFeedback(movie, option.type, 'HOME_PERSONAL')"
                >
                  {{ isSubmittingFeedback(movie.movieId, option.type, 'HOME_PERSONAL') ? '提交中...' : option.label }}
                </button>
              </div>
            </article>
          </div>
        </div>
      </div>
    </section>
  </section>
</template>
