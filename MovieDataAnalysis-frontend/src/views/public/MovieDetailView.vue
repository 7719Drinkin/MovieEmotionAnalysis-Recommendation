<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { fetchMovieCredits, fetchMovieDetail, fetchMovieMedia } from '@/api/movie'
import type { MovieCreditVO, MovieDetailVO, MovieMediaVO } from '@/types/api'

const route = useRoute()
const movie = ref<MovieDetailVO | null>(null)
const credits = ref<MovieCreditVO[]>([])
const media = ref<MovieMediaVO | null>(null)
const loading = ref(false)
const errorMessage = ref('')

async function loadMovieDetail() {
  const movieId = Number(route.params.movieId)
  if (!Number.isFinite(movieId)) {
    errorMessage.value = '电影 ID 不合法'
    return
  }

  loading.value = true
  errorMessage.value = ''
  try {
    const [detail, creditList, mediaInfo] = await Promise.all([
      fetchMovieDetail(movieId),
      fetchMovieCredits(movieId),
      fetchMovieMedia(movieId),
    ])
    movie.value = detail
    credits.value = creditList
    media.value = mediaInfo
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '电影详情加载失败'
  } finally {
    loading.value = false
  }
}

function formatScore(score: string | number) {
  const value = Number(score)
  return Number.isFinite(value) ? value.toFixed(1) : '0.0'
}

onMounted(() => {
  void loadMovieDetail()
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
  </section>
</template>
