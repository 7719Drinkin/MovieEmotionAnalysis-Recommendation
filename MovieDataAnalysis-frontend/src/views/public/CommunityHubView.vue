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
import { uploadImage } from '@/api/file'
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
const uploadingTopicImages = ref(false)
const interactingTopicId = ref<EntityId | null>(null)
const errorMessage = ref('')
const actionMessage = ref('')
const topicImageInput = ref<HTMLInputElement | null>(null)
const topicForm = ref({
  title: '',
  content: '',
  imageUrls: [] as string[],
})

const sentimentCards = computed(() => [
  { label: '正向评论', value: sentimentSummary.value?.positiveRatio ?? 0 },
  { label: '中性评论', value: sentimentSummary.value?.neutralRatio ?? 0 },
  { label: '负向评论', value: sentimentSummary.value?.negativeRatio ?? 0 },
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
      imageUrls: topicForm.value.imageUrls,
    })
    topicForm.value = { title: '', content: '', imageUrls: [] }
    actionMessage.value = '话题已提交，管理员审核通过后会出现在社区列表中。'
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '话题发布失败'
  } finally {
    submittingTopic.value = false
  }
}

function triggerTopicImageUpload() {
  topicImageInput.value?.click()
}

function removeTopicImage(index: number) {
  topicForm.value.imageUrls.splice(index, 1)
}

async function handleTopicImageSelection(event: Event) {
  const input = event.target as HTMLInputElement | null
  const files = Array.from(input?.files ?? [])
  if (files.length === 0) {
    return
  }
  if (!await requireSignedIn()) {
    if (input) {
      input.value = ''
    }
    return
  }
  uploadingTopicImages.value = true
  errorMessage.value = ''
  actionMessage.value = ''
  try {
    const uploads = await Promise.all(files.map((file) => uploadImage(file)))
    const nextUrls = [...topicForm.value.imageUrls, ...uploads.map((item) => item.fileUrl)]
    topicForm.value.imageUrls = Array.from(new Set(nextUrls)).slice(0, 9)
    actionMessage.value = `已上传 ${uploads.length} 张话题图片`
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '话题图片上传失败'
  } finally {
    uploadingTopicImages.value = false
    if (input) {
      input.value = ''
    }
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
  <section class="deck-workspace">
    <aside class="deck-sidebar-dark deck-sidebar p-5">
      <p class="deck-kicker text-stone-400">Community Desk</p>
      <h2 class="mt-3 font-[var(--font-display)] text-5xl font-black uppercase leading-none tracking-[-0.04em] text-stone-50">
        话题社区与评论洞察
      </h2>
      <p class="mt-4 text-sm leading-7 text-stone-300">
        用户发布电影话题，管理员审核后公开；评论继续进入 SnowNLP 情感统计。
      </p>

      <button
        class="deck-button deck-button-warning mt-5 w-full"
        :disabled="loading"
        type="button"
        @click="loadCommunity"
      >
        {{ loading ? '刷新中...' : '刷新社区数据' }}
      </button>

      <div class="mt-6 grid gap-3">
        <article
          v-for="item in sentimentCards"
          :key="item.label"
          class="rounded-[20px] border border-white/10 bg-white/[0.06] p-4"
        >
          <p class="deck-kicker text-[0.58rem] text-stone-400">{{ item.label }}</p>
          <p class="rail-number mt-2 text-amber-200">{{ formatRatio(item.value) }}</p>
        </article>
      </div>
      <p class="mt-4 text-sm text-stone-400">样本量 {{ sentimentSummary?.totalSampleCount ?? 0 }} 条</p>
    </aside>

    <div class="space-y-4">
      <section class="deck-panel-strong p-5 sm:p-6">
        <div class="relative z-10 grid gap-5 xl:grid-cols-[0.9fr_1.1fr]">
          <div>
            <p class="deck-kicker">Public Topics</p>
            <h3 class="mt-2 deck-heading">社区话题</h3>
            <p class="mt-3 deck-copy">
              右侧显示审核通过的话题与全站热门评论。发布入口保留在本页顶部，避免用户在社区浏览时跳转。
            </p>
          </div>

          <form
            class="rounded-[24px] border border-black/10 bg-white/60 p-4"
            @submit.prevent="submitTopic"
          >
            <div class="flex items-center justify-between gap-3">
              <div>
                <p class="deck-kicker text-[0.58rem]">New Topic</p>
                <h4 class="mt-1 text-xl font-black text-neutral-950">发布电影话题</h4>
              </div>
              <RouterLink
                v-if="!authStore.isAuthenticated"
                class="deck-button deck-button-muted px-3 py-2 text-xs"
                :to="{ name: 'login', query: { redirect: route.fullPath } }"
              >
                登录
              </RouterLink>
            </div>
            <div class="mt-4 space-y-3">
              <input
                v-model="topicForm.title"
                class="deck-input"
                maxlength="120"
                placeholder="话题标题"
                type="text"
              >
              <textarea
                v-model="topicForm.content"
                class="deck-input min-h-28 resize-y leading-7"
                maxlength="5000"
                placeholder="写下你的观点、推荐理由或讨论问题"
              ></textarea>
              <input
                ref="topicImageInput"
                accept="image/*"
                class="hidden"
                multiple
                type="file"
                @change="handleTopicImageSelection"
              >
              <div class="rounded-[20px] border border-dashed border-black/10 bg-white/70 p-3">
                <div class="flex flex-wrap items-center justify-between gap-3">
                  <div>
                    <p class="text-sm font-semibold text-neutral-950">话题配图</p>
                    <p class="text-xs text-[var(--app-muted)]">最多 9 张，直接复用系统图片上传接口。</p>
                  </div>
                  <button
                    class="deck-button deck-button-muted px-3 py-2 text-xs"
                    :disabled="uploadingTopicImages || !authStore.isAuthenticated || topicForm.imageUrls.length >= 9"
                    type="button"
                    @click="triggerTopicImageUpload"
                  >
                    {{ uploadingTopicImages ? '上传中...' : '上传图片' }}
                  </button>
                </div>

                <div
                  v-if="topicForm.imageUrls.length > 0"
                  class="mt-3 grid gap-3 sm:grid-cols-3"
                >
                  <div
                    v-for="(imageUrl, index) in topicForm.imageUrls"
                    :key="`${imageUrl}-${index}`"
                    class="overflow-hidden rounded-[18px] border border-black/10 bg-neutral-950/5"
                  >
                    <img
                      :src="imageUrl"
                      alt="话题图片预览"
                      class="h-28 w-full object-cover"
                    >
                    <button
                      class="deck-button deck-button-muted w-full rounded-none border-0 px-3 py-2 text-xs"
                      type="button"
                      @click="removeTopicImage(index)"
                    >
                      移除
                    </button>
                  </div>
                </div>
              </div>
              <button
                class="deck-button deck-button-primary w-full"
                :disabled="submittingTopic || uploadingTopicImages || !authStore.isAuthenticated"
                type="submit"
              >
                {{ submittingTopic ? '提交中...' : '提交审核' }}
              </button>
            </div>
          </form>
        </div>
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

      <section class="deck-panel p-5">
        <div class="flex flex-wrap items-center justify-between gap-3">
          <div>
            <p class="deck-kicker">Topics</p>
            <h3 class="mt-1 text-2xl font-black text-neutral-950">社区话题</h3>
          </div>
          <span class="deck-status deck-status-warn">仅展示审核通过内容</span>
        </div>

        <div
          v-if="topics.length === 0"
          class="mt-5 rounded-[22px] border border-dashed border-amber-400/40 bg-white/50 p-5 text-sm text-[var(--app-muted)]"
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
            class="deck-card p-5 hover:-translate-y-1 hover:border-amber-500/40"
          >
            <RouterLink :to="{ name: 'topic-detail', params: { topicId: topic.topicId } }">
              <div class="flex items-start justify-between gap-3">
                <div class="min-w-0">
                  <h4 class="line-clamp-2 text-lg font-black text-neutral-950">{{ topic.title }}</h4>
                  <p class="mt-1 text-xs text-[var(--app-muted)]">{{ topic.nickname }} · {{ topic.createdAt }}</p>
                </div>
                <span class="deck-status deck-status-neutral">
                  {{ topic.commentCount }} 评论
                </span>
              </div>
              <p class="mt-4 line-clamp-3 text-sm leading-7 text-neutral-700">{{ topic.summary }}</p>
              <div
                v-if="topic.imageUrls.length > 0"
                class="mt-4 grid gap-2 sm:grid-cols-3"
              >
                <img
                  v-for="(imageUrl, index) in topic.imageUrls.slice(0, 3)"
                  :key="`${topic.topicId}-${index}`"
                  :src="imageUrl"
                  alt="话题图片"
                  class="h-24 w-full rounded-[16px] border border-black/10 object-cover"
                >
              </div>
            </RouterLink>

            <div class="mt-4 flex flex-wrap items-center gap-2 border-t border-black/10 pt-4">
              <button
                :class="[
                  'deck-button px-3 py-2 text-xs',
                  topic.likedByCurrentUser ? 'deck-button-primary' : 'deck-button-muted',
                ]"
                :disabled="interactingTopicId === topic.topicId"
                type="button"
                @click="toggleTopicLike(topic)"
              >
                {{ topic.likedByCurrentUser ? '取消点赞' : '点赞' }} {{ topic.likeCount }}
              </button>
              <button
                :class="[
                  'deck-button px-3 py-2 text-xs',
                  topic.favoritedByCurrentUser ? 'deck-button-primary' : 'deck-button-muted',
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

      <section class="deck-panel p-5">
        <div class="flex flex-wrap items-center justify-between gap-3">
          <div>
            <p class="deck-kicker">Hot Reviews</p>
            <h3 class="mt-1 text-2xl font-black text-neutral-950">热门评论榜</h3>
          </div>
          <span class="deck-status deck-status-neutral">审核通过评论</span>
        </div>

        <div
          v-if="hotReviews.length === 0"
          class="mt-5 rounded-[22px] border border-dashed border-amber-400/40 bg-white/50 p-5 text-sm text-[var(--app-muted)]"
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
            class="deck-card p-5"
          >
            <div class="flex items-start justify-between gap-3">
              <div class="min-w-0">
                <p class="truncate text-sm font-black text-neutral-950">{{ review.nickname }}</p>
                <p class="mt-1 truncate text-xs text-[var(--app-muted)]">{{ review.movieTitle ?? `电影 #${review.movieId}` }}</p>
              </div>
              <span class="deck-status deck-status-neutral">
                {{ sentimentText(review.sentimentLabel) }}
              </span>
            </div>
            <p class="mt-4 line-clamp-3 text-sm leading-7 text-neutral-700">{{ review.content }}</p>
            <div class="mt-4 flex flex-wrap items-center gap-3 text-xs text-[var(--app-muted)]">
              <span>{{ review.likeCount }} 赞</span>
              <span v-if="review.score">评分 {{ review.score }}</span>
              <span>{{ review.createdAt }}</span>
            </div>
          </article>
        </div>
      </section>
    </div>
  </section>
</template>
