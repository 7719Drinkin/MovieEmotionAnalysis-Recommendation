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
  <section class="space-y-4">
    <div class="grid gap-4 xl:grid-cols-[1.35fr_0.65fr]">
      <section class="panel-industrial film-strip stagger-in rounded-[34px] p-6 sm:p-8">
        <div class="relative z-10 max-w-5xl">
          <p class="film-label text-[var(--app-muted)]">Frame 001 / Requirement Baseline</p>
          <h2 class="display-title mt-4 max-w-4xl text-neutral-950">
            电影数据分析与推荐系统
          </h2>
          <p class="mt-6 max-w-3xl text-base leading-8 text-neutral-700">
            围绕 TMDb 数据源、Python ETL、Redis 缓存、SnowNLP 情感分析和规则推荐闭环，当前系统已经从文档骨架推进到可联调的电影数据工作台。
          </p>
          <div class="mt-8 grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
            <article
              v-for="metric in metrics"
              :key="metric.label"
              class="rounded-[22px] border border-black/10 bg-white/60 p-4 backdrop-blur"
            >
              <p class="film-label text-[0.6rem] text-[var(--app-muted)]">{{ metric.label }}</p>
              <h3 class="mt-3 text-xl font-black text-neutral-950">{{ metric.value }}</h3>
              <p class="mt-2 text-sm leading-6 text-neutral-600">{{ metric.note }}</p>
            </article>
          </div>
        </div>
      </section>

      <aside class="panel-dark stagger-in rounded-[34px] p-6 [animation-delay:90ms]">
        <p class="film-label text-amber-200/80">Current Focus</p>
        <div class="mt-5 space-y-3">
          <article
            v-for="(item, index) in workstreams"
            :key="item"
            class="rounded-[22px] border border-white/10 bg-white/[0.05] p-4"
          >
            <p class="font-[var(--font-mono)] text-xs font-bold text-amber-200/70">
              {{ String(index + 1).padStart(2, '0') }}
            </p>
            <p class="mt-2 text-sm leading-7 text-stone-100">{{ item }}</p>
          </article>
        </div>
        <div class="mt-6 rounded-[24px] border border-amber-300/20 bg-amber-300/10 p-4">
          <p class="film-label text-amber-100/70">Next Cut</p>
          <p class="mt-2 text-sm leading-7 text-stone-100">
            前端重构优先统一信息密度、导航结构和管理端工作台，而不是只替换颜色。
          </p>
        </div>
      </aside>
    </div>

    <section
      class="panel-industrial rounded-[34px] p-5 sm:p-6"
      data-e2e="recommendation-home"
    >
      <div class="relative z-10 flex flex-col gap-4 border-b border-black/10 pb-5 xl:flex-row xl:items-end xl:justify-between">
        <div>
          <p class="film-label text-[var(--app-muted)]">Recommendation Rules / Redis Snapshot</p>
          <h2 class="mt-2 font-[var(--font-display)] text-5xl font-black uppercase leading-none tracking-[-0.04em] text-neutral-950">
            规则推荐第一版
          </h2>
          <p class="mt-4 max-w-3xl text-sm leading-7 text-neutral-700">
            当前推荐由评分、评分人数、收藏、评论热度和用户类型偏好实时计算，并写入 Redis 缓存。后续离线任务接入后，接口语义保持不变。
          </p>
        </div>
        <button
          class="rounded-[18px] border border-black/15 bg-neutral-950 px-5 py-3 text-sm font-black text-stone-50 shadow-[0_18px_44px_rgba(0,0,0,0.22)] hover:-translate-y-0.5 hover:bg-neutral-800 disabled:cursor-not-allowed disabled:opacity-50"
          :disabled="recommendationLoading"
          type="button"
          @click="loadRecommendations"
        >
          {{ recommendationLoading ? '刷新中...' : '刷新推荐' }}
        </button>
      </div>

      <p
        v-if="recommendationError"
        class="mt-4 rounded-[20px] border border-red-300 bg-red-50 px-4 py-3 text-sm font-semibold text-red-800"
      >
        {{ recommendationError }}
      </p>
      <p
        v-if="recommendationNotice"
        class="mt-4 rounded-[20px] border border-emerald-300 bg-emerald-50 px-4 py-3 text-sm font-semibold text-emerald-800"
      >
        {{ recommendationNotice }}
      </p>

      <div
        v-if="recommendationLoading"
        class="mt-5 rounded-[24px] border border-dashed border-amber-500/60 bg-amber-100/70 p-5 text-sm font-bold text-amber-950"
      >
        正在加载推荐结果...
      </div>

      <div
        v-else
        class="relative z-10 mt-5 grid gap-5 xl:grid-cols-2"
      >
        <div class="rounded-[28px] border border-black/10 bg-white/50 p-4">
          <div class="flex items-center justify-between gap-4">
            <div>
              <p class="film-label text-[0.62rem] text-[var(--app-muted)]">Hot Deck</p>
              <h3 class="mt-1 text-2xl font-black text-neutral-950">热门推荐</h3>
            </div>
            <RouterLink
              class="rounded-full border border-black/10 bg-white/70 px-4 py-2 text-sm font-black text-neutral-800 hover:border-amber-500 hover:text-[var(--app-accent-strong)]"
              to="/movies"
            >
              浏览更多
            </RouterLink>
          </div>
          <div
            v-if="hotRecommendations.length === 0"
            class="mt-4 rounded-[22px] border border-dashed border-neutral-300 bg-white/70 p-4 text-sm text-[var(--app-muted)]"
          >
            暂无推荐结果。请先同步 TMDb 电影数据。
          </div>
          <div
            v-else
            class="mt-4 space-y-3"
          >
            <article
              v-for="movie in hotRecommendations"
              :key="`hot-${movie.movieId}`"
              class="group rounded-[24px] border border-black/10 bg-[#fbf6e8]/90 p-3 shadow-[0_10px_24px_rgba(0,0,0,0.06)] hover:-translate-y-0.5 hover:border-amber-500/50 hover:bg-white"
            >
              <RouterLink
                class="grid grid-cols-[82px_1fr] gap-4"
                :to="`/movies/${movie.movieId}`"
                @click="reportRecommendationClick(movie)"
              >
                <div class="h-[7.5rem] overflow-hidden rounded-[18px] border border-black/10 bg-neutral-900">
                  <img
                    v-if="movie.posterUrl"
                    :alt="movie.title"
                    :src="movie.posterUrl"
                    class="h-full w-full object-cover grayscale-[15%] transition duration-300 group-hover:scale-105 group-hover:grayscale-0"
                  >
                </div>
                <div class="min-w-0">
                  <div class="flex items-start justify-between gap-3">
                    <h4 class="line-clamp-2 text-lg font-black leading-snug text-neutral-950">{{ movie.title }}</h4>
                    <span class="rounded-full bg-neutral-950 px-3 py-1 font-[var(--font-mono)] text-xs font-black text-amber-200">
                      {{ formatScore(movie.avgScore) }}
                    </span>
                  </div>
                  <p class="mt-3 line-clamp-2 text-sm leading-6 text-[var(--app-muted)]">{{ movie.reason }}</p>
                </div>
              </RouterLink>
              <div
                v-if="authStore.isAuthenticated"
                class="mt-3 flex flex-wrap gap-2 border-t border-black/10 pt-3"
              >
                <button
                  v-for="option in activeFeedbackOptions"
                  :key="`hot-${movie.movieId}-${option.type}`"
                  class="rounded-full border border-black/10 bg-white/80 px-3 py-1.5 text-xs font-black text-neutral-700 hover:border-amber-500 hover:bg-amber-100 hover:text-amber-950 disabled:cursor-not-allowed disabled:opacity-50"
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

        <div class="rounded-[28px] border border-black/10 bg-neutral-950 p-4 text-stone-100">
          <div class="flex items-center justify-between gap-4">
            <div>
              <p class="film-label text-[0.62rem] text-stone-400">Personal Deck</p>
              <h3 class="mt-1 text-2xl font-black">个性化推荐</h3>
            </div>
            <RouterLink
              v-if="!authStore.isAuthenticated"
              class="rounded-full bg-amber-300 px-4 py-2 text-sm font-black text-neutral-950"
              to="/login"
            >
              登录后查看
            </RouterLink>
          </div>
          <div
            v-if="!authStore.isAuthenticated"
            class="mt-4 rounded-[22px] border border-amber-300/30 bg-amber-300/10 p-5 text-sm leading-7 text-amber-100"
          >
            登录并完成评分、收藏或评论后，系统会根据你的类型偏好生成个人推荐。
          </div>
          <div
            v-else-if="personalRecommendations.length === 0"
            class="mt-4 rounded-[22px] border border-white/10 bg-white/[0.04] p-4 text-sm text-stone-300"
          >
            暂无个人推荐结果，继续浏览、评分或收藏电影后会逐步生成。
          </div>
          <div
            v-else
            class="mt-4 space-y-3"
          >
            <article
              v-for="movie in personalRecommendations"
              :key="`personal-${movie.movieId}`"
              class="group rounded-[24px] border border-white/10 bg-white/[0.05] p-3 hover:-translate-y-0.5 hover:border-amber-300/50 hover:bg-white/[0.08]"
            >
              <RouterLink
                class="grid grid-cols-[82px_1fr] gap-4"
                :to="`/movies/${movie.movieId}`"
                @click="reportRecommendationClick(movie)"
              >
                <div class="h-[7.5rem] overflow-hidden rounded-[18px] border border-white/10 bg-black">
                  <img
                    v-if="movie.posterUrl"
                    :alt="movie.title"
                    :src="movie.posterUrl"
                    class="h-full w-full object-cover grayscale-[20%] transition duration-300 group-hover:scale-105 group-hover:grayscale-0"
                  >
                </div>
                <div class="min-w-0">
                  <div class="flex items-start justify-between gap-3">
                    <h4 class="line-clamp-2 text-lg font-black leading-snug text-stone-50">{{ movie.title }}</h4>
                    <span class="rounded-full bg-amber-300 px-3 py-1 font-[var(--font-mono)] text-xs font-black text-neutral-950">
                      {{ formatScore(movie.score) }}
                    </span>
                  </div>
                  <p class="mt-3 line-clamp-2 text-sm leading-6 text-stone-300">{{ movie.reason }}</p>
                </div>
              </RouterLink>
              <div
                v-if="authStore.isAuthenticated"
                class="mt-3 flex flex-wrap gap-2 border-t border-white/10 pt-3"
              >
                <button
                  v-for="option in activeFeedbackOptions"
                  :key="`personal-${movie.movieId}-${option.type}`"
                  class="rounded-full border border-white/10 bg-white/[0.06] px-3 py-1.5 text-xs font-black text-stone-200 hover:border-amber-300 hover:bg-amber-300 hover:text-neutral-950 disabled:cursor-not-allowed disabled:opacity-50"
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
