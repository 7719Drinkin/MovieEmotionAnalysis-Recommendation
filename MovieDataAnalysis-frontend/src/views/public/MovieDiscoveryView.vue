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
  <section class="deck-workspace">
    <aside class="deck-sidebar p-5">
      <p class="deck-kicker">Movie Archive</p>
      <h2 class="mt-3 deck-heading">电影资源</h2>
      <p class="mt-4 deck-copy">
        读取 `/movies` 与 `/genres`。TMDb 同步完成后，筛选与排序会直接作用于入库电影数据。
      </p>

      <div class="mt-6 grid gap-3">
        <div class="rail-stat">
          <p class="deck-kicker text-[0.6rem]">Total</p>
          <p class="rail-number mt-2 text-neutral-950">{{ total }}</p>
          <p class="mt-1 text-sm text-[var(--app-muted)]">部电影</p>
        </div>
        <div class="rail-stat">
          <p class="deck-kicker text-[0.6rem]">Genre</p>
          <p class="mt-2 text-2xl font-black text-neutral-950">{{ genres.length }}</p>
          <p class="mt-1 text-sm text-[var(--app-muted)]">个类型可筛选</p>
        </div>
      </div>

      <div class="mt-6 space-y-3">
        <input
          v-model.trim="keyword"
          class="deck-input"
          placeholder="搜索电影标题、原名或简介"
          type="search"
          @keyup.enter="loadMovies(1)"
        >
        <select
          v-model.number="selectedGenreId"
          class="deck-input"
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
          class="deck-input"
        >
          <option value="updatedAt">最近更新</option>
          <option value="releaseYear">上映年份</option>
          <option value="avgScore">综合评分</option>
          <option value="scoreCount">评分人数</option>
          <option value="title">标题</option>
        </select>
        <button
          class="deck-button deck-button-primary w-full"
          type="button"
          @click="loadMovies(1)"
        >
          查询
        </button>
        <button
          class="deck-button deck-button-muted w-full"
          type="button"
          @click="resetFilters"
        >
          重置
        </button>
      </div>
    </aside>

    <div class="space-y-4">
      <section class="deck-panel-strong p-5 sm:p-6">
        <div class="relative z-10 flex flex-col gap-4 lg:flex-row lg:items-end lg:justify-between">
          <div>
            <p class="deck-kicker">Search Result</p>
            <h3 class="mt-2 text-3xl font-black text-neutral-950">电影资源已经接入真实后端查询。</h3>
            <p class="mt-3 max-w-3xl deck-copy">
              侧栏负责筛选，右侧专注展示结果。视觉保持中性，让海报和评分成为主要信息。
            </p>
          </div>
          <span class="deck-status deck-status-warn">第 {{ pageNo }} 页</span>
        </div>
      </section>

      <p
        v-if="errorMessage"
        class="deck-alert deck-alert-error"
      >
        {{ errorMessage }}
      </p>

      <div
        v-if="loading"
        class="deck-panel p-8 text-center text-sm text-[var(--app-muted)]"
      >
        正在加载电影数据...
      </div>

      <div
        v-else-if="movies.length === 0"
        class="deck-panel border-dashed border-amber-400/50 p-8 text-center text-sm text-[var(--app-muted)]"
      >
        暂无电影数据。请先在管理后台触发 TMDb 同步任务。
      </div>

      <div
        v-else
        class="grid gap-4 md:grid-cols-2 2xl:grid-cols-3"
      >
        <RouterLink
          v-for="movie in movies"
          :key="movie.movieId"
          class="deck-card group overflow-hidden hover:-translate-y-1 hover:border-amber-500/40 hover:bg-white/90"
          :to="`/movies/${movie.movieId}`"
        >
          <div class="grid grid-cols-[104px_1fr] gap-4 p-4">
            <div class="h-40 overflow-hidden rounded-[18px] bg-neutral-900">
              <img
                v-if="movie.posterUrl"
                :alt="movie.title"
                :src="movie.posterUrl"
                class="h-full w-full object-cover grayscale-[10%] transition duration-300 group-hover:scale-105 group-hover:grayscale-0"
              >
              <div
                v-else
                class="flex h-full w-full items-center justify-center bg-neutral-900 text-sm font-black text-stone-100"
              >
                No Poster
              </div>
            </div>
            <div class="min-w-0">
              <div class="flex items-start justify-between gap-3">
                <h3 class="line-clamp-2 text-lg font-black leading-snug text-neutral-950">{{ movie.title }}</h3>
                <span class="rounded-full bg-neutral-950 px-3 py-1 font-[var(--font-mono)] text-xs font-black text-amber-200">
                  {{ formatScore(movie.avgScore) }}
                </span>
              </div>
              <p class="mt-2 deck-kicker text-[0.58rem]">
                {{ movie.releaseYear ?? '未知年份' }}
              </p>
              <div class="mt-3 flex flex-wrap gap-2">
                <span
                  v-for="genre in movie.genreNames"
                  :key="genre"
                  class="deck-status deck-status-neutral"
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

      <div class="deck-panel flex items-center justify-between p-4">
        <button
          class="deck-button deck-button-muted"
          :disabled="pageNo <= 1 || loading"
          type="button"
          @click="loadMovies(pageNo - 1)"
        >
          上一页
        </button>
        <span class="text-sm font-bold text-[var(--app-muted)]">第 {{ pageNo }} 页</span>
        <button
          class="deck-button deck-button-muted"
          :disabled="pageNo * pageSize >= total || loading"
          type="button"
          @click="loadMovies(pageNo + 1)"
        >
          下一页
        </button>
      </div>
    </div>
  </section>
</template>
