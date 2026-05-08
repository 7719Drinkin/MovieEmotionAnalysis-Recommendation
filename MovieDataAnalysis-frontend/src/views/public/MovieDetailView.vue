<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { createMovieReview, fetchMovieReviews, likeReview, unlikeReview, upsertMovieRating } from '@/api/community'
import { uploadImage } from '@/api/file'
import { fetchMovieCredits, fetchMovieDetail, fetchMovieMedia, recordMovieView } from '@/api/movie'
import { fetchSimilarMovies, submitRecommendationFeedback } from '@/api/recommendation'
import { addMyFavorite, deleteMyFavorite } from '@/api/user'
import { useAuthStore } from '@/stores/auth'
import type { MovieCreditVO, MovieDetailVO, MovieMediaVO, RecommendationItemVO, ReviewVO } from '@/types/api'

type ActiveFeedbackType = 'NOT_INTERESTED' | 'ALREADY_WATCHED'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const movie = ref<MovieDetailVO | null>(null)
const credits = ref<MovieCreditVO[]>([])
const media = ref<MovieMediaVO | null>(null)
const reviews = ref<ReviewVO[]>([])
const similarMovies = ref<RecommendationItemVO[]>([])
const loading = ref(false)
const submittingReview = ref(false)
const submittingRating = ref(false)
const submittingFavorite = ref(false)
const uploadingReviewImages = ref(false)
const likingReviewId = ref<number | null>(null)
const errorMessage = ref('')
const actionMessage = ref('')
const scoreInput = ref(8)
const reviewContent = ref('')
const reviewImageUrls = ref<string[]>([])
const activeFeedbackKeys = ref(new Set<string>())
const reportedExposureKeys = new Set<string>()
const reportedViewMovieIds = new Set<number>()

const activeFeedbackOptions: Array<{ type: ActiveFeedbackType, label: string }> = [
  { type: 'NOT_INTERESTED', label: '不感兴趣' },
  { type: 'ALREADY_WATCHED', label: '已看过' },
]

async function loadMovieDetail() {
  const movieId = Number(route.params.movieId)
  if (!Number.isFinite(movieId)) {
    errorMessage.value = '电影 ID 不合法'
    return
  }

  loading.value = true
  errorMessage.value = ''
  try {
    await authStore.ensureLoaded()
    const [detail, creditList, mediaInfo, reviewPage, similarList] = await Promise.all([
      fetchMovieDetail(movieId),
      fetchMovieCredits(movieId),
      fetchMovieMedia(movieId),
      fetchMovieReviews(movieId, { sortType: 'LATEST', pageNo: 1, pageSize: 10 }),
      fetchSimilarMovies(movieId, { limit: 6 }),
    ])
    movie.value = detail
    credits.value = creditList
    media.value = mediaInfo
    reviews.value = reviewPage.records
    similarMovies.value = similarList
    reportMovieView(movieId)
    reportRecommendationExposures(movieId, similarList)
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '电影详情加载失败'
  } finally {
    loading.value = false
  }
}

async function refreshReviews() {
  const movieId = Number(route.params.movieId)
  if (!Number.isFinite(movieId)) {
    return
  }
  const reviewPage = await fetchMovieReviews(movieId, { sortType: 'LATEST', pageNo: 1, pageSize: 10 })
  reviews.value = reviewPage.records
}

async function submitRating() {
  if (!await requireSignedIn()) {
    return
  }
  const movieId = Number(route.params.movieId)
  if (!Number.isFinite(movieId)) {
    return
  }
  submittingRating.value = true
  errorMessage.value = ''
  actionMessage.value = ''
  try {
    await upsertMovieRating(movieId, { score: scoreInput.value })
    actionMessage.value = '评分已保存，电影评分汇总已刷新。'
    movie.value = await fetchMovieDetail(movieId)
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '评分提交失败'
  } finally {
    submittingRating.value = false
  }
}

async function toggleFavorite() {
  if (!movie.value) {
    return
  }
  if (!await requireSignedIn()) {
    return
  }
  submittingFavorite.value = true
  errorMessage.value = ''
  actionMessage.value = ''
  try {
    if (movie.value.userFavorite) {
      await deleteMyFavorite({ targetType: 'MOVIE', targetId: movie.value.movieId })
      movie.value = { ...movie.value, userFavorite: false }
      actionMessage.value = '已取消收藏'
    } else {
      await addMyFavorite({ targetType: 'MOVIE', targetId: movie.value.movieId })
      movie.value = { ...movie.value, userFavorite: true }
      actionMessage.value = '已收藏电影，可在个人中心查看'
    }
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '收藏操作失败'
  } finally {
    submittingFavorite.value = false
  }
}

async function submitReview() {
  if (!await requireSignedIn()) {
    return
  }
  const movieId = Number(route.params.movieId)
  if (!Number.isFinite(movieId)) {
    return
  }
  if (!reviewContent.value.trim()) {
    errorMessage.value = '评论内容不能为空'
    return
  }
  submittingReview.value = true
  errorMessage.value = ''
  actionMessage.value = ''
  try {
    await createMovieReview(movieId, {
      content: reviewContent.value.trim(),
      imageUrls: reviewImageUrls.value.length > 0 ? reviewImageUrls.value : undefined,
      score: scoreInput.value,
    })
    reviewContent.value = ''
    reviewImageUrls.value = []
    actionMessage.value = '评论已提交，审核通过后会出现在评论列表，并进入后续情感分析范围。'
    await Promise.all([refreshReviews(), fetchMovieDetail(movieId).then((detail) => { movie.value = detail })])
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '评论发布失败'
  } finally {
    submittingReview.value = false
  }
}

async function uploadReviewImages(event: Event) {
  if (!await requireSignedIn()) {
    return
  }
  const input = event.target as HTMLInputElement
  const files = Array.from(input.files ?? [])
  if (files.length === 0) {
    return
  }
  if (reviewImageUrls.value.length + files.length > 9) {
    errorMessage.value = '评论图片最多上传 9 张'
    input.value = ''
    return
  }
  uploadingReviewImages.value = true
  errorMessage.value = ''
  actionMessage.value = ''
  try {
    const uploaded = await Promise.all(files.map((file) => uploadImage(file)))
    reviewImageUrls.value = [
      ...reviewImageUrls.value,
      ...uploaded.map((item) => item.fileUrl),
    ]
    actionMessage.value = `已上传 ${uploaded.length} 张评论图片。`
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '评论图片上传失败'
  } finally {
    uploadingReviewImages.value = false
    input.value = ''
  }
}

function removeReviewImage(url: string) {
  reviewImageUrls.value = reviewImageUrls.value.filter((item) => item !== url)
}

async function toggleReviewLike(review: ReviewVO) {
  if (!await requireSignedIn()) {
    return
  }
  likingReviewId.value = review.reviewId
  errorMessage.value = ''
  try {
    if (review.likedByCurrentUser) {
      await unlikeReview(review.reviewId)
      review.likedByCurrentUser = false
      review.likeCount = Math.max(0, review.likeCount - 1)
    } else {
      await likeReview(review.reviewId)
      review.likedByCurrentUser = true
      review.likeCount += 1
    }
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '点赞操作失败'
  } finally {
    likingReviewId.value = null
  }
}

async function requireSignedIn() {
  await authStore.ensureLoaded()
  if (authStore.isAuthenticated) {
    return true
  }
  actionMessage.value = '请先登录，再进行评分、评论或点赞。'
  await router.push({ name: 'login', query: { redirect: route.fullPath } })
  return false
}

function formatScore(score: string | number) {
  const value = Number(score)
  return Number.isFinite(value) ? value.toFixed(1) : '0.0'
}

function sentimentText(label?: string | null) {
  if (label === 'POSITIVE') {
    return '正向'
  }
  if (label === 'NEGATIVE') {
    return '负向'
  }
  if (label === 'NEUTRAL') {
    return '中性'
  }
  return '待分析'
}

function reportRecommendationClick(item: RecommendationItemVO) {
  if (!authStore.isAuthenticated) {
    return
  }
  void submitRecommendationFeedback({
    recommendationId: item.recommendationId,
    feedbackType: 'CLICK',
    targetMovieId: item.movieId,
  }).catch(() => undefined)
}

function reportRecommendationExposures(sourceMovieId: number, items: RecommendationItemVO[]) {
  if (!authStore.isAuthenticated || items.length === 0) {
    return
  }
  const tasks = items
    .filter((item) => {
      const key = `SIMILAR:${sourceMovieId}:${item.movieId}`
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

function reportMovieView(movieId: number) {
  if (reportedViewMovieIds.has(movieId)) {
    return
  }
  reportedViewMovieIds.add(movieId)
  void recordMovieView(movieId).catch(() => undefined)
}

async function submitActiveRecommendationFeedback(item: RecommendationItemVO, feedbackType: ActiveFeedbackType) {
  if (!await requireSignedIn()) {
    return
  }
  const sourceMovieId = Number(route.params.movieId)
  const key = feedbackKey(item.movieId, feedbackType, sourceMovieId)
  if (activeFeedbackKeys.value.has(key)) {
    return
  }
  markFeedbackSubmitting(key)
  errorMessage.value = ''
  actionMessage.value = ''
  try {
    await submitRecommendationFeedback({
      recommendationId: item.recommendationId,
      feedbackType,
      targetMovieId: item.movieId,
    })
    similarMovies.value = similarMovies.value.filter((movieItem) => movieItem.movieId !== item.movieId)
    actionMessage.value = feedbackType === 'NOT_INTERESTED'
      ? '已记录“不感兴趣”，并从相似推荐中移除。'
      : '已记录“已看过”，并从相似推荐中移除。'
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '推荐反馈提交失败'
  } finally {
    unmarkFeedbackSubmitting(key)
  }
}

function isSubmittingFeedback(movieId: number, feedbackType: ActiveFeedbackType) {
  const sourceMovieId = Number(route.params.movieId)
  return activeFeedbackKeys.value.has(feedbackKey(movieId, feedbackType, sourceMovieId))
}

function feedbackKey(movieId: number, feedbackType: ActiveFeedbackType, sourceMovieId: number) {
  return `SIMILAR:${sourceMovieId}:${movieId}:${feedbackType}`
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

watch(() => route.params.movieId, () => {
  void loadMovieDetail()
}, {
  immediate: true,
})
</script>

<template>
  <section class="space-y-5">
    <RouterLink
      class="inline-flex rounded-full border border-[var(--app-border)] bg-white/80 px-4 py-2 text-sm font-semibold text-slate-700 transition hover:bg-white"
      to="/movies"
    >
      返回电影列表
    </RouterLink>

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

    <div
      v-if="loading"
      class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-8 text-center text-sm text-[var(--app-muted)]"
    >
      正在加载电影详情...
    </div>

    <article
      v-else-if="movie"
      class="overflow-hidden rounded-[32px] border border-[var(--app-border)] bg-[var(--app-surface-strong)] shadow-[0_24px_80px_rgba(120,53,15,0.12)]"
    >
      <div class="grid gap-0 lg:grid-cols-[340px_1fr]">
        <div class="bg-slate-900 p-5">
          <div class="overflow-hidden rounded-[24px] bg-slate-800">
            <img
              v-if="movie.posterUrl"
              :alt="movie.title"
              :src="movie.posterUrl"
              class="h-[480px] w-full object-cover"
            >
            <div
              v-else
              class="flex h-[480px] w-full items-center justify-center text-sm font-semibold text-white"
            >
              No Poster
            </div>
          </div>
        </div>

        <div class="p-6 lg:p-8">
          <div class="flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
            <div>
              <p class="text-xs uppercase tracking-[0.28em] text-[var(--app-muted)]">
                {{ movie.releaseDate || '未知上映日期' }}
              </p>
              <h2 class="mt-3 text-4xl font-semibold text-slate-950">{{ movie.title }}</h2>
              <p
                v-if="movie.originalTitle"
                class="mt-2 text-sm text-[var(--app-muted)]"
              >
                {{ movie.originalTitle }}
              </p>
            </div>
            <div class="rounded-[24px] bg-slate-950 px-5 py-4 text-center text-white">
              <p class="text-xs uppercase tracking-[0.22em] text-amber-200">Score</p>
              <p class="mt-1 text-3xl font-semibold">{{ formatScore(movie.avgScore) }}</p>
              <p class="mt-1 text-xs text-slate-300">{{ movie.scoreCount }} 人评分</p>
            </div>
            <button
              :class="[
                'rounded-[24px] px-5 py-4 text-center text-sm font-semibold transition disabled:cursor-not-allowed disabled:opacity-50',
                movie.userFavorite
                  ? 'border border-amber-300 bg-amber-100 text-amber-900 hover:bg-amber-200'
                  : 'border border-slate-200 bg-white text-slate-800 hover:border-amber-300 hover:text-amber-900',
              ]"
              :disabled="submittingFavorite"
              type="button"
              @click="toggleFavorite"
            >
              {{ submittingFavorite ? '处理中...' : movie.userFavorite ? '已收藏' : '收藏电影' }}
            </button>
          </div>

          <div class="mt-6 flex flex-wrap gap-2">
            <span
              v-for="genre in movie.genreNames"
              :key="genre"
              class="rounded-full bg-amber-100 px-3 py-1 text-xs font-semibold text-amber-900"
            >
              {{ genre }}
            </span>
            <span
              v-for="tag in movie.tagNames"
              :key="tag"
              class="rounded-full bg-slate-100 px-3 py-1 text-xs font-semibold text-slate-700"
            >
              {{ tag }}
            </span>
          </div>

          <p class="mt-7 text-base leading-8 text-slate-700">
            {{ movie.summary || '暂无简介' }}
          </p>

          <div class="mt-8 grid gap-3 sm:grid-cols-3">
            <div class="rounded-2xl bg-amber-50 p-4">
              <p class="text-xs text-[var(--app-muted)]">时长</p>
              <p class="mt-1 font-semibold text-slate-900">{{ movie.runtimeMinutes || '未知' }} 分钟</p>
            </div>
            <div class="rounded-2xl bg-amber-50 p-4">
              <p class="text-xs text-[var(--app-muted)]">语言</p>
              <p class="mt-1 font-semibold text-slate-900">{{ movie.language || '未知' }}</p>
            </div>
            <div class="rounded-2xl bg-amber-50 p-4">
              <p class="text-xs text-[var(--app-muted)]">地区</p>
              <p class="mt-1 font-semibold text-slate-900">{{ movie.region || '未知' }}</p>
            </div>
          </div>

          <div class="mt-8">
            <div class="flex items-center justify-between gap-3">
              <h3 class="text-xl font-semibold text-slate-900">演职员</h3>
              <span class="text-sm text-[var(--app-muted)]">{{ credits.length }} 人</span>
            </div>
            <div
              v-if="credits.length === 0"
              class="mt-3 rounded-2xl border border-dashed border-amber-300 bg-amber-50/70 p-4 text-sm text-amber-900"
            >
              暂无演职员数据。请重新执行包含 credits 的 TMDb 同步任务。
            </div>
            <div
              v-else
              class="mt-3 grid gap-3 sm:grid-cols-2"
            >
              <article
                v-for="credit in credits"
                :key="`${credit.personId}-${credit.relationType}`"
                class="flex items-center gap-3 rounded-2xl bg-white/80 p-3"
              >
                <div class="h-12 w-12 overflow-hidden rounded-xl bg-slate-200">
                  <img
                    v-if="credit.avatarUrl"
                    :alt="credit.personName"
                    :src="credit.avatarUrl"
                    class="h-full w-full object-cover"
                  >
                </div>
                <div class="min-w-0">
                  <p class="truncate text-sm font-semibold text-slate-900">{{ credit.personName }}</p>
                  <p class="text-xs text-[var(--app-muted)]">{{ credit.relationType }}</p>
                </div>
              </article>
            </div>
          </div>

          <div class="mt-8">
            <div class="flex items-center justify-between gap-3">
              <h3 class="text-xl font-semibold text-slate-900">剧照</h3>
              <span class="text-sm text-[var(--app-muted)]">{{ media?.galleryUrls.length ?? 0 }} 张</span>
            </div>
            <div
              v-if="!media || media.galleryUrls.length === 0"
              class="mt-3 rounded-2xl border border-dashed border-amber-300 bg-amber-50/70 p-4 text-sm text-amber-900"
            >
              暂无剧照数据。请重新执行包含 images 的 TMDb 同步任务。
            </div>
            <div
              v-else
              class="mt-3 grid gap-3 sm:grid-cols-2"
            >
              <img
                v-for="url in media.galleryUrls"
                :key="url"
                :src="url"
                alt="电影剧照"
                class="h-36 w-full rounded-2xl object-cover"
              >
            </div>
          </div>
        </div>
      </div>
    </article>

    <section
      v-if="movie"
      class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5"
    >
      <div class="flex flex-col gap-2 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <p class="text-xs uppercase tracking-[0.24em] text-[var(--app-muted)]">Similar Movies</p>
          <h3 class="mt-1 text-xl font-semibold text-slate-900">相似电影推荐</h3>
        </div>
        <span class="text-sm text-[var(--app-muted)]">基于类型、标签和演职员重合度</span>
      </div>

      <div
        v-if="similarMovies.length === 0"
        class="mt-4 rounded-2xl border border-dashed border-amber-300 bg-amber-50/70 p-5 text-sm text-amber-900"
      >
        暂无相似电影结果。补全电影类型、标签或演职员数据后会自动产生。
      </div>

      <div
        v-else
        class="mt-4 grid gap-3 md:grid-cols-2 xl:grid-cols-3"
      >
        <article
          v-for="item in similarMovies"
          :key="item.movieId"
          class="rounded-[22px] border border-[var(--app-border)] bg-white/80 p-3 transition hover:-translate-y-0.5 hover:bg-white"
        >
          <RouterLink
            class="grid grid-cols-[80px_1fr] gap-3"
            :to="`/movies/${item.movieId}`"
            @click="reportRecommendationClick(item)"
          >
            <div class="h-28 overflow-hidden rounded-2xl bg-slate-200">
              <img
                v-if="item.posterUrl"
                :alt="item.title"
                :src="item.posterUrl"
                class="h-full w-full object-cover"
              >
            </div>
            <div class="min-w-0">
              <h4 class="line-clamp-2 font-semibold text-slate-950">{{ item.title }}</h4>
              <p class="mt-2 text-xs uppercase tracking-[0.2em] text-[var(--app-muted)]">
                {{ item.releaseYear ?? '未知年份' }}
              </p>
              <p class="mt-2 line-clamp-2 text-sm leading-6 text-[var(--app-muted)]">{{ item.reason }}</p>
            </div>
          </RouterLink>
          <div
            v-if="authStore.isAuthenticated"
            class="mt-3 flex flex-wrap gap-2 border-t border-slate-100 pt-3"
          >
            <button
              v-for="option in activeFeedbackOptions"
              :key="`similar-${item.movieId}-${option.type}`"
              class="rounded-full border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-slate-600 transition hover:border-amber-300 hover:text-amber-900 disabled:cursor-not-allowed disabled:opacity-50"
              :data-e2e="`similar-rec-feedback-${option.type.toLowerCase()}`"
              :disabled="isSubmittingFeedback(item.movieId, option.type)"
              type="button"
              @click="submitActiveRecommendationFeedback(item, option.type)"
            >
              {{ isSubmittingFeedback(item.movieId, option.type) ? '提交中...' : option.label }}
            </button>
          </div>
        </article>
      </div>
    </section>

    <section
      v-if="movie"
      class="grid gap-5 xl:grid-cols-[0.9fr_1.1fr]"
    >
      <article class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
        <p class="text-xs uppercase tracking-[0.24em] text-[var(--app-muted)]">User Voice</p>
        <h3 class="mt-1 text-xl font-semibold text-slate-900">评分与发表评论</h3>
        <p class="mt-3 text-sm leading-7 text-[var(--app-muted)]">
          当前版本使用 JWT 登录态识别用户。评论会默认审核通过，供后续 SnowNLP 情感分析任务读取。
        </p>
        <RouterLink
          v-if="!authStore.isAuthenticated"
          class="mt-4 inline-flex rounded-full bg-slate-950 px-4 py-2 text-sm font-semibold text-white transition hover:bg-slate-800"
          :to="{ name: 'login', query: { redirect: route.fullPath } }"
        >
          登录后参与互动
        </RouterLink>

        <label class="mt-5 block text-sm font-semibold text-slate-800">
          我的评分
          <input
            v-model.number="scoreInput"
            class="mt-2 w-full rounded-2xl border border-[var(--app-border)] bg-white px-4 py-3 text-sm outline-none transition focus:border-amber-400"
            max="10"
            min="1"
            step="0.5"
            type="number"
          >
        </label>
        <button
          class="mt-3 w-full rounded-2xl border border-slate-900 px-4 py-3 text-sm font-semibold text-slate-900 transition hover:bg-slate-950 hover:text-white disabled:cursor-not-allowed disabled:opacity-50"
          :disabled="submittingRating"
          type="button"
          @click="submitRating"
        >
          {{ submittingRating ? '保存中...' : '仅保存评分' }}
        </button>

        <label class="mt-5 block text-sm font-semibold text-slate-800">
          评论内容
          <textarea
            v-model="reviewContent"
            class="mt-2 min-h-36 w-full resize-y rounded-2xl border border-[var(--app-border)] bg-white px-4 py-3 text-sm leading-7 outline-none transition focus:border-amber-400"
            maxlength="1000"
            placeholder="写下你对这部电影的看法..."
          ></textarea>
        </label>
        <div class="mt-4 rounded-[22px] border border-dashed border-[var(--app-border)] bg-white/70 p-3">
          <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
            <div>
              <p class="text-sm font-semibold text-slate-900">评论图片</p>
              <p class="mt-1 text-xs text-[var(--app-muted)]">最多 9 张，审核通过后随评论展示。</p>
            </div>
            <label class="rounded-2xl border border-slate-200 bg-white px-4 py-2 text-center text-sm font-semibold text-slate-700 transition hover:border-amber-300 hover:text-amber-900">
              {{ uploadingReviewImages ? '上传中...' : '选择图片' }}
              <input
                class="hidden"
                :disabled="uploadingReviewImages"
                accept="image/jpeg,image/png,image/webp,image/gif"
                multiple
                type="file"
                @change="uploadReviewImages"
              >
            </label>
          </div>
          <div
            v-if="reviewImageUrls.length > 0"
            class="mt-3 grid grid-cols-3 gap-2"
          >
            <div
              v-for="url in reviewImageUrls"
              :key="url"
              class="relative overflow-hidden rounded-2xl border border-[var(--app-border)] bg-slate-100"
            >
              <img
                :src="url"
                alt="评论图片预览"
                class="h-24 w-full object-cover"
              >
              <button
                class="absolute right-1 top-1 rounded-full bg-slate-950/80 px-2 py-1 text-xs font-semibold text-white"
                type="button"
                @click="removeReviewImage(url)"
              >
                移除
              </button>
            </div>
          </div>
        </div>
        <button
          class="mt-3 w-full rounded-2xl bg-[var(--app-accent-strong)] px-4 py-3 text-sm font-semibold text-white transition hover:bg-[var(--app-accent)] disabled:cursor-not-allowed disabled:opacity-50"
          :disabled="submittingReview || uploadingReviewImages"
          type="button"
          @click="submitReview"
        >
          {{ submittingReview ? '发布中...' : '发布评论并保存评分' }}
        </button>
      </article>

      <article class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
        <div class="flex items-center justify-between gap-3">
          <div>
            <p class="text-xs uppercase tracking-[0.24em] text-[var(--app-muted)]">Reviews</p>
            <h3 class="mt-1 text-xl font-semibold text-slate-900">最新评论</h3>
          </div>
          <button
            class="rounded-2xl border border-[var(--app-border)] bg-white/80 px-4 py-2 text-sm font-semibold text-slate-700 transition hover:bg-white"
            type="button"
            @click="refreshReviews"
          >
            刷新
          </button>
        </div>

        <div
          v-if="reviews.length === 0"
          class="mt-5 rounded-2xl border border-dashed border-amber-300 bg-amber-50/70 p-5 text-sm text-amber-900"
        >
          暂无评论。发布第一条评论后，可在管理后台触发 SnowNLP 情感分析任务。
        </div>

        <div
          v-else
          class="mt-5 space-y-3"
        >
          <section
            v-for="review in reviews"
            :key="review.reviewId"
            class="rounded-[22px] border border-[var(--app-border)] bg-white/80 p-4"
          >
            <div class="flex items-start justify-between gap-3">
              <div class="min-w-0">
                <p class="truncate font-semibold text-slate-950">{{ review.nickname }}</p>
                <p class="mt-1 text-xs text-[var(--app-muted)]">{{ review.createdAt }}</p>
              </div>
              <span class="rounded-full bg-slate-100 px-3 py-1 text-xs font-semibold text-slate-700">
                {{ sentimentText(review.sentimentLabel) }}
              </span>
            </div>
            <p class="mt-4 text-sm leading-7 text-slate-700">{{ review.content }}</p>
            <div
              v-if="review.imageUrls.length > 0"
              class="mt-4 grid grid-cols-3 gap-2"
            >
              <img
                v-for="url in review.imageUrls"
                :key="url"
                :src="url"
                alt="评论图片"
                class="h-24 w-full rounded-2xl border border-[var(--app-border)] object-cover"
              >
            </div>
            <div class="mt-4 flex flex-wrap items-center justify-between gap-3">
              <div class="flex flex-wrap gap-3 text-xs text-[var(--app-muted)]">
                <span v-if="review.score">评分 {{ formatScore(review.score) }}</span>
                <span>{{ review.likeCount }} 赞</span>
              </div>
              <button
                :class="[
                  'rounded-full px-4 py-2 text-xs font-semibold transition disabled:cursor-not-allowed disabled:opacity-50',
                  review.likedByCurrentUser ? 'bg-slate-950 text-white' : 'bg-amber-100 text-amber-900 hover:bg-amber-200',
                ]"
                :disabled="likingReviewId === review.reviewId"
                type="button"
                @click="toggleReviewLike(review)"
              >
                {{ review.likedByCurrentUser ? '取消点赞' : '点赞' }}
              </button>
            </div>
          </section>
        </div>
      </article>
    </section>
  </section>
</template>
