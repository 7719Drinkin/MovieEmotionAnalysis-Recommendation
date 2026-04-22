<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { fetchSentimentSummary } from '@/api/analytics'
import {
  createTopic,
  favoriteTopic,
  fetchHotReviews,
  fetchTopics,
  likeTopic,
  unfavoriteTopic,
  unlikeTopic,
} from '@/api/community'
import { useAuthStore } from '@/stores/auth'
import type { EntityId, ReviewVO, SentimentSummaryVO, TopicCardVO } from '@/types/api'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const hotReviews = ref<ReviewVO[]>([])
const topics = ref<TopicCardVO[]>([])
const sentimentSummary = ref<SentimentSummaryVO | null>(null)
const loading = ref(false)
const submittingTopic = ref(false)
const interactingTopicId = ref<EntityId | null>(null)
const errorMessage = ref('')
const actionMessage = ref('')
const topicForm = ref({
  title: '',
  content: '',
})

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
    await authStore.ensureLoaded()
    const [topicPage, reviews, sentiment] = await Promise.all([
      fetchTopics({ pageNo: 1, pageSize: 12 }),
      fetchHotReviews({ limit: 8 }),
      fetchSentimentSummary(),
    ])
    topics.value = topicPage.records
    hotReviews.value = reviews
    sentimentSummary.value = sentiment
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '互动社区数据加载失败'
  } finally {
    loading.value = false
  }
}

async function submitTopic() {
  if (!await requireSignedIn()) {
    return
  }
  if (topicForm.value.title.trim().length < 2) {
    errorMessage.value = '话题标题至少 2 个字符'
    return
  }
  if (topicForm.value.content.trim().length < 5) {
    errorMessage.value = '话题内容至少 5 个字符'
    return
  }
  submittingTopic.value = true
  errorMessage.value = ''
  actionMessage.value = ''
  try {
    await createTopic({
      title: topicForm.value.title.trim(),
      content: topicForm.value.content.trim(),
    })
    topicForm.value = { title: '', content: '' }
    actionMessage.value = '话题已提交，管理员审核通过后会出现在社区列表中。'
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '话题发布失败'
  } finally {
    submittingTopic.value = false
  }
}

async function toggleTopicLike(topic: TopicCardVO) {
  if (!await requireSignedIn()) {
    return
  }
  interactingTopicId.value = topic.topicId
  errorMessage.value = ''
  try {
    if (topic.likedByCurrentUser) {
      await unlikeTopic(topic.topicId)
      topic.likedByCurrentUser = false
      topic.likeCount = Math.max(0, topic.likeCount - 1)
    } else {
      await likeTopic(topic.topicId)
      topic.likedByCurrentUser = true
      topic.likeCount += 1
    }
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '话题点赞操作失败'
  } finally {
    interactingTopicId.value = null
  }
}

async function toggleTopicFavorite(topic: TopicCardVO) {
  if (!await requireSignedIn()) {
    return
  }
  interactingTopicId.value = topic.topicId
  errorMessage.value = ''
  try {
    if (topic.favoritedByCurrentUser) {
      await unfavoriteTopic(topic.topicId)
      topic.favoritedByCurrentUser = false
      topic.favoriteCount = Math.max(0, topic.favoriteCount - 1)
    } else {
      await favoriteTopic(topic.topicId)
      topic.favoritedByCurrentUser = true
      topic.favoriteCount += 1
    }
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '话题收藏操作失败'
  } finally {
    interactingTopicId.value = null
  }
}

async function requireSignedIn() {
  await authStore.ensureLoaded()
  if (authStore.isAuthenticated) {
    return true
  }
  actionMessage.value = '请先登录后再参与社区互动。'
  await router.push({ name: 'login', query: { redirect: route.fullPath } })
  return false
}

onMounted(() => {
  void loadCommunity()
})
</script>

<template>
  <section class="space-y-5">
    <div class="overflow-hidden rounded-[32px] border border-[var(--app-border)] bg-[var(--app-surface-strong)]">
      <div class="grid gap-0 lg:grid-cols-[1.1fr_0.9fr]">
        <div class="p-6 lg:p-8">
          <p class="text-sm font-medium uppercase tracking-[0.28em] text-[var(--app-muted)]">Community</p>
          <h2 class="mt-3 text-3xl font-semibold text-slate-950">话题社区与评论洞察</h2>
          <p class="mt-4 max-w-3xl text-sm leading-7 text-[var(--app-muted)]">
            本页承接需求文档中的互动社区与情感分析能力：用户可发布电影话题、查看审核通过的话题，电影评论数据继续用于 SnowNLP 情感统计。
          </p>
          <button
            class="mt-6 w-fit rounded-2xl bg-[var(--app-accent-strong)] px-5 py-3 text-sm font-semibold text-white transition hover:bg-[var(--app-accent)] disabled:cursor-not-allowed disabled:opacity-60"
            :disabled="loading"
            type="button"
            @click="loadCommunity"
          >
            {{ loading ? '刷新中...' : '刷新社区数据' }}
          </button>
        </div>

        <form
          class="border-t border-[var(--app-border)] bg-slate-950 p-6 text-white lg:border-l lg:border-t-0 lg:p-8"
          @submit.prevent="submitTopic"
        >
          <p class="text-xs uppercase tracking-[0.24em] text-amber-200">New Topic</p>
          <h3 class="mt-2 text-2xl font-semibold">发布电影话题</h3>
          <p class="mt-3 text-sm leading-7 text-slate-300">
            话题提交后进入管理员审核队列，审核通过后才会公开展示。
          </p>
          <RouterLink
            v-if="!authStore.isAuthenticated"
            class="mt-4 inline-flex rounded-full bg-white px-4 py-2 text-sm font-semibold text-slate-950"
            :to="{ name: 'login', query: { redirect: route.fullPath } }"
          >
            登录后发布
          </RouterLink>
          <div class="mt-5 space-y-3">
            <input
              v-model="topicForm.title"
              class="w-full rounded-2xl border border-white/10 bg-white/10 px-4 py-3 text-sm text-white outline-none transition placeholder:text-slate-400 focus:border-amber-300"
              maxlength="120"
              placeholder="话题标题"
              type="text"
            >
            <textarea
              v-model="topicForm.content"
              class="min-h-32 w-full resize-y rounded-2xl border border-white/10 bg-white/10 px-4 py-3 text-sm leading-7 text-white outline-none transition placeholder:text-slate-400 focus:border-amber-300"
              maxlength="5000"
              placeholder="写下你的观点、推荐理由或讨论问题"
            ></textarea>
            <button
              class="w-full rounded-2xl bg-amber-300 px-4 py-3 text-sm font-semibold text-slate-950 transition hover:bg-amber-200 disabled:cursor-not-allowed disabled:opacity-50"
              :disabled="submittingTopic || !authStore.isAuthenticated"
              type="submit"
            >
              {{ submittingTopic ? '提交中...' : '提交审核' }}
            </button>
          </div>
        </form>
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
          <p class="text-xs uppercase tracking-[0.24em] text-[var(--app-muted)]">Topics</p>
          <h3 class="mt-1 text-xl font-semibold text-slate-900">社区话题</h3>
        </div>
        <span class="rounded-full bg-amber-100 px-3 py-1 text-xs font-semibold text-amber-900">
          仅展示审核通过内容
        </span>
      </div>

      <div
        v-if="topics.length === 0"
        class="mt-5 rounded-2xl border border-dashed border-amber-300 bg-amber-50/70 p-5 text-sm text-amber-900"
      >
        暂无公开话题。发布话题并完成管理员审核后会出现在这里。
      </div>

      <div
        v-else
        class="mt-5 grid gap-4 lg:grid-cols-2"
      >
        <article
          v-for="topic in topics"
          :key="topic.topicId"
          class="rounded-[24px] border border-[var(--app-border)] bg-white/80 p-5 transition hover:-translate-y-0.5 hover:bg-white"
        >
          <RouterLink :to="{ name: 'topic-detail', params: { topicId: topic.topicId } }">
            <div class="flex items-start justify-between gap-3">
              <div class="min-w-0">
                <h4 class="line-clamp-2 text-lg font-semibold text-slate-950">{{ topic.title }}</h4>
                <p class="mt-1 text-xs text-[var(--app-muted)]">{{ topic.nickname }} · {{ topic.createdAt }}</p>
              </div>
              <span class="rounded-full bg-slate-100 px-3 py-1 text-xs font-semibold text-slate-700">
                {{ topic.commentCount }} 评论
              </span>
            </div>
            <p class="mt-4 line-clamp-3 text-sm leading-7 text-slate-700">{{ topic.summary }}</p>
          </RouterLink>

          <div class="mt-4 flex flex-wrap items-center gap-2 border-t border-slate-100 pt-4">
            <button
              :class="[
                'rounded-full px-4 py-2 text-xs font-semibold transition disabled:cursor-not-allowed disabled:opacity-50',
                topic.likedByCurrentUser ? 'bg-slate-950 text-white' : 'bg-amber-100 text-amber-900 hover:bg-amber-200',
              ]"
              :disabled="interactingTopicId === topic.topicId"
              type="button"
              @click="toggleTopicLike(topic)"
            >
              {{ topic.likedByCurrentUser ? '取消点赞' : '点赞' }} {{ topic.likeCount }}
            </button>
            <button
              :class="[
                'rounded-full px-4 py-2 text-xs font-semibold transition disabled:cursor-not-allowed disabled:opacity-50',
                topic.favoritedByCurrentUser ? 'bg-slate-950 text-white' : 'bg-slate-100 text-slate-700 hover:bg-slate-200',
              ]"
              :disabled="interactingTopicId === topic.topicId"
              type="button"
              @click="toggleTopicFavorite(topic)"
            >
              {{ topic.favoritedByCurrentUser ? '取消收藏' : '收藏' }} {{ topic.favoriteCount }}
            </button>
          </div>
        </article>
      </div>
    </section>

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
