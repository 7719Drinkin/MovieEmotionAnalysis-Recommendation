<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { createEtlJob, createSourceSyncJob, fetchDataSources, fetchEtlJobs, fetchSourceSyncJobs } from '@/api/admin'
import type { DataSourceVO, EtlJobVO, SourceSyncJobVO } from '@/types/api'

const dataSources = ref<DataSourceVO[]>([])
const jobs = ref<SourceSyncJobVO[]>([])
const etlJobs = ref<EtlJobVO[]>([])
const loading = ref(false)
const submitting = ref(false)
const etlSubmitting = ref(false)
const errorMessage = ref('')
const actionMessage = ref('')

async function loadAdminData() {
  loading.value = true
  errorMessage.value = ''
  try {
    const [sourcePage, jobPage, etlJobPage] = await Promise.all([fetchDataSources(), fetchSourceSyncJobs(), fetchEtlJobs()])
    dataSources.value = sourcePage.records
    jobs.value = jobPage.records
    etlJobs.value = etlJobPage.records
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '管理端数据加载失败'
  } finally {
    loading.value = false
  }
}

async function submitSentimentJob() {
  etlSubmitting.value = true
  actionMessage.value = ''
  errorMessage.value = ''
  try {
    const result = await createEtlJob({
      jobName: 'SNOWNLP_REVIEW_SENTIMENT',
      jobType: 'SENTIMENT_ANALYSIS',
      sourcePath: 'movie_review',
      targetTable: 'movie_review',
      runMode: 'MANUAL',
      batchSize: 200,
      forceReanalyze: false,
    })
    actionMessage.value = `情感分析任务已提交：${result.runId}`
    await loadAdminData()
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '情感分析任务提交失败'
  } finally {
    etlSubmitting.value = false
  }
}

async function submitSyncJob(source: DataSourceVO) {
  submitting.value = true
  actionMessage.value = ''
  errorMessage.value = ''
  try {
    const result = await createSourceSyncJob({
      sourceId: source.sourceId,
      jobName: 'TMDB_MOVIE_CATALOG_INCREMENTAL',
      syncMode: 'INCREMENTAL',
      batchSize: 40,
      priority: 5,
      taskRemark: 'frontend manual trigger',
    })
    actionMessage.value = `任务已提交：${result.runId}`
    await loadAdminData()
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '同步任务提交失败'
  } finally {
    submitting.value = false
  }
}

function statusClass(status: string) {
  if (status === 'ENABLED' || status === 'SUCCESS') {
    return 'bg-emerald-100 text-emerald-800'
  }
  if (status === 'RUNNING' || status === 'PENDING') {
    return 'bg-blue-100 text-blue-800'
  }
  if (status === 'FAILED' || status === 'DISABLED') {
    return 'bg-red-100 text-red-800'
  }
  return 'bg-slate-100 text-slate-700'
}

onMounted(() => {
  void loadAdminData()
})
</script>

<template>
  <section class="space-y-4">
    <div class="grid gap-4 xl:grid-cols-[1.2fr_0.8fr]">
      <section class="panel-industrial film-strip rounded-[34px] p-6 sm:p-8">
        <div class="relative z-10">
          <p class="film-label text-[var(--app-muted)]">Admin Control / Operational Deck</p>
          <h2 class="mt-4 max-w-4xl font-[var(--font-display)] text-6xl font-black uppercase leading-none tracking-[-0.05em] text-neutral-950 sm:text-7xl">
            数据源同步已经接入后端任务接口。
          </h2>
          <p class="mt-5 max-w-3xl text-sm leading-7 text-neutral-700">
            当前页面读取 `/admin/data-sources`、`/admin/source-sync-jobs` 与 `/admin/etl-jobs`，用于手动触发 TMDb 同步、SnowNLP 情感分析和后台审核治理。
          </p>
          <div class="mt-6 flex flex-wrap gap-3">
            <RouterLink
              class="rounded-[18px] bg-neutral-950 px-5 py-3 text-sm font-black text-stone-50 shadow-[0_18px_44px_rgba(0,0,0,0.24)] hover:-translate-y-0.5"
              data-e2e="review-audit-entry"
              to="/admin/reviews"
            >
              进入评论审核
            </RouterLink>
            <RouterLink
              class="rounded-[18px] border border-black/10 bg-white/70 px-5 py-3 text-sm font-black text-neutral-900 hover:border-amber-500 hover:bg-amber-100"
              data-e2e="topic-audit-entry"
              to="/admin/topics"
            >
              进入话题审核
            </RouterLink>
            <RouterLink
              class="rounded-[18px] border border-black/10 bg-white/70 px-5 py-3 text-sm font-black text-neutral-900 hover:border-amber-500 hover:bg-amber-100"
              data-e2e="user-admin-entry"
              to="/admin/users"
            >
              进入用户管理
            </RouterLink>
          </div>
        </div>
      </section>

      <aside class="panel-dark rounded-[34px] p-6">
        <p class="film-label text-amber-200/80">Live Counters</p>
        <div class="mt-5 grid gap-3">
          <div class="rounded-[24px] border border-white/10 bg-white/[0.05] p-4">
            <p class="film-label text-[0.62rem] text-stone-400">数据源</p>
            <p class="metric-readout mt-3 text-amber-200">{{ dataSources.length }}</p>
          </div>
          <div class="rounded-[24px] border border-white/10 bg-white/[0.05] p-4">
            <p class="film-label text-[0.62rem] text-stone-400">最近任务</p>
            <p class="metric-readout mt-3 text-stone-50">{{ jobs.length }}</p>
          </div>
          <div class="rounded-[24px] border border-white/10 bg-white/[0.05] p-4">
            <p class="film-label text-[0.62rem] text-stone-400">ETL 任务</p>
            <p class="metric-readout mt-3 text-cyan-200">{{ etlJobs.length }}</p>
          </div>
        </div>
      </aside>
    </div>

    <p
      v-if="errorMessage"
      class="rounded-[20px] border border-red-300 bg-red-50 px-4 py-3 text-sm font-semibold text-red-800"
    >
      {{ errorMessage }}
    </p>
    <p
      v-if="actionMessage"
      class="rounded-[20px] border border-emerald-300 bg-emerald-50 px-4 py-3 text-sm font-semibold text-emerald-800"
    >
      {{ actionMessage }}
    </p>

    <div class="grid gap-4 xl:grid-cols-[0.92fr_1.08fr]">
      <section class="panel-industrial rounded-[30px] p-5">
        <div class="flex items-center justify-between gap-3">
          <div>
            <p class="film-label text-[0.62rem] text-[var(--app-muted)]">Data Sources</p>
            <h3 class="mt-1 text-2xl font-black text-neutral-950">TMDb 数据源</h3>
          </div>
          <button
            class="rounded-[18px] border border-black/10 bg-white/75 px-4 py-2 text-sm font-black text-neutral-800 hover:border-amber-500 hover:bg-white"
            type="button"
            @click="loadAdminData"
          >
            刷新
          </button>
        </div>

        <div
          v-if="loading"
          class="mt-5 rounded-[22px] bg-white/70 p-5 text-sm text-[var(--app-muted)]"
        >
          正在加载数据源...
        </div>

        <div
          v-else
          class="mt-5 space-y-3"
        >
          <article
            v-for="source in dataSources"
            :key="source.sourceId"
            class="rounded-[24px] border border-black/10 bg-white/70 p-4 shadow-[0_10px_24px_rgba(0,0,0,0.05)]"
          >
            <div class="flex items-start justify-between gap-3">
              <div class="min-w-0">
                <h4 class="font-black text-neutral-950">{{ source.sourceName }}</h4>
                <p class="mt-1 truncate text-sm text-[var(--app-muted)]">{{ source.baseUrl }}</p>
                <p class="mt-2 text-xs text-[var(--app-muted)]">
                  {{ source.sourceType }} · {{ source.defaultLanguage }} · {{ source.defaultRegion }}
                </p>
              </div>
              <span :class="['rounded-full px-3 py-1 text-xs font-semibold', statusClass(source.status)]">
                {{ source.status }}
              </span>
            </div>
            <button
              class="mt-4 w-full rounded-[18px] bg-neutral-950 px-4 py-3 text-sm font-black text-stone-50 hover:-translate-y-0.5 hover:bg-neutral-800 disabled:cursor-not-allowed disabled:opacity-50"
              :disabled="source.status !== 'ENABLED' || submitting"
              type="button"
              @click="submitSyncJob(source)"
            >
              触发 TMDb 同步
            </button>
          </article>
        </div>
      </section>

      <section class="panel-dark rounded-[30px] p-5">
        <div class="flex items-center justify-between gap-3">
          <div>
            <p class="film-label text-[0.62rem] text-stone-400">Source Sync Jobs</p>
            <h3 class="mt-1 text-2xl font-black text-stone-50">最近同步任务</h3>
          </div>
          <span class="rounded-full bg-amber-300 px-3 py-1 text-xs font-black text-neutral-950">
            轮询查看
          </span>
        </div>

        <div
          v-if="jobs.length === 0"
          class="mt-5 rounded-[22px] border border-dashed border-amber-300/40 bg-amber-300/10 p-5 text-sm text-amber-100"
        >
          暂无同步任务。先点击左侧数据源的同步按钮。
        </div>

        <div
          v-else
          class="mt-5 space-y-3"
        >
          <RouterLink
            v-for="job in jobs"
            :key="job.jobId"
            :to="{ name: 'admin-source-sync-job-detail', params: { jobId: job.jobId } }"
            class="block rounded-[24px] border border-white/10 bg-white/[0.05] p-4 hover:-translate-y-0.5 hover:border-amber-300/50 hover:bg-white/[0.08]"
          >
            <div class="flex items-start justify-between gap-3">
              <div class="min-w-0">
                <h4 class="font-black text-stone-50">{{ job.jobName }}</h4>
                <p class="mt-1 truncate font-[var(--font-mono)] text-xs text-stone-400">{{ job.runId }}</p>
                <p class="mt-2 text-sm text-stone-300">{{ job.sourceName || '未知数据源' }}</p>
              </div>
              <span :class="['rounded-full px-3 py-1 text-xs font-semibold', statusClass(job.status)]">
                {{ job.status }}
              </span>
            </div>
            <div class="mt-4 h-2 overflow-hidden rounded-full bg-white/10">
              <div
                class="h-full rounded-full bg-amber-300 transition-all"
                :style="{ width: `${job.progress ?? 0}%` }"
              ></div>
            </div>
            <p class="mt-2 text-xs text-stone-400">
              进度 {{ job.progress ?? 0 }}% · {{ job.finishedAt || job.startedAt || '等待执行' }}
            </p>
            <p class="mt-3 text-xs font-black text-amber-200">查看任务详情与日志 →</p>
          </RouterLink>
        </div>
      </section>
    </div>

    <div class="grid gap-4 xl:grid-cols-[0.92fr_1.08fr]">
      <section class="panel-industrial rounded-[30px] p-5">
        <div>
          <p class="film-label text-[0.62rem] text-[var(--app-muted)]">Sentiment ETL</p>
          <h3 class="mt-1 text-2xl font-black text-neutral-950">SnowNLP 情感分析</h3>
          <p class="mt-3 text-sm leading-7 text-[var(--app-muted)]">
            扫描审核通过且尚未分析的评论，使用 Python ETL + SnowNLP 写回情感标签、分值和模型版本。
          </p>
        </div>
        <button
          class="mt-5 w-full rounded-[18px] bg-neutral-950 px-4 py-3 text-sm font-black text-stone-50 hover:-translate-y-0.5 hover:bg-neutral-800 disabled:cursor-not-allowed disabled:opacity-50"
          :disabled="etlSubmitting"
          type="button"
          @click="submitSentimentJob"
        >
          {{ etlSubmitting ? '提交中...' : '触发情感分析任务' }}
        </button>
      </section>

      <section class="panel-industrial rounded-[30px] p-5">
        <div class="flex items-center justify-between gap-3">
          <div>
            <p class="film-label text-[0.62rem] text-[var(--app-muted)]">ETL Jobs</p>
            <h3 class="mt-1 text-2xl font-black text-neutral-950">最近 ETL 任务</h3>
          </div>
          <span class="rounded-full bg-cyan-100 px-3 py-1 text-xs font-black text-cyan-950">
            手动触发
          </span>
        </div>

        <div
          v-if="etlJobs.length === 0"
          class="mt-5 rounded-[22px] border border-dashed border-cyan-300 bg-cyan-50/70 p-5 text-sm text-cyan-900"
        >
          暂无 ETL 任务。可先触发一次 SnowNLP 情感分析。
        </div>

        <div
          v-else
          class="mt-5 space-y-3"
        >
          <article
            v-for="job in etlJobs"
            :key="job.jobId"
            class="rounded-[24px] border border-black/10 bg-white/70 p-4"
          >
            <div class="flex items-start justify-between gap-3">
              <div class="min-w-0">
                <h4 class="font-black text-neutral-950">{{ job.jobName }}</h4>
                <p class="mt-1 truncate font-[var(--font-mono)] text-xs text-[var(--app-muted)]">{{ job.runId }}</p>
                <p class="mt-2 text-sm text-[var(--app-muted)]">{{ job.jobType }}</p>
              </div>
              <span :class="['rounded-full px-3 py-1 text-xs font-semibold', statusClass(job.status)]">
                {{ job.status }}
              </span>
            </div>
            <p class="mt-3 text-xs text-[var(--app-muted)]">
              {{ job.finishedAt || job.startedAt || '等待执行' }}
            </p>
          </article>
        </div>
      </section>
    </div>
  </section>
</template>
