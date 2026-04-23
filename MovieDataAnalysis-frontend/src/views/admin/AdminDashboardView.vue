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
  <section class="space-y-5">
    <div class="grid gap-5 lg:grid-cols-[1.15fr_0.85fr]">
      <div class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface-strong)] p-6 shadow-[0_18px_60px_rgba(120,53,15,0.08)]">
        <p class="text-sm font-medium uppercase tracking-[0.28em] text-[var(--app-muted)]">Admin Control</p>
        <h2 class="mt-3 text-3xl font-semibold text-slate-900">数据源同步已经接入后端任务接口。</h2>
        <p class="mt-4 max-w-2xl text-sm leading-7 text-[var(--app-muted)]">
          当前页面读取 `/admin/data-sources` 与 `/admin/source-sync-jobs`，并可手动提交 TMDb 同步任务。
        </p>
        <RouterLink
          class="mt-5 inline-flex rounded-2xl bg-slate-950 px-4 py-3 text-sm font-semibold text-white transition hover:bg-slate-800"
          data-e2e="review-audit-entry"
          to="/admin/reviews"
        >
          进入评论审核
        </RouterLink>
        <RouterLink
          class="ml-3 mt-5 inline-flex rounded-2xl border border-slate-200 bg-white/80 px-4 py-3 text-sm font-semibold text-slate-800 transition hover:bg-white"
          data-e2e="topic-audit-entry"
          to="/admin/topics"
        >
          进入话题审核
        </RouterLink>
        <RouterLink
          class="ml-3 mt-5 inline-flex rounded-2xl border border-slate-200 bg-white/80 px-4 py-3 text-sm font-semibold text-slate-800 transition hover:bg-white"
          data-e2e="user-admin-entry"
          to="/admin/users"
        >
          进入用户管理
        </RouterLink>
      </div>

      <div class="rounded-[28px] border border-[var(--app-border)] bg-slate-900 p-6 text-white shadow-[0_20px_80px_rgba(15,23,42,0.28)]">
        <p class="text-sm uppercase tracking-[0.28em] text-amber-200/80">Sprint Focus</p>
        <div class="mt-4 grid gap-3 text-sm">
          <div class="rounded-2xl bg-white/8 p-4">
            <p class="text-slate-300">数据源</p>
            <p class="mt-1 text-2xl font-semibold">{{ dataSources.length }}</p>
          </div>
          <div class="rounded-2xl bg-white/8 p-4">
            <p class="text-slate-300">最近任务</p>
            <p class="mt-1 text-2xl font-semibold">{{ jobs.length }}</p>
          </div>
          <div class="rounded-2xl bg-white/8 p-4">
            <p class="text-slate-300">ETL 任务</p>
            <p class="mt-1 text-2xl font-semibold">{{ etlJobs.length }}</p>
          </div>
        </div>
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

    <div class="grid gap-5 xl:grid-cols-[0.95fr_1.05fr]">
      <section class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
        <div class="flex items-center justify-between gap-3">
          <div>
            <p class="text-xs uppercase tracking-[0.24em] text-[var(--app-muted)]">Data Sources</p>
            <h3 class="mt-1 text-xl font-semibold text-slate-900">TMDb 数据源</h3>
          </div>
          <button
            class="rounded-2xl border border-[var(--app-border)] bg-white/80 px-4 py-2 text-sm font-semibold text-slate-700 transition hover:bg-white"
            type="button"
            @click="loadAdminData"
          >
            刷新
          </button>
        </div>

        <div
          v-if="loading"
          class="mt-5 rounded-2xl bg-white/70 p-5 text-sm text-[var(--app-muted)]"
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
            class="rounded-[22px] border border-[var(--app-border)] bg-white/80 p-4"
          >
            <div class="flex items-start justify-between gap-3">
              <div class="min-w-0">
                <h4 class="font-semibold text-slate-900">{{ source.sourceName }}</h4>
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
              class="mt-4 w-full rounded-2xl bg-[var(--app-accent-strong)] px-4 py-3 text-sm font-semibold text-white transition hover:bg-[var(--app-accent)] disabled:cursor-not-allowed disabled:opacity-50"
              :disabled="source.status !== 'ENABLED' || submitting"
              type="button"
              @click="submitSyncJob(source)"
            >
              触发 TMDb 同步
            </button>
          </article>
        </div>
      </section>

      <section class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
        <div class="flex items-center justify-between gap-3">
          <div>
            <p class="text-xs uppercase tracking-[0.24em] text-[var(--app-muted)]">Source Sync Jobs</p>
            <h3 class="mt-1 text-xl font-semibold text-slate-900">最近同步任务</h3>
          </div>
          <span class="rounded-full bg-amber-100 px-3 py-1 text-xs font-semibold text-amber-900">
            轮询查看
          </span>
        </div>

        <div
          v-if="jobs.length === 0"
          class="mt-5 rounded-2xl border border-dashed border-amber-300 bg-amber-50/70 p-5 text-sm text-amber-900"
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
            class="block rounded-[22px] border border-[var(--app-border)] bg-white/80 p-4 transition hover:-translate-y-0.5 hover:border-amber-300 hover:bg-white hover:shadow-[0_16px_45px_rgba(120,53,15,0.12)]"
          >
            <div class="flex items-start justify-between gap-3">
              <div class="min-w-0">
                <h4 class="font-semibold text-slate-900">{{ job.jobName }}</h4>
                <p class="mt-1 truncate text-xs text-[var(--app-muted)]">{{ job.runId }}</p>
                <p class="mt-2 text-sm text-[var(--app-muted)]">{{ job.sourceName || '未知数据源' }}</p>
              </div>
              <span :class="['rounded-full px-3 py-1 text-xs font-semibold', statusClass(job.status)]">
                {{ job.status }}
              </span>
            </div>
            <div class="mt-4 h-2 overflow-hidden rounded-full bg-slate-200">
              <div
                class="h-full rounded-full bg-[var(--app-accent-strong)] transition-all"
                :style="{ width: `${job.progress ?? 0}%` }"
              ></div>
            </div>
            <p class="mt-2 text-xs text-[var(--app-muted)]">
              进度 {{ job.progress ?? 0 }}% · {{ job.finishedAt || job.startedAt || '等待执行' }}
            </p>
            <p class="mt-3 text-xs font-semibold text-[var(--app-accent-strong)]">查看任务详情与日志 →</p>
          </RouterLink>
        </div>
      </section>
    </div>

    <div class="grid gap-5 xl:grid-cols-[0.95fr_1.05fr]">
      <section class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
        <div>
          <p class="text-xs uppercase tracking-[0.24em] text-[var(--app-muted)]">Sentiment ETL</p>
          <h3 class="mt-1 text-xl font-semibold text-slate-900">SnowNLP 情感分析</h3>
          <p class="mt-3 text-sm leading-7 text-[var(--app-muted)]">
            扫描审核通过且尚未分析的评论，使用 Python ETL + SnowNLP 写回情感标签、分值和模型版本。
          </p>
        </div>
        <button
          class="mt-5 w-full rounded-2xl bg-slate-950 px-4 py-3 text-sm font-semibold text-white transition hover:bg-slate-800 disabled:cursor-not-allowed disabled:opacity-50"
          :disabled="etlSubmitting"
          type="button"
          @click="submitSentimentJob"
        >
          {{ etlSubmitting ? '提交中...' : '触发情感分析任务' }}
        </button>
      </section>

      <section class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
        <div class="flex items-center justify-between gap-3">
          <div>
            <p class="text-xs uppercase tracking-[0.24em] text-[var(--app-muted)]">ETL Jobs</p>
            <h3 class="mt-1 text-xl font-semibold text-slate-900">最近 ETL 任务</h3>
          </div>
          <span class="rounded-full bg-sky-100 px-3 py-1 text-xs font-semibold text-sky-900">
            手动触发
          </span>
        </div>

        <div
          v-if="etlJobs.length === 0"
          class="mt-5 rounded-2xl border border-dashed border-sky-300 bg-sky-50/70 p-5 text-sm text-sky-900"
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
            class="rounded-[22px] border border-[var(--app-border)] bg-white/80 p-4"
          >
            <div class="flex items-start justify-between gap-3">
              <div class="min-w-0">
                <h4 class="font-semibold text-slate-900">{{ job.jobName }}</h4>
                <p class="mt-1 truncate text-xs text-[var(--app-muted)]">{{ job.runId }}</p>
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
