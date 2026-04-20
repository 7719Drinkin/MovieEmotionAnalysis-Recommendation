<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { fetchSentimentSummary } from '@/api/analytics'
import { fetchHotReviews } from '@/api/community'
import type { ReviewVO, SentimentSummaryVO } from '@/types/api'

const hotReviews = ref<ReviewVO[]>([])
const sentimentSummary = ref<SentimentSummaryVO | null>(null)
const loading = ref(false)
const errorMessage = ref('')

const sentimentCards = computed(() => [
  { label: '正向评论', value: sentimentSummary.value?.positiveRatio ?? 0, tone: 'bg-emerald-50 text-emerald-700' },
  { label: '中性评论', value: sentimentSummary.value?.neutralRatio ?? 0, tone: 'bg-sky-50 text-sky-700' },
  { label: '负向评论', value: sentimentSummary.value?.negativeRatio ?? 0, tone: 'bg-rose-50 text-rose-700' },
])

function toNumber(value: string | number | null | undefined) {
  const parsed = Number(value)
  return Number.isFinite(parsed) ? parsed : 0
}

function formatRatio(value: string | number) {
  return `${(toNumber(value) * 100).toFixed(1)}%`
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
  return '未分析'
}

async function loadCommunity() {
  loading.value = true
  errorMessage.value = ''
  try {
    const [reviews, sentiment] = await Promise.all([
      fetchHotReviews({ limit: 8 }),
      fetchSentimentSummary(),
    ])
    hotReviews.value = reviews
    sentimentSummary.value = sentiment
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '互动数据加载失败'
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void loadCommunity()
})
</script>

<template>
  <section class="space-y-5">
    <div class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface-strong)] p-6">
      <div class="flex flex-col gap-5 lg:flex-row lg:items-end lg:justify-between">
        <div>
          <p class="text-sm font-medium uppercase tracking-[0.28em] text-[var(--app-muted)]">Community</p>
          <h2 class="mt-3 text-3xl font-semibold text-slate-900">评分评论与情感分析入口</h2>
          <p class="mt-4 max-w-3xl text-sm leading-7 text-[var(--app-muted)]">
            当前页面已接入热门评论与整体情感倾向。评论发布与点赞可在电影详情页完成，审核模块后续接入管理后台。
          </p>
        </div>
        <button
          class="w-fit rounded-2xl bg-[var(--app-accent-strong)] px-5 py-3 text-sm font-semibold text-white transition hover:bg-[var(--app-accent)] disabled:cursor-not-allowed disabled:opacity-60"
          :disabled="loading"
          type="button"
          @click="loadCommunity"
        >
          {{ loading ? '刷新中...' : '刷新互动数据' }}
        </button>
      </div>
    </div>

    <p
      v-if="errorMessage"
      class="rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
    >
      {{ errorMessage }}
    </p>

    <div class="grid gap-4 md:grid-cols-3">
      <article
        v-for="item in sentimentCards"
        :key="item.label"
        class="rounded-[24px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5"
      >
        <span :class="['rounded-full px-3 py-1 text-xs font-semibold', item.tone]">{{ item.label }}</span>
        <p class="mt-5 text-4xl font-semibold text-slate-950">{{ formatRatio(item.value) }}</p>
        <p class="mt-2 text-sm text-[var(--app-muted)]">
          样本量 {{ sentimentSummary?.totalSampleCount ?? 0 }} 条
        </p>
      </article>
    </div>

    <section class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
      <div class="flex flex-wrap items-center justify-between gap-3">
        <div>
          <p class="text-xs uppercase tracking-[0.24em] text-[var(--app-muted)]">Hot Reviews</p>
          <h3 class="mt-1 text-xl font-semibold text-slate-900">热门评论榜</h3>
        </div>
        <span class="rounded-full bg-amber-100 px-3 py-1 text-xs font-semibold text-amber-900">
          审核通过评论
        </span>
      </div>

      <div
        v-if="hotReviews.length === 0"
        class="mt-5 rounded-2xl border border-dashed border-amber-300 bg-amber-50/70 p-5 text-sm text-amber-900"
      >
        暂无热门评论数据。完成用户评论写入与情感分析任务后，此处将按点赞量展示全站热门评论。
      </div>

      <div
        v-else
        class="mt-5 grid gap-4 lg:grid-cols-2"
      >
        <article
          v-for="review in hotReviews"
          :key="review.reviewId"
          class="rounded-[22px] border border-[var(--app-border)] bg-white/80 p-5"
        >
          <div class="flex items-start justify-between gap-3">
            <div class="min-w-0">
              <p class="truncate text-sm font-semibold text-slate-950">{{ review.nickname }}</p>
              <p class="mt-1 truncate text-xs text-[var(--app-muted)]">{{ review.movieTitle ?? `电影 #${review.movieId}` }}</p>
            </div>
            <span class="rounded-full bg-slate-100 px-3 py-1 text-xs font-semibold text-slate-700">
              {{ sentimentText(review.sentimentLabel) }}
            </span>
          </div>
          <p class="mt-4 line-clamp-3 text-sm leading-7 text-slate-700">{{ review.content }}</p>
          <div class="mt-4 flex flex-wrap items-center gap-3 text-xs text-[var(--app-muted)]">
            <span>{{ review.likeCount }} 赞</span>
            <span v-if="review.score">评分 {{ review.score }}</span>
            <span>{{ review.createdAt }}</span>
          </div>
        </article>
      </div>
    </section>
  </section>
</template>
