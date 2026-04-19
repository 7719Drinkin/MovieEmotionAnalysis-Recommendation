<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { fetchGenres, fetchMovies } from '@/api/movie'
import type { GenreVO, MovieCardVO, PageResponse } from '@/types/api'

const genres = ref<GenreVO[]>([])
const movies = ref<MovieCardVO[]>([])
const keyword = ref('')
const selectedGenreId = ref<number | undefined>()
const sortBy = ref('updatedAt')
const pageNo = ref(1)
const pageSize = 12
const total = ref(0)
const loading = ref(false)
const errorMessage = ref('')

async function loadGenres() {
  genres.value = await fetchGenres()
}

async function loadMovies(targetPage = 1) {
  loading.value = true
  errorMessage.value = ''
  try {
    const page: PageResponse<MovieCardVO> = await fetchMovies({
      keyword: keyword.value || undefined,
      genreIds: selectedGenreId.value,
      sortBy: sortBy.value,
      sortDirection: 'DESC',
      pageNo: targetPage,
      pageSize,
    })
    movies.value = page.records
    total.value = page.total
    pageNo.value = page.pageNo
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '电影列表加载失败'
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  keyword.value = ''
  selectedGenreId.value = undefined
  sortBy.value = 'updatedAt'
  void loadMovies(1)
}

function formatScore(score: string | number) {
  const value = Number(score)
  return Number.isFinite(value) ? value.toFixed(1) : '0.0'
}

onMounted(() => {
  void loadGenres()
  void loadMovies()
})
</script>

<template>
  <section class="space-y-5">
    <div class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface-strong)] p-6">
      <p class="text-sm font-medium uppercase tracking-[0.28em] text-[var(--app-muted)]">Movies</p>
      <div class="mt-3 flex flex-col gap-5 lg:flex-row lg:items-end lg:justify-between">
        <div>
          <h2 class="text-3xl font-semibold text-slate-900">电影资源已经接入真实后端查询。</h2>
          <p class="mt-4 max-w-3xl text-sm leading-7 text-[var(--app-muted)]">
            当前页面读取 `/movies` 与 `/genres`。当 Python ETL 完成 TMDb 同步后，电影卡片会直接展示入库数据。
          </p>
        </div>
        <div class="rounded-2xl bg-amber-50 px-4 py-3 text-sm text-amber-900">
          共 {{ total }} 部电影
        </div>
      </div>
    </div>

    <div class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
      <div class="grid gap-3 lg:grid-cols-[1.4fr_1fr_1fr_auto_auto]">
        <input
          v-model.trim="keyword"
          class="rounded-2xl border border-[var(--app-border)] bg-white/90 px-4 py-3 text-sm outline-none transition focus:border-amber-400"
          placeholder="搜索电影标题、原名或简介"
          type="search"
          @keyup.enter="loadMovies(1)"
        >
        <select
          v-model.number="selectedGenreId"
          class="rounded-2xl border border-[var(--app-border)] bg-white/90 px-4 py-3 text-sm outline-none transition focus:border-amber-400"
        >
          <option :value="undefined">全部类型</option>
          <option
            v-for="genre in genres"
            :key="genre.genreId"
            :value="genre.genreId"
          >
            {{ genre.name }}
          </option>
        </select>
        <select
          v-model="sortBy"
          class="rounded-2xl border border-[var(--app-border)] bg-white/90 px-4 py-3 text-sm outline-none transition focus:border-amber-400"
        >
          <option value="updatedAt">最近更新</option>
          <option value="releaseYear">上映年份</option>
          <option value="avgScore">综合评分</option>
          <option value="scoreCount">评分人数</option>
          <option value="title">标题</option>
        </select>
        <button
          class="rounded-2xl bg-[var(--app-accent-strong)] px-5 py-3 text-sm font-semibold text-white transition hover:bg-[var(--app-accent)]"
          type="button"
          @click="loadMovies(1)"
        >
          查询
        </button>
        <button
          class="rounded-2xl border border-[var(--app-border)] bg-white/80 px-5 py-3 text-sm font-semibold text-slate-700 transition hover:bg-white"
          type="button"
          @click="resetFilters"
        >
          重置
        </button>
      </div>
    </div>

    <p
      v-if="errorMessage"
      class="rounded-2xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
    >
      {{ errorMessage }}
    </p>

    <div
      v-if="loading"
      class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-8 text-center text-sm text-[var(--app-muted)]"
    >
      正在加载电影数据...
    </div>

    <div
      v-else-if="movies.length === 0"
      class="rounded-[28px] border border-dashed border-amber-300 bg-amber-50/70 p-8 text-center text-sm text-amber-900"
    >
      暂无电影数据。请先在管理后台触发 TMDb 同步任务。
    </div>

    <div
      v-else
      class="grid gap-4 md:grid-cols-2 xl:grid-cols-3"
    >
      <RouterLink
        v-for="movie in movies"
        :key="movie.movieId"
        class="overflow-hidden rounded-[24px] border border-[var(--app-border)] bg-[var(--app-surface)] shadow-[0_18px_60px_rgba(120,53,15,0.08)]"
        :to="`/movies/${movie.movieId}`"
      >
        <div class="grid grid-cols-[112px_1fr] gap-4 p-4">
          <div class="h-40 overflow-hidden rounded-2xl bg-slate-200">
            <img
              v-if="movie.posterUrl"
              :alt="movie.title"
              :src="movie.posterUrl"
              class="h-full w-full object-cover"
            >
            <div
              v-else
              class="flex h-full w-full items-center justify-center bg-slate-900 text-sm font-semibold text-white"
            >
              No Poster
            </div>
          </div>
          <div class="min-w-0">
            <div class="flex items-start justify-between gap-3">
              <h3 class="line-clamp-2 text-lg font-semibold text-slate-900">{{ movie.title }}</h3>
              <span class="rounded-full bg-slate-900 px-3 py-1 text-xs font-semibold text-white">
                {{ formatScore(movie.avgScore) }}
              </span>
            </div>
            <p class="mt-2 text-xs uppercase tracking-[0.2em] text-[var(--app-muted)]">
              {{ movie.releaseYear ?? '未知年份' }}
            </p>
            <div class="mt-3 flex flex-wrap gap-2">
              <span
                v-for="genre in movie.genreNames"
                :key="genre"
                class="rounded-full bg-amber-100 px-3 py-1 text-xs font-medium text-amber-900"
              >
                {{ genre }}
              </span>
            </div>
            <p class="mt-3 line-clamp-3 text-sm leading-6 text-[var(--app-muted)]">
              {{ movie.summary || '暂无简介' }}
            </p>
          </div>
        </div>
      </RouterLink>
    </div>

    <div class="flex items-center justify-between rounded-[24px] border border-[var(--app-border)] bg-[var(--app-surface)] p-4">
      <button
        class="rounded-2xl border border-[var(--app-border)] bg-white/80 px-4 py-2 text-sm font-semibold text-slate-700 disabled:cursor-not-allowed disabled:opacity-50"
        :disabled="pageNo <= 1 || loading"
        type="button"
        @click="loadMovies(pageNo - 1)"
      >
        上一页
      </button>
      <span class="text-sm text-[var(--app-muted)]">第 {{ pageNo }} 页</span>
      <button
        class="rounded-2xl border border-[var(--app-border)] bg-white/80 px-4 py-2 text-sm font-semibold text-slate-700 disabled:cursor-not-allowed disabled:opacity-50"
        :disabled="pageNo * pageSize >= total || loading"
        type="button"
        @click="loadMovies(pageNo + 1)"
      >
        下一页
      </button>
    </div>
  </section>
</template>
