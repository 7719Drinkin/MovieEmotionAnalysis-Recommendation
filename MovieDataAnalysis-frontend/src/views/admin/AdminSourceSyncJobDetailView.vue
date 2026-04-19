<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  fetchSourceSyncJobDetail,
  fetchSourceSyncJobLogs,
  retrySourceSyncJob,
  stopSourceSyncJob,
} from '@/api/admin'
import type { JobLogVO, PageResponse, SourceSyncJobDetailVO } from '@/types/api'

const route = useRoute()
const router = useRouter()

const job = ref<SourceSyncJobDetailVO | null>(null)
const logsPage = ref<PageResponse<JobLogVO> | null>(null)
const pageNo = ref(1)
const loading = ref(false)
const actionLoading = ref(false)
const errorMessage = ref('')
const actionMessage = ref('')
const autoRefresh = ref(true)

let refreshTimer: number | undefined

const currentJobId = computed(() => {
  const rawJobId = route.params.jobId
  return Number(Array.isArray(rawJobId) ? rawJobId[0] : rawJobId)
})

const canStop = computed(() => {
  return job.value ? ['PENDING', 'RUNNING'].includes(job.value.status) : false
})

const canRetry = computed(() => {
  return job.value ? !['PENDING', 'RUNNING'].includes(job.value.status) : false
})

function statusClass(status: string) {
  if (status === 'SUCCESS') {
    return 'bg-emerald-100 text-emerald-800'
  }
  if (status === 'RUNNING' || status === 'PENDING') {
    return 'bg-blue-100 text-blue-800'
  }
  if (status === 'FAILED') {
    return 'bg-red-100 text-red-800'
  }
  if (status === 'STOPPED') {
    return 'bg-amber-100 text-amber-900'
  }
  return 'bg-slate-100 text-slate-700'
}

function logLevelClass(level: string) {
  if (level === 'ERROR') {
    return 'bg-red-100 text-red-800'
  }
  if (level === 'WARN') {
    return 'bg-amber-100 text-amber-900'
  }
  return 'bg-slate-100 text-slate-700'
}

function formatTime(value?: string | null) {
  return value ? value.replace('T', ' ') : '-'
}

async function loadJob(options: { silent?: boolean } = {}) {
  if (!Number.isFinite(currentJobId.value)) {
    errorMessage.value = '同步任务 ID 不合法'
    return
  }

  if (!options.silent) {
    loading.value = true
  }
  errorMessage.value = ''
  try {
    const [detail, logs] = await Promise.all([
      fetchSourceSyncJobDetail(currentJobId.value),
      fetchSourceSyncJobLogs(currentJobId.value, pageNo.value, 30),
    ])
    job.value = detail
    logsPage.value = logs
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '同步任务详情加载失败'
  } finally {
    loading.value = false
  }
}

async function changeLogPage(nextPageNo: number) {
  if (!logsPage.value) {
    return
  }
  const totalPages = Math.max(logsPage.value.totalPages, 1)
  pageNo.value = Math.min(Math.max(nextPageNo, 1), totalPages)
  await loadJob({ silent: true })
}

async function stopCurrentJob() {
  if (!job.value) {
    return
  }

  actionLoading.value = true
  actionMessage.value = ''
  errorMessage.value = ''
  try {
    await stopSourceSyncJob(job.value.jobId)
    actionMessage.value = '任务已请求停止'
    await loadJob({ silent: true })
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '停止任务失败'
  } finally {
    actionLoading.value = false
  }
}

async function retryCurrentJob() {
  if (!job.value) {
    return
  }

  actionLoading.value = true
  actionMessage.value = ''
  errorMessage.value = ''
  try {
    const result = await retrySourceSyncJob(job.value.jobId)
    actionMessage.value = `重试任务已创建：${result.runId}`
    await router.push({ name: 'admin-source-sync-job-detail', params: { jobId: result.jobId } })
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '重试任务创建失败'
  } finally {
    actionLoading.value = false
  }
}

watch(
  () => route.params.jobId,
  () => {
    pageNo.value = 1
    void loadJob()
  },
)

onMounted(() => {
  void loadJob()
  refreshTimer = window.setInterval(() => {
    if (autoRefresh.value && job.value && ['PENDING', 'RUNNING'].includes(job.value.status)) {
      void loadJob({ silent: true })
    }
  }, 5000)
})

onUnmounted(() => {
  if (refreshTimer !== undefined) {
    window.clearInterval(refreshTimer)
  }
})
</script>

<template>
  <section class="space-y-5">
    <div class="flex flex-wrap items-center justify-between gap-3">
      <RouterLink
        class="inline-flex rounded-full border border-[var(--app-border)] bg-white/80 px-4 py-2 text-sm font-semibold text-slate-700 transition hover:bg-white"
        to="/admin"
      >
        返回管理后台
      </RouterLink>

      <label class="inline-flex items-center gap-2 rounded-full bg-white/80 px-4 py-2 text-sm font-semibold text-slate-700">
        <input
          v-model="autoRefresh"
          class="h-4 w-4 accent-[var(--app-accent-strong)]"
          type="checkbox"
        >
        运行中每 5 秒刷新
      </label>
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

    <div
      v-if="loading && !job"
      class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-8 text-center text-sm text-[var(--app-muted)]"
    >
      正在加载同步任务...
    </div>

    <template v-else-if="job">
      <section class="overflow-hidden rounded-[32px] border border-[var(--app-border)] bg-[var(--app-surface-strong)] shadow-[0_24px_80px_rgba(120,53,15,0.12)]">
        <div class="grid gap-0 lg:grid-cols-[1fr_340px]">
          <div class="p-6 lg:p-8">
            <div class="flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
              <div class="min-w-0">
                <p class="text-xs uppercase tracking-[0.28em] text-[var(--app-muted)]">Source Sync Job</p>
                <h2 class="mt-3 break-words text-3xl font-semibold text-slate-950">{{ job.jobName }}</h2>
                <p class="mt-2 break-all text-sm text-[var(--app-muted)]">{{ job.runId }}</p>
              </div>
              <span :class="['w-fit rounded-full px-4 py-2 text-sm font-semibold', statusClass(job.status)]">
                {{ job.status }}
              </span>
            </div>

            <div class="mt-7 h-3 overflow-hidden rounded-full bg-slate-200">
              <div
                class="h-full rounded-full bg-[var(--app-accent-strong)] transition-all"
                :style="{ width: `${job.progress ?? 0}%` }"
              ></div>
            </div>
            <p class="mt-2 text-sm text-[var(--app-muted)]">执行进度 {{ job.progress ?? 0 }}%</p>

            <div class="mt-7 grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
              <div class="rounded-2xl bg-white/80 p-4">
                <p class="text-xs text-[var(--app-muted)]">数据源</p>
                <p class="mt-1 font-semibold text-slate-900">{{ job.sourceName || '未知数据源' }}</p>
              </div>
              <div class="rounded-2xl bg-white/80 p-4">
                <p class="text-xs text-[var(--app-muted)]">同步模式</p>
                <p class="mt-1 font-semibold text-slate-900">{{ job.syncMode }}</p>
              </div>
              <div class="rounded-2xl bg-white/80 p-4">
                <p class="text-xs text-[var(--app-muted)]">成功 / 失败</p>
                <p class="mt-1 font-semibold text-slate-900">{{ job.successCount }} / {{ job.failedCount }}</p>
              </div>
              <div class="rounded-2xl bg-white/80 p-4">
                <p class="text-xs text-[var(--app-muted)]">批大小 / 优先级</p>
                <p class="mt-1 font-semibold text-slate-900">{{ job.batchSize }} / {{ job.priority }}</p>
              </div>
            </div>

            <div
              v-if="job.errorMessage"
              class="mt-5 rounded-2xl border border-red-200 bg-red-50 p-4 text-sm text-red-800"
            >
              <p class="font-semibold">{{ job.errorCode || 'TASK_ERROR' }}</p>
              <p class="mt-1">{{ job.errorMessage }}</p>
            </div>
          </div>

          <aside class="bg-slate-950 p-6 text-white">
            <p class="text-xs uppercase tracking-[0.24em] text-amber-200/80">Control</p>
            <div class="mt-5 space-y-3 text-sm">
              <div class="rounded-2xl bg-white/8 p-4">
                <p class="text-slate-300">开始时间</p>
                <p class="mt-1 font-semibold">{{ formatTime(job.startedAt) }}</p>
              </div>
              <div class="rounded-2xl bg-white/8 p-4">
                <p class="text-slate-300">结束时间</p>
                <p class="mt-1 font-semibold">{{ formatTime(job.finishedAt) }}</p>
              </div>
              <div class="rounded-2xl bg-white/8 p-4">
                <p class="text-slate-300">Trace ID</p>
                <p class="mt-1 break-all font-mono text-xs">{{ job.traceId }}</p>
              </div>
            </div>

            <div class="mt-5 grid gap-3">
              <button
                class="rounded-2xl bg-white px-4 py-3 text-sm font-semibold text-slate-950 transition hover:bg-amber-100 disabled:cursor-not-allowed disabled:opacity-50"
                :disabled="!canStop || actionLoading"
                type="button"
                @click="stopCurrentJob"
              >
                停止当前任务
              </button>
              <button
                class="rounded-2xl border border-white/20 px-4 py-3 text-sm font-semibold text-white transition hover:bg-white/10 disabled:cursor-not-allowed disabled:opacity-50"
                :disabled="!canRetry || actionLoading"
                type="button"
                @click="retryCurrentJob"
              >
                基于此任务重试
              </button>
            </div>
          </aside>
        </div>
      </section>

      <section class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
        <div class="flex flex-wrap items-center justify-between gap-3">
          <div>
            <p class="text-xs uppercase tracking-[0.24em] text-[var(--app-muted)]">Task Logs</p>
            <h3 class="mt-1 text-xl font-semibold text-slate-900">执行日志</h3>
          </div>
          <button
            class="rounded-2xl border border-[var(--app-border)] bg-white/80 px-4 py-2 text-sm font-semibold text-slate-700 transition hover:bg-white"
            type="button"
            @click="loadJob({ silent: true })"
          >
            刷新日志
          </button>
        </div>

        <div
          v-if="!logsPage || logsPage.records.length === 0"
          class="mt-5 rounded-2xl border border-dashed border-amber-300 bg-amber-50/70 p-5 text-sm text-amber-900"
        >
          暂无日志。任务刚创建时可能需要等待 Python ETL 回调。
        </div>

        <div
          v-else
          class="mt-5 space-y-3"
        >
          <article
            v-for="log in logsPage.records"
            :key="log.logId"
            class="rounded-[22px] border border-[var(--app-border)] bg-white/80 p-4"
          >
            <div class="flex flex-wrap items-center justify-between gap-3">
              <div class="flex items-center gap-2">
                <span :class="['rounded-full px-3 py-1 text-xs font-semibold', logLevelClass(log.logLevel)]">
                  {{ log.logLevel }}
                </span>
                <span class="text-xs text-[var(--app-muted)]">STEP {{ log.stepNo ?? '-' }}</span>
              </div>
              <span class="text-xs text-[var(--app-muted)]">{{ formatTime(log.createdAt) }}</span>
            </div>
            <p class="mt-3 text-sm leading-7 text-slate-800">{{ log.message }}</p>
            <pre
              v-if="log.contextJson"
              class="mt-3 max-h-44 overflow-auto rounded-2xl bg-slate-950 p-4 text-xs leading-6 text-slate-100"
            >{{ log.contextJson }}</pre>
          </article>
        </div>

        <div
          v-if="logsPage"
          class="mt-5 flex flex-wrap items-center justify-between gap-3 text-sm text-[var(--app-muted)]"
        >
          <span>第 {{ logsPage.pageNo }} / {{ Math.max(logsPage.totalPages, 1) }} 页，共 {{ logsPage.total }} 条</span>
          <div class="flex gap-2">
            <button
              class="rounded-full border border-[var(--app-border)] bg-white/80 px-4 py-2 font-semibold text-slate-700 disabled:cursor-not-allowed disabled:opacity-50"
              :disabled="pageNo <= 1"
              type="button"
              @click="changeLogPage(pageNo - 1)"
            >
              上一页
            </button>
            <button
              class="rounded-full border border-[var(--app-border)] bg-white/80 px-4 py-2 font-semibold text-slate-700 disabled:cursor-not-allowed disabled:opacity-50"
              :disabled="pageNo >= Math.max(logsPage.totalPages, 1)"
              type="button"
              @click="changeLogPage(pageNo + 1)"
            >
              下一页
            </button>
          </div>
        </div>
      </section>
    </template>
  </section>
</template>
