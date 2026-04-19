<script setup lang="ts">
import * as echarts from 'echarts'
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import {
  fetchAnalyticsOverview,
  fetchGenreDistribution,
  fetchMovieRankings,
  fetchReleaseTrends,
  fetchSentimentSummary,
} from '@/api/analytics'
import type { ECharts } from 'echarts'
import type {
  GenreDistributionVO,
  MovieRankingItemVO,
  OverviewMetricsVO,
  SentimentSummaryVO,
  TrendPointVO,
} from '@/types/api'

const rankingTypes = [
  { label: '综合评分', value: 'SCORE' },
  { label: '评分人数', value: 'SCORE_COUNT' },
  { label: '热度', value: 'HEAT' },
  { label: '收藏量', value: 'FAVORITE_COUNT' },
]

const overview = ref<OverviewMetricsVO | null>(null)
const rankings = ref<MovieRankingItemVO[]>([])
const genreDistribution = ref<GenreDistributionVO[]>([])
const releaseTrends = ref<TrendPointVO[]>([])
const genreReleaseTrends = ref<TrendPointVO[]>([])
const sentimentSummary = ref<SentimentSummaryVO | null>(null)
const selectedRankType = ref('SCORE')
const loading = ref(false)
const rankingLoading = ref(false)
const errorMessage = ref('')

const rankingChartRef = ref<HTMLElement | null>(null)
const genreChartRef = ref<HTMLElement | null>(null)
const trendChartRef = ref<HTMLElement | null>(null)
const genreTrendChartRef = ref<HTMLElement | null>(null)
const sentimentChartRef = ref<HTMLElement | null>(null)

let rankingChart: ECharts | null = null
let genreChart: ECharts | null = null
let trendChart: ECharts | null = null
let genreTrendChart: ECharts | null = null
let sentimentChart: ECharts | null = null

const overviewCards = computed(() => [
  { label: '总电影数', value: overview.value?.totalMovies ?? 0, hint: 'ONLINE 状态电影' },
  { label: '总用户数', value: overview.value?.totalUsers ?? 0, hint: '非删除用户账户' },
  { label: '总评分数', value: overview.value?.totalRatings ?? 0, hint: '有效评分记录' },
  { label: '总评论数', value: overview.value?.totalReviews ?? 0, hint: '审核通过评论' },
  { label: '日活跃用户', value: overview.value?.activeUsers ?? 0, hint: '今日行为日志去重' },
])

const topGenre = computed(() => genreDistribution.value[0])

const sentimentItems = computed(() => [
  { label: '正向', value: sentimentSummary.value?.positiveRatio ?? 0, tone: 'text-emerald-700 bg-emerald-50' },
  { label: '中性', value: sentimentSummary.value?.neutralRatio ?? 0, tone: 'text-sky-700 bg-sky-50' },
  { label: '负向', value: sentimentSummary.value?.negativeRatio ?? 0, tone: 'text-rose-700 bg-rose-50' },
])

function toNumber(value: string | number | null | undefined) {
  const parsed = Number(value)
  return Number.isFinite(parsed) ? parsed : 0
}

function formatNumber(value: number) {
  return new Intl.NumberFormat('zh-CN').format(value)
}

function formatMetric(value: string | number) {
  const numeric = toNumber(value)
  return numeric >= 100 ? numeric.toFixed(0) : numeric.toFixed(2)
}

function formatRatio(value: string | number) {
  return `${(toNumber(value) * 100).toFixed(1)}%`
}

async function loadAnalytics() {
  loading.value = true
  errorMessage.value = ''
  try {
    const [overviewData, rankingData, genreData, trendData, genreTrendData, sentimentData] = await Promise.all([
      fetchAnalyticsOverview(),
      fetchMovieRankings({ rankType: selectedRankType.value, timeRange: 'ALL', limit: 10 }),
      fetchGenreDistribution(),
      fetchReleaseTrends({ granularity: 'YEAR', groupByGenre: false }),
      fetchReleaseTrends({ granularity: 'YEAR', groupByGenre: true }),
      fetchSentimentSummary(),
    ])
    overview.value = overviewData
    rankings.value = rankingData
    genreDistribution.value = genreData
    releaseTrends.value = trendData
    genreReleaseTrends.value = genreTrendData
    sentimentSummary.value = sentimentData
    await renderCharts()
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '统计数据加载失败'
  } finally {
    loading.value = false
  }
}

async function loadRanking() {
  rankingLoading.value = true
  errorMessage.value = ''
  try {
    rankings.value = await fetchMovieRankings({
      rankType: selectedRankType.value,
      timeRange: 'ALL',
      limit: 10,
    })
    await renderRankingChart()
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '电影排行榜加载失败'
  } finally {
    rankingLoading.value = false
  }
}

function ensureChart(element: HTMLElement | null, chart: ECharts | null) {
  if (!element) {
    return null
  }
  return chart ?? echarts.init(element)
}

async function renderCharts() {
  await nextTick()
  await Promise.all([
    renderRankingChart(),
    renderGenreChart(),
    renderTrendChart(),
    renderGenreTrendChart(),
    renderSentimentChart(),
  ])
}

async function renderRankingChart() {
  await nextTick()
  rankingChart = ensureChart(rankingChartRef.value, rankingChart)
  if (!rankingChart) {
    return
  }

  const data = [...rankings.value].reverse()
  rankingChart.setOption({
    grid: { left: 84, right: 24, top: 18, bottom: 24 },
    xAxis: { type: 'value', splitLine: { lineStyle: { color: '#f1e7d8' } } },
    yAxis: {
      type: 'category',
      data: data.map((item) => item.title),
      axisLabel: { width: 74, overflow: 'truncate' },
    },
    tooltip: { trigger: 'axis' },
    series: [
      {
        type: 'bar',
        data: data.map((item) => toNumber(item.metricValue)),
        itemStyle: { color: '#b45309', borderRadius: [0, 8, 8, 0] },
      },
    ],
  })
}

async function renderGenreChart() {
  await nextTick()
  genreChart = ensureChart(genreChartRef.value, genreChart)
  if (!genreChart) {
    return
  }

  genreChart.setOption({
    tooltip: { trigger: 'item' },
    legend: { bottom: 0, type: 'scroll' },
    series: [
      {
        name: '类型占比',
        type: 'pie',
        radius: ['42%', '70%'],
        center: ['50%', '45%'],
        data: genreDistribution.value.map((genre) => ({
          name: genre.genreName,
          value: genre.movieCount,
        })),
        itemStyle: { borderColor: '#fff7ed', borderWidth: 2 },
      },
    ],
  })
}

async function renderTrendChart() {
  await nextTick()
  trendChart = ensureChart(trendChartRef.value, trendChart)
  if (!trendChart) {
    return
  }

  trendChart.setOption({
    grid: { left: 44, right: 18, top: 28, bottom: 34 },
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: releaseTrends.value.map((point) => point.axisLabel) },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f1e7d8' } } },
    series: [
      {
        name: '电影产量',
        type: 'line',
        smooth: true,
        areaStyle: { color: 'rgba(180, 83, 9, 0.14)' },
        lineStyle: { color: '#b45309', width: 3 },
        itemStyle: { color: '#b45309' },
        data: releaseTrends.value.map((point) => toNumber(point.metricValue)),
      },
    ],
  })
}

async function renderGenreTrendChart() {
  await nextTick()
  genreTrendChart = ensureChart(genreTrendChartRef.value, genreTrendChart)
  if (!genreTrendChart) {
    return
  }

  const years = [...new Set(genreReleaseTrends.value.map((point) => point.axisLabel))].sort()
  const genreNames = [...new Set(genreReleaseTrends.value.map((point) => point.genreName).filter(Boolean))]
  const series = genreNames.map((genreName) => ({
    name: genreName,
    type: 'line',
    stack: 'total',
    areaStyle: {},
    emphasis: { focus: 'series' },
    data: years.map((year) => {
      const point = genreReleaseTrends.value.find((item) => item.axisLabel === year && item.genreName === genreName)
      return point ? toNumber(point.metricValue) : 0
    }),
  }))

  genreTrendChart.setOption({
    grid: { left: 44, right: 18, top: 32, bottom: 34 },
    tooltip: { trigger: 'axis' },
    legend: { top: 0, type: 'scroll' },
    xAxis: { type: 'category', data: years },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f1e7d8' } } },
    series,
  })
}

async function renderSentimentChart() {
  await nextTick()
  sentimentChart = ensureChart(sentimentChartRef.value, sentimentChart)
  if (!sentimentChart) {
    return
  }

  sentimentChart.setOption({
    tooltip: {
      trigger: 'item',
      formatter: (params: { name: string; value: number }) => `${params.name}: ${(params.value * 100).toFixed(1)}%`,
    },
    series: [
      {
        name: '情感倾向',
        type: 'pie',
        radius: ['52%', '78%'],
        center: ['50%', '50%'],
        data: [
          { name: '正向', value: toNumber(sentimentSummary.value?.positiveRatio), itemStyle: { color: '#059669' } },
          { name: '中性', value: toNumber(sentimentSummary.value?.neutralRatio), itemStyle: { color: '#0284c7' } },
          { name: '负向', value: toNumber(sentimentSummary.value?.negativeRatio), itemStyle: { color: '#e11d48' } },
        ],
        label: { formatter: '{b}' },
      },
    ],
  })
}

function resizeCharts() {
  rankingChart?.resize()
  genreChart?.resize()
  trendChart?.resize()
  genreTrendChart?.resize()
  sentimentChart?.resize()
}

function disposeCharts() {
  rankingChart?.dispose()
  genreChart?.dispose()
  trendChart?.dispose()
  genreTrendChart?.dispose()
  sentimentChart?.dispose()
}

watch(selectedRankType, () => {
  void loadRanking()
})

onMounted(() => {
  void loadAnalytics()
  window.addEventListener('resize', resizeCharts)
})

onUnmounted(() => {
  window.removeEventListener('resize', resizeCharts)
  disposeCharts()
})
</script>

<template>
  <section class="space-y-5">
    <div class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface-strong)] p-6 shadow-[0_18px_60px_rgba(120,53,15,0.08)]">
      <div class="flex flex-col gap-5 lg:flex-row lg:items-end lg:justify-between">
        <div>
          <p class="text-sm font-medium uppercase tracking-[0.28em] text-[var(--app-muted)]">Analytics</p>
          <h2 class="mt-3 text-3xl font-semibold text-slate-900">数据统计分析</h2>
          <p class="mt-4 max-w-3xl text-sm leading-7 text-[var(--app-muted)]">
            当前页面接入后端实时聚合接口，覆盖核心概览、影片排行榜、类型分布、上映趋势和基于评论情感字段的整体倾向。
          </p>
        </div>
        <button
          class="w-fit rounded-2xl bg-[var(--app-accent-strong)] px-5 py-3 text-sm font-semibold text-white transition hover:bg-[var(--app-accent)] disabled:cursor-not-allowed disabled:opacity-60"
          :disabled="loading"
          type="button"
          @click="loadAnalytics"
        >
          {{ loading ? '刷新中...' : '刷新统计' }}
        </button>
      </div>
    </div>

    <p
      v-if="errorMessage"
      class="rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
    >
      {{ errorMessage }}
    </p>

    <div class="grid gap-4 md:grid-cols-2 xl:grid-cols-5">
      <article
        v-for="card in overviewCards"
        :key="card.label"
        class="rounded-[24px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5"
      >
        <p class="text-xs uppercase tracking-[0.22em] text-[var(--app-muted)]">{{ card.label }}</p>
        <p class="mt-3 text-3xl font-semibold text-slate-950">{{ formatNumber(card.value) }}</p>
        <p class="mt-2 text-xs text-[var(--app-muted)]">{{ card.hint }}</p>
      </article>
    </div>

    <section class="grid gap-5 xl:grid-cols-[0.85fr_1.15fr]">
      <div class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
        <div class="flex flex-wrap items-start justify-between gap-3">
          <div>
            <p class="text-xs uppercase tracking-[0.24em] text-[var(--app-muted)]">Sentiment</p>
            <h3 class="mt-1 text-xl font-semibold text-slate-900">整体情感倾向</h3>
            <p class="mt-2 text-sm text-[var(--app-muted)]">
              样本量 {{ formatNumber(sentimentSummary?.totalSampleCount ?? 0) }} 条，来源为审核通过且已完成情感分类的评论。
            </p>
          </div>
          <span class="rounded-full bg-emerald-100 px-3 py-1 text-xs font-semibold text-emerald-900">
            SnowNLP 字段
          </span>
        </div>
        <div
          ref="sentimentChartRef"
          class="mt-5 h-[300px] rounded-2xl bg-white/70"
        ></div>
      </div>

      <div class="grid gap-3 sm:grid-cols-3">
        <article
          v-for="item in sentimentItems"
          :key="item.label"
          class="rounded-[24px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5"
        >
          <span :class="['rounded-full px-3 py-1 text-xs font-semibold', item.tone]">{{ item.label }}</span>
          <p class="mt-5 text-4xl font-semibold text-slate-950">{{ formatRatio(item.value) }}</p>
          <p class="mt-2 text-sm text-[var(--app-muted)]">评论情感占比</p>
        </article>
      </div>
    </section>

    <div class="grid gap-5 xl:grid-cols-[1.1fr_0.9fr]">
      <section class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
        <div class="flex flex-wrap items-start justify-between gap-3">
          <div>
            <p class="text-xs uppercase tracking-[0.24em] text-[var(--app-muted)]">Movie Ranking</p>
            <h3 class="mt-1 text-xl font-semibold text-slate-900">电影排行榜</h3>
          </div>
          <div class="flex flex-wrap gap-2">
            <button
              v-for="type in rankingTypes"
              :key="type.value"
              :class="[
                'rounded-full px-3 py-2 text-xs font-semibold transition',
                selectedRankType === type.value
                  ? 'bg-[var(--app-accent-strong)] text-white'
                  : 'border border-[var(--app-border)] bg-white/80 text-slate-700 hover:bg-white',
              ]"
              type="button"
              @click="selectedRankType = type.value"
            >
              {{ type.label }}
            </button>
          </div>
        </div>

        <div
          ref="rankingChartRef"
          class="mt-5 h-[360px] rounded-2xl bg-white/70"
        ></div>

        <div
          v-if="rankings.length === 0 && !rankingLoading"
          class="mt-4 rounded-2xl border border-dashed border-amber-300 bg-amber-50/70 p-4 text-sm text-amber-900"
        >
          暂无排行榜数据。请先执行 TMDb 同步并确保电影为 ONLINE 状态。
        </div>
      </section>

      <section class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
        <div class="flex items-start justify-between gap-3">
          <div>
            <p class="text-xs uppercase tracking-[0.24em] text-[var(--app-muted)]">Genre Share</p>
            <h3 class="mt-1 text-xl font-semibold text-slate-900">类型分布</h3>
          </div>
          <div
            v-if="topGenre"
            class="rounded-2xl bg-amber-100 px-4 py-3 text-right text-amber-950"
          >
            <p class="text-xs font-semibold">占比最高</p>
            <p class="mt-1 text-sm font-semibold">{{ topGenre.genreName }} · {{ formatRatio(topGenre.ratio) }}</p>
          </div>
        </div>

        <div
          ref="genreChartRef"
          class="mt-5 h-[360px] rounded-2xl bg-white/70"
        ></div>
      </section>
    </div>

    <div class="grid gap-5 xl:grid-cols-[0.85fr_1.15fr]">
      <section class="rounded-[28px] border border-[var(--app-border)] bg-slate-950 p-5 text-white">
        <p class="text-xs uppercase tracking-[0.24em] text-amber-200/80">Ranking Table</p>
        <h3 class="mt-1 text-xl font-semibold">榜单明细</h3>
        <div class="mt-5 space-y-3">
          <article
            v-for="item in rankings"
            :key="item.movieId"
            class="flex items-center gap-3 rounded-2xl bg-white/8 p-3"
          >
            <span class="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-amber-200 text-sm font-semibold text-slate-950">
              {{ item.rank }}
            </span>
            <div class="min-w-0 flex-1">
              <p class="truncate text-sm font-semibold">{{ item.title }}</p>
              <p class="mt-1 text-xs text-slate-300">指标值 {{ formatMetric(item.metricValue) }}</p>
            </div>
          </article>
        </div>
      </section>

      <section class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
        <div>
          <p class="text-xs uppercase tracking-[0.24em] text-[var(--app-muted)]">Release Trend</p>
          <h3 class="mt-1 text-xl font-semibold text-slate-900">年度电影产量趋势</h3>
        </div>
        <div
          ref="trendChartRef"
          class="mt-5 h-[320px] rounded-2xl bg-white/70"
        ></div>
      </section>
    </div>

    <section class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
      <div class="flex flex-wrap items-center justify-between gap-3">
        <div>
          <p class="text-xs uppercase tracking-[0.24em] text-[var(--app-muted)]">Genre Trend</p>
          <h3 class="mt-1 text-xl font-semibold text-slate-900">年度各类型电影产量分布</h3>
        </div>
        <span class="rounded-full bg-amber-100 px-3 py-1 text-xs font-semibold text-amber-900">
          groupByGenre=true
        </span>
      </div>
      <div
        ref="genreTrendChartRef"
        class="mt-5 h-[360px] rounded-2xl bg-white/70"
      ></div>
    </section>
  </section>
</template>
