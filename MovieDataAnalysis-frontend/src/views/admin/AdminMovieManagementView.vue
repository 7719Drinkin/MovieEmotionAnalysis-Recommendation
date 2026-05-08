<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  createAdminMovie,
  deleteAdminMovie,
  fetchAdminMovieDetail,
  fetchAdminMovies,
  offlineAdminMovie,
  publishAdminMovie,
  updateAdminMovie,
} from '@/api/admin'
import { uploadImage } from '@/api/file'
import type { MovieAdminUpsertRequest, MovieAdminVO, PageResponse } from '@/types/api'

const statusFilters = [
  { label: '全部状态', value: '' },
  { label: '已上架', value: 'ONLINE' },
  { label: '已下架', value: 'OFFLINE' },
  { label: '已删除', value: 'DELETED' },
]

const submitStatusOptions = [
  { label: '下架 OFFLINE', value: 'OFFLINE' },
  { label: '上架 ONLINE', value: 'ONLINE' },
]

const page = ref<PageResponse<MovieAdminVO>>({
  pageNo: 1,
  pageSize: 10,
  total: 0,
  totalPages: 0,
  records: [],
})

const keyword = ref('')
const status = ref('')
const loading = ref(false)
const submitting = ref(false)
const posterUploading = ref(false)
const actionMovieId = ref<number | null>(null)
const errorMessage = ref('')
const actionMessage = ref('')

const form = reactive({
  movieId: '',
  title: '',
  originalTitle: '',
  summary: '',
  posterUrl: '',
  releaseDate: '',
  runtimeMinutes: '',
  language: 'zh-CN',
  region: 'CN',
  status: 'OFFLINE',
  directorIds: '',
  actorIds: '',
  genreIds: '',
  tagIds: '',
})

const hasPrev = computed(() => page.value.pageNo > 1)
const hasNext = computed(() => page.value.pageNo < page.value.totalPages)
const isEditMode = computed(() => Number(form.movieId) > 0)

async function loadMovies(targetPage = 1) {
  loading.value = true
  errorMessage.value = ''
  try {
    page.value = await fetchAdminMovies({
      keyword: keyword.value.trim() || undefined,
      status: status.value || undefined,
      pageNo: targetPage,
      pageSize: page.value.pageSize,
    })
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '电影列表加载失败'
  } finally {
    loading.value = false
  }
}

function parseIdList(input: string): number[] {
  if (!input.trim()) {
    return []
  }
  return Array.from(
    new Set(
      input
        .split(',')
        .map((item) => Number(item.trim()))
        .filter((value) => Number.isInteger(value) && value > 0),
    ),
  )
}

function buildPayload(): MovieAdminUpsertRequest {
  return {
    title: form.title.trim(),
    originalTitle: form.originalTitle.trim() || undefined,
    summary: form.summary.trim(),
    posterUrl: form.posterUrl.trim() || undefined,
    releaseDate: form.releaseDate || undefined,
    runtimeMinutes: form.runtimeMinutes.trim() ? Number(form.runtimeMinutes.trim()) : undefined,
    language: form.language.trim() || undefined,
    region: form.region.trim() || undefined,
    status: form.status || undefined,
    directorIds: parseIdList(form.directorIds),
    actorIds: parseIdList(form.actorIds),
    genreIds: parseIdList(form.genreIds),
    tagIds: parseIdList(form.tagIds),
  }
}

function resetForm() {
  form.movieId = ''
  form.title = ''
  form.originalTitle = ''
  form.summary = ''
  form.posterUrl = ''
  form.releaseDate = ''
  form.runtimeMinutes = ''
  form.language = 'zh-CN'
  form.region = 'CN'
  form.status = 'OFFLINE'
  form.directorIds = ''
  form.actorIds = ''
  form.genreIds = ''
  form.tagIds = ''
}

async function fillForEdit(movie: MovieAdminVO) {
  actionMovieId.value = movie.movieId
  errorMessage.value = ''
  actionMessage.value = ''
  try {
    const detail = await fetchAdminMovieDetail(movie.movieId)
    form.movieId = String(detail.movieId)
    form.title = detail.title
    form.originalTitle = detail.originalTitle ?? ''
    form.summary = detail.summary ?? ''
    form.posterUrl = detail.posterUrl ?? ''
    form.releaseDate = detail.releaseDate ?? ''
    form.runtimeMinutes = detail.runtimeMinutes == null ? '' : String(detail.runtimeMinutes)
    form.language = detail.language ?? 'zh-CN'
    form.region = detail.region ?? 'CN'
    form.status = detail.status === 'ONLINE' ? 'ONLINE' : 'OFFLINE'
    form.directorIds = detail.directorIds.join(',')
    form.actorIds = detail.actorIds.join(',')
    form.genreIds = detail.genreIds.join(',')
    form.tagIds = detail.tagIds.join(',')
    actionMessage.value = `已加载电影 #${detail.movieId} 的完整编辑数据。`
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '电影详情加载失败'
  } finally {
    actionMovieId.value = null
  }
}

async function uploadPoster(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) {
    return
  }
  posterUploading.value = true
  errorMessage.value = ''
  actionMessage.value = ''
  try {
    const uploaded = await uploadImage(file)
    form.posterUrl = uploaded.fileUrl
    actionMessage.value = `海报上传成功：${uploaded.fileName}`
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '海报上传失败'
  } finally {
    posterUploading.value = false
    input.value = ''
  }
}

async function submitMovieForm() {
  submitting.value = true
  errorMessage.value = ''
  actionMessage.value = ''
  try {
    const payload = buildPayload()
    if (!payload.title || !payload.summary) {
      throw new Error('标题与简介不能为空')
    }
    if (isEditMode.value) {
      await updateAdminMovie(Number(form.movieId), payload)
      actionMessage.value = `电影 #${form.movieId} 更新成功`
    } else {
      const result = await createAdminMovie(payload)
      actionMessage.value = `电影创建成功，ID：${result.id}`
    }
    await loadMovies(page.value.pageNo)
    resetForm()
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '电影提交失败'
  } finally {
    submitting.value = false
  }
}

async function submitStatusAction(movie: MovieAdminVO, action: 'publish' | 'offline' | 'delete') {
  actionMovieId.value = movie.movieId
  errorMessage.value = ''
  actionMessage.value = ''
  try {
    if (action === 'publish') {
      await publishAdminMovie(movie.movieId)
      actionMessage.value = `电影 #${movie.movieId} 已上架`
    } else if (action === 'offline') {
      await offlineAdminMovie(movie.movieId)
      actionMessage.value = `电影 #${movie.movieId} 已下架`
    } else {
      await deleteAdminMovie(movie.movieId)
      actionMessage.value = `电影 #${movie.movieId} 已删除`
    }
    await loadMovies(page.value.pageNo)
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '电影状态更新失败'
  } finally {
    actionMovieId.value = null
  }
}

function statusClass(value: string) {
  if (value === 'ONLINE') return 'deck-status-ok'
  if (value === 'OFFLINE') return 'deck-status-warn'
  if (value === 'DELETED') return 'deck-status-danger'
  return 'deck-status-neutral'
}

function statusText(value: string) {
  if (value === 'ONLINE') return '已上架'
  if (value === 'OFFLINE') return '已下架'
  if (value === 'DELETED') return '已删除'
  return value
}

onMounted(() => {
  void loadMovies()
})
</script>

<template>
  <section
    class="deck-workspace"
    data-e2e="admin-movies-page"
  >
    <aside class="deck-sidebar p-5">
      <p class="deck-kicker">Movie Master Data</p>
      <h2 class="mt-3 deck-heading">电影维护</h2>
      <p class="mt-4 deck-copy">
        支持电影列表查询、上下架、删除和主数据录入更新。编辑模式下请补全全部字段后提交。
      </p>
      <RouterLink
        class="deck-button deck-button-muted mt-5 w-full"
        to="/admin"
      >
        返回管理首页
      </RouterLink>

      <div class="mt-6 space-y-3">
        <input
          v-model="keyword"
          class="deck-input"
          placeholder="按电影名或源编码检索"
          type="search"
          @keyup.enter="loadMovies(1)"
        >
        <select
          v-model="status"
          class="deck-input"
        >
          <option
            v-for="option in statusFilters"
            :key="option.value || 'ALL_STATUS'"
            :value="option.value"
          >
            {{ option.label }}
          </option>
        </select>
        <button
          class="deck-button deck-button-primary w-full"
          :disabled="loading"
          type="button"
          @click="loadMovies(1)"
        >
          {{ loading ? '加载中...' : '查询电影' }}
        </button>
      </div>

      <div class="rail-stat mt-6">
        <p class="deck-kicker text-[0.6rem]">Movies</p>
        <p class="rail-number mt-2 text-neutral-950">{{ page.total }}</p>
        <p class="mt-1 text-sm text-[var(--app-muted)]">部电影</p>
      </div>
    </aside>

    <div class="space-y-4">
      <section class="deck-panel-strong p-5 sm:p-6">
        <p class="deck-kicker">Movie Ops</p>
        <h3 class="mt-2 text-3xl font-black text-neutral-950">电影维护工作台</h3>
        <p class="mt-3 deck-copy">
          状态操作可直接在列表中执行；新增与编辑共用同一表单，填入电影 ID 时进入编辑模式。
        </p>
      </section>

      <p
        v-if="errorMessage"
        class="deck-alert deck-alert-error"
      >
        {{ errorMessage }}
      </p>
      <p
        v-if="actionMessage"
        class="deck-alert deck-alert-success"
      >
        {{ actionMessage }}
      </p>

      <div class="grid gap-5 xl:grid-cols-[0.95fr_1.05fr]">
        <section class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
          <p class="text-xs uppercase tracking-[0.24em] text-[var(--app-muted)]">Create / Update</p>
          <h3 class="mt-2 text-2xl font-semibold text-slate-950">电影录入表单</h3>
          <p class="mt-2 text-sm text-[var(--app-muted)]">
            说明：更新模式下请补齐全部字段；导演/演员/类型/标签均为逗号分隔 ID 列表。
          </p>

          <div class="mt-4 grid gap-3">
            <input
              v-model="form.movieId"
              class="deck-input"
              placeholder="电影 ID（可选，填入即更新）"
              type="number"
            >
            <input
              v-model="form.title"
              class="deck-input"
              placeholder="标题（必填）"
              type="text"
            >
            <input
              v-model="form.originalTitle"
              class="deck-input"
              placeholder="原始标题（可选）"
              type="text"
            >
            <textarea
              v-model="form.summary"
              class="deck-input min-h-28 resize-y"
              placeholder="简介（必填）"
            ></textarea>
            <input
              v-model="form.posterUrl"
              class="deck-input"
              placeholder="海报 URL"
              type="url"
            >
            <div class="grid gap-3 rounded-[20px] border border-dashed border-[var(--app-border)] bg-white/70 p-3 sm:grid-cols-[1fr_auto] sm:items-center">
              <div>
                <p class="text-sm font-semibold text-slate-900">本地上传海报</p>
                <p class="mt-1 text-xs text-[var(--app-muted)]">支持 JPG、PNG、WEBP、GIF，上传后自动回填 URL。</p>
              </div>
              <label class="deck-button deck-button-muted cursor-pointer px-4 py-2 text-center text-sm">
                {{ posterUploading ? '上传中...' : '选择图片' }}
                <input
                  class="hidden"
                  :disabled="posterUploading"
                  accept="image/jpeg,image/png,image/webp,image/gif"
                  type="file"
                  @change="uploadPoster"
                >
              </label>
            </div>
            <img
              v-if="form.posterUrl"
              :src="form.posterUrl"
              alt="海报预览"
              class="h-44 w-full rounded-[20px] border border-[var(--app-border)] object-cover"
            >
            <div class="grid gap-3 sm:grid-cols-2">
              <input
                v-model="form.releaseDate"
                class="deck-input"
                type="date"
              >
              <input
                v-model="form.runtimeMinutes"
                class="deck-input"
                min="1"
                placeholder="片长（分钟）"
                type="number"
              >
            </div>
            <div class="grid gap-3 sm:grid-cols-2">
              <input
                v-model="form.language"
                class="deck-input"
                placeholder="语言，如 zh-CN"
                type="text"
              >
              <input
                v-model="form.region"
                class="deck-input"
                placeholder="地区，如 CN"
                type="text"
              >
            </div>
            <select
              v-model="form.status"
              class="deck-input"
            >
              <option
                v-for="option in submitStatusOptions"
                :key="option.value"
                :value="option.value"
              >
                {{ option.label }}
              </option>
            </select>
            <input
              v-model="form.directorIds"
              class="deck-input"
              placeholder="导演 IDs，例如 1001,1002"
              type="text"
            >
            <input
              v-model="form.actorIds"
              class="deck-input"
              placeholder="演员 IDs，例如 2001,2002"
              type="text"
            >
            <input
              v-model="form.genreIds"
              class="deck-input"
              placeholder="类型 IDs，例如 3001,3002"
              type="text"
            >
            <input
              v-model="form.tagIds"
              class="deck-input"
              placeholder="标签 IDs，例如 4001,4002"
              type="text"
            >
          </div>

          <div class="mt-4 grid grid-cols-2 gap-2">
            <button
              class="deck-button deck-button-primary"
              :disabled="submitting"
              type="button"
              @click="submitMovieForm"
            >
              {{ submitting ? '提交中...' : isEditMode ? '提交更新' : '创建电影' }}
            </button>
            <button
              class="deck-button deck-button-muted"
              :disabled="submitting"
              type="button"
              @click="resetForm"
            >
              清空表单
            </button>
          </div>
        </section>

        <section class="space-y-4">
          <div
            v-if="loading"
            class="rounded-[28px] border border-[var(--app-border)] bg-white/75 p-8 text-sm text-[var(--app-muted)]"
          >
            正在加载电影列表...
          </div>
          <div
            v-else-if="page.records.length === 0"
            class="rounded-[28px] border border-dashed border-amber-300 bg-amber-50/70 p-8 text-sm text-amber-900"
          >
            当前筛选条件下没有电影。
          </div>
          <div
            v-else
            class="space-y-3"
            data-e2e="admin-movies-list"
          >
            <article
              v-for="movie in page.records"
              :key="movie.movieId"
              class="rounded-[24px] border border-[var(--app-border)] bg-[var(--app-surface)] p-4"
            >
              <div class="flex flex-wrap items-center gap-2">
                <span :class="['deck-status', statusClass(movie.status)]">
                  {{ statusText(movie.status) }}
                </span>
                <span class="text-xs text-[var(--app-muted)]">#{{ movie.movieId }}</span>
                <span class="text-xs text-[var(--app-muted)]">评分 {{ movie.avgScore }}</span>
                <span class="text-xs text-[var(--app-muted)]">更新于 {{ movie.updatedAt }}</span>
              </div>
              <h4 class="mt-3 text-xl font-semibold text-slate-950">
                {{ movie.title }}
              </h4>
              <p class="mt-1 text-sm text-[var(--app-muted)]">
                上映年份：{{ movie.releaseYear || '未知' }}
              </p>
              <div class="mt-4 grid grid-cols-2 gap-2 sm:grid-cols-4">
                <button
                  class="deck-button deck-button-muted px-3 py-2 text-sm"
                  :disabled="actionMovieId === movie.movieId"
                  type="button"
                  @click="fillForEdit(movie)"
                >
                  {{ actionMovieId === movie.movieId ? '加载中...' : '编辑回填' }}
                </button>
                <button
                  class="deck-button deck-button-success px-3 py-2 text-sm"
                  :disabled="actionMovieId === movie.movieId || movie.status === 'ONLINE'"
                  type="button"
                  @click="submitStatusAction(movie, 'publish')"
                >
                  上架
                </button>
                <button
                  class="deck-button deck-button-warning px-3 py-2 text-sm"
                  :disabled="actionMovieId === movie.movieId || movie.status !== 'ONLINE'"
                  type="button"
                  @click="submitStatusAction(movie, 'offline')"
                >
                  下架
                </button>
                <button
                  class="deck-button deck-button-danger px-3 py-2 text-sm"
                  :disabled="actionMovieId === movie.movieId || movie.status === 'DELETED'"
                  type="button"
                  @click="submitStatusAction(movie, 'delete')"
                >
                  删除
                </button>
              </div>
            </article>
          </div>

          <div class="flex items-center justify-between rounded-[24px] border border-[var(--app-border)] bg-white/70 px-4 py-3 text-sm text-[var(--app-muted)]">
            <span>第 {{ page.pageNo }} / {{ page.totalPages || 1 }} 页，共 {{ page.total }} 条</span>
            <div class="flex gap-2">
              <button
                class="rounded-xl border border-[var(--app-border)] px-3 py-2 disabled:cursor-not-allowed disabled:opacity-40"
                :disabled="!hasPrev || loading"
                type="button"
                @click="loadMovies(page.pageNo - 1)"
              >
                上一页
              </button>
              <button
                class="rounded-xl border border-[var(--app-border)] px-3 py-2 disabled:cursor-not-allowed disabled:opacity-40"
                :disabled="!hasNext || loading"
                type="button"
                @click="loadMovies(page.pageNo + 1)"
              >
                下一页
              </button>
            </div>
          </div>
        </section>
      </div>
    </div>
  </section>
</template>
