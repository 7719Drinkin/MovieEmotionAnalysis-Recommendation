<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  createTopicComment,
  favoriteTopic,
  fetchTopicComments,
  fetchTopicDetail,
  likeTopicComment,
  likeTopic,
  unfavoriteTopic,
  unlikeTopicComment,
  unlikeTopic,
} from '@/api/community'
import { uploadImage } from '@/api/file'
import { useAuthStore } from '@/stores/auth'
import type { TopicCommentVO, TopicDetailVO } from '@/types/api'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const topic = ref<TopicDetailVO | null>(null)
const comments = ref<TopicCommentVO[]>([])
const loading = ref(false)
const submittingComment = ref(false)
const interactingTopic = ref(false)
const actingCommentId = ref<string | null>(null)
const uploadingCommentImages = ref(false)
const errorMessage = ref('')
const actionMessage = ref('')
const commentContent = ref('')
const commentImageUrls = ref<string[]>([])
const commentImageInput = ref<HTMLInputElement | null>(null)

const topicId = computed(() => String(route.params.topicId ?? ''))

async function loadTopic() {
  if (!/^\d+$/.test(topicId.value)) {
    errorMessage.value = '话题 ID 不合法'
    return
  }

  loading.value = true
  errorMessage.value = ''
  try {
    await authStore.ensureLoaded()
    const [detail, commentPage] = await Promise.all([
      fetchTopicDetail(topicId.value),
      fetchTopicComments(topicId.value, { pageNo: 1, pageSize: 50 }),
    ])
    topic.value = detail
    comments.value = commentPage.records
  } catch (error) {
    topic.value = null
    comments.value = []
    errorMessage.value = error instanceof Error ? error.message : '话题详情加载失败'
  } finally {
    loading.value = false
  }
}

async function refreshComments() {
  if (!/^\d+$/.test(topicId.value)) {
    return
  }
  const commentPage = await fetchTopicComments(topicId.value, { pageNo: 1, pageSize: 50 })
  comments.value = commentPage.records
}

async function submitComment() {
  if (!await requireSignedIn()) {
    return
  }
  if (!topic.value) {
    return
  }
  if (!commentContent.value.trim()) {
    errorMessage.value = '评论内容不能为空'
    return
  }
  submittingComment.value = true
  errorMessage.value = ''
  actionMessage.value = ''
  try {
    await createTopicComment(topic.value.topicId, {
      content: commentContent.value.trim(),
      imageUrls: commentImageUrls.value,
    })
    commentContent.value = ''
    commentImageUrls.value = []
    actionMessage.value = '评论已提交，管理员审核通过后会公开展示。'
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '评论提交失败'
  } finally {
    submittingComment.value = false
  }
}

async function toggleLike() {
  if (!topic.value || !await requireSignedIn()) {
    return
  }
  interactingTopic.value = true
  errorMessage.value = ''
  try {
    if (topic.value.likedByCurrentUser) {
      await unlikeTopic(topic.value.topicId)
      topic.value = {
        ...topic.value,
        likedByCurrentUser: false,
        likeCount: Math.max(0, topic.value.likeCount - 1),
      }
    } else {
      await likeTopic(topic.value.topicId)
      topic.value = {
        ...topic.value,
        likedByCurrentUser: true,
        likeCount: topic.value.likeCount + 1,
      }
    }
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '点赞操作失败'
  } finally {
    interactingTopic.value = false
  }
}

async function toggleFavorite() {
  if (!topic.value || !await requireSignedIn()) {
    return
  }
  interactingTopic.value = true
  errorMessage.value = ''
  try {
    if (topic.value.favoritedByCurrentUser) {
      await unfavoriteTopic(topic.value.topicId)
      topic.value = {
        ...topic.value,
        favoritedByCurrentUser: false,
        favoriteCount: Math.max(0, topic.value.favoriteCount - 1),
      }
    } else {
      await favoriteTopic(topic.value.topicId)
      topic.value = {
        ...topic.value,
        favoritedByCurrentUser: true,
        favoriteCount: topic.value.favoriteCount + 1,
      }
    }
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '收藏操作失败'
  } finally {
    interactingTopic.value = false
  }
}

function triggerCommentImageUpload() {
  commentImageInput.value?.click()
}

function removeCommentImage(index: number) {
  commentImageUrls.value.splice(index, 1)
}

async function handleCommentImageSelection(event: Event) {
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
  uploadingCommentImages.value = true
  errorMessage.value = ''
  actionMessage.value = ''
  try {
    const uploads = await Promise.all(files.map((file) => uploadImage(file)))
    commentImageUrls.value = Array.from(
      new Set([...commentImageUrls.value, ...uploads.map((item) => item.fileUrl)]),
    ).slice(0, 9)
    actionMessage.value = `已上传 ${uploads.length} 张回复图片`
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '回复图片上传失败'
  } finally {
    uploadingCommentImages.value = false
    if (input) {
      input.value = ''
    }
  }
}

async function toggleCommentLike(comment: TopicCommentVO) {
  if (!topic.value || !await requireSignedIn()) {
    return
  }
  actingCommentId.value = String(comment.commentId)
  errorMessage.value = ''
  try {
    if (comment.likedByCurrentUser) {
      await unlikeTopicComment(topic.value.topicId, comment.commentId)
      comment.likedByCurrentUser = false
      comment.likeCount = Math.max(0, comment.likeCount - 1)
    } else {
      await likeTopicComment(topic.value.topicId, comment.commentId)
      comment.likedByCurrentUser = true
      comment.likeCount += 1
    }
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '回复点赞操作失败'
  } finally {
    actingCommentId.value = null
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

watch(() => route.params.topicId, () => {
  void loadTopic()
}, {
  immediate: true,
})
</script>

<template>
  <section class="space-y-5">
    <RouterLink
      class="inline-flex rounded-full border border-[var(--app-border)] bg-white/80 px-4 py-2 text-sm font-semibold text-slate-700 transition hover:bg-white"
      to="/community"
    >
      返回社区
    </RouterLink>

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
      v-if="loading"
      class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-8 text-center text-sm text-[var(--app-muted)]"
    >
      正在加载话题详情...
    </div>

    <article
      v-else-if="topic"
      class="rounded-[32px] border border-[var(--app-border)] bg-[var(--app-surface-strong)] p-6 lg:p-8"
    >
      <div class="flex flex-col gap-5 lg:flex-row lg:items-start lg:justify-between">
        <div class="max-w-4xl">
          <p class="text-xs uppercase tracking-[0.28em] text-[var(--app-muted)]">Topic</p>
          <h2 class="mt-3 text-3xl font-semibold text-slate-950">{{ topic.title }}</h2>
          <p class="mt-3 text-sm text-[var(--app-muted)]">
            {{ topic.nickname }} · {{ topic.createdAt }}
          </p>
        </div>
        <div class="flex flex-wrap gap-2">
          <button
            :class="[
              'rounded-full px-4 py-2 text-sm font-semibold transition disabled:cursor-not-allowed disabled:opacity-50',
              topic.likedByCurrentUser ? 'bg-slate-950 text-white' : 'bg-amber-100 text-amber-900 hover:bg-amber-200',
            ]"
            :disabled="interactingTopic"
            type="button"
            @click="toggleLike"
          >
            {{ topic.likedByCurrentUser ? '取消点赞' : '点赞' }} {{ topic.likeCount }}
          </button>
          <button
            :class="[
              'rounded-full px-4 py-2 text-sm font-semibold transition disabled:cursor-not-allowed disabled:opacity-50',
              topic.favoritedByCurrentUser ? 'bg-slate-950 text-white' : 'bg-slate-100 text-slate-700 hover:bg-slate-200',
            ]"
            :disabled="interactingTopic"
            type="button"
            @click="toggleFavorite"
          >
            {{ topic.favoritedByCurrentUser ? '取消收藏' : '收藏' }} {{ topic.favoriteCount }}
          </button>
        </div>
      </div>

      <p class="mt-7 whitespace-pre-wrap text-base leading-8 text-slate-700">{{ topic.content }}</p>

      <div
        v-if="topic.imageUrls.length > 0"
        class="mt-6 grid gap-3 md:grid-cols-3"
      >
        <img
          v-for="(imageUrl, index) in topic.imageUrls"
          :key="`${topic.topicId}-${index}`"
          :src="imageUrl"
          alt="话题图片"
          class="h-44 w-full rounded-[22px] border border-black/10 object-cover"
        >
      </div>

      <div class="mt-7 flex flex-wrap gap-3 text-sm text-[var(--app-muted)]">
        <span class="rounded-full bg-white/80 px-3 py-1">{{ topic.commentCount }} 条评论</span>
        <span class="rounded-full bg-white/80 px-3 py-1">更新于 {{ topic.updatedAt }}</span>
      </div>
    </article>

    <section
      v-if="topic"
      class="grid gap-5 xl:grid-cols-[0.85fr_1.15fr]"
    >
      <article class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
        <p class="text-xs uppercase tracking-[0.24em] text-[var(--app-muted)]">Reply</p>
        <h3 class="mt-1 text-xl font-semibold text-slate-900">发表评论</h3>
        <p class="mt-3 text-sm leading-7 text-[var(--app-muted)]">
          评论同样进入管理员审核队列，审核通过后才会公开展示并计入话题评论数。
        </p>
        <RouterLink
          v-if="!authStore.isAuthenticated"
          class="mt-4 inline-flex rounded-full bg-slate-950 px-4 py-2 text-sm font-semibold text-white transition hover:bg-slate-800"
          :to="{ name: 'login', query: { redirect: route.fullPath } }"
        >
          登录后评论
        </RouterLink>
        <input
          ref="commentImageInput"
          accept="image/*"
          class="hidden"
          multiple
          type="file"
          @change="handleCommentImageSelection"
        >
        <textarea
          v-model="commentContent"
          class="mt-5 min-h-36 w-full resize-y rounded-2xl border border-[var(--app-border)] bg-white px-4 py-3 text-sm leading-7 outline-none transition focus:border-amber-400"
          maxlength="1000"
          placeholder="写下你的回复..."
        ></textarea>
        <div class="mt-3 rounded-[20px] border border-dashed border-[var(--app-border)] bg-white/70 p-3">
          <div class="flex flex-wrap items-center justify-between gap-3">
            <div>
              <p class="text-sm font-semibold text-slate-950">回复配图</p>
              <p class="text-xs text-[var(--app-muted)]">最多 9 张，审核通过后随回复一起展示。</p>
            </div>
            <button
              class="deck-button deck-button-muted px-3 py-2 text-xs"
              :disabled="uploadingCommentImages || !authStore.isAuthenticated || commentImageUrls.length >= 9"
              type="button"
              @click="triggerCommentImageUpload"
            >
              {{ uploadingCommentImages ? '上传中...' : '上传图片' }}
            </button>
          </div>

          <div
            v-if="commentImageUrls.length > 0"
            class="mt-3 grid gap-3 sm:grid-cols-3"
          >
            <div
              v-for="(imageUrl, index) in commentImageUrls"
              :key="`${imageUrl}-${index}`"
              class="overflow-hidden rounded-[18px] border border-black/10 bg-neutral-950/5"
            >
              <img
                :src="imageUrl"
                alt="回复图片预览"
                class="h-24 w-full object-cover"
              >
              <button
                class="deck-button deck-button-muted w-full rounded-none border-0 px-3 py-2 text-xs"
                type="button"
                @click="removeCommentImage(index)"
              >
                移除
              </button>
            </div>
          </div>
        </div>
        <button
          class="mt-3 w-full rounded-2xl bg-[var(--app-accent-strong)] px-4 py-3 text-sm font-semibold text-white transition hover:bg-[var(--app-accent)] disabled:cursor-not-allowed disabled:opacity-50"
          :disabled="submittingComment || uploadingCommentImages || !authStore.isAuthenticated"
          type="button"
          @click="submitComment"
        >
          {{ submittingComment ? '提交中...' : '提交审核' }}
        </button>
      </article>

      <article class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
        <div class="flex items-center justify-between gap-3">
          <div>
            <p class="text-xs uppercase tracking-[0.24em] text-[var(--app-muted)]">Comments</p>
            <h3 class="mt-1 text-xl font-semibold text-slate-900">公开评论</h3>
          </div>
          <button
            class="rounded-2xl border border-[var(--app-border)] bg-white/80 px-4 py-2 text-sm font-semibold text-slate-700 transition hover:bg-white"
            type="button"
            @click="refreshComments"
          >
            刷新
          </button>
        </div>

        <div
          v-if="comments.length === 0"
          class="mt-5 rounded-2xl border border-dashed border-amber-300 bg-amber-50/70 p-5 text-sm text-amber-900"
        >
          暂无公开评论。
        </div>

        <div
          v-else
          class="mt-5 space-y-3"
        >
          <section
            v-for="comment in comments"
            :key="comment.commentId"
            class="rounded-[22px] border border-[var(--app-border)] bg-white/80 p-4"
          >
            <div class="flex flex-wrap items-center justify-between gap-3">
              <p class="font-semibold text-slate-950">{{ comment.nickname }}</p>
              <div class="flex flex-wrap items-center gap-2">
                <span class="text-xs text-[var(--app-muted)]">{{ comment.createdAt }}</span>
                <button
                  :class="[
                    'deck-button px-3 py-2 text-xs',
                    comment.likedByCurrentUser ? 'deck-button-primary' : 'deck-button-muted',
                  ]"
                  :disabled="actingCommentId === String(comment.commentId)"
                  type="button"
                  @click="toggleCommentLike(comment)"
                >
                  {{ comment.likedByCurrentUser ? '取消点赞' : '点赞' }} {{ comment.likeCount }}
                </button>
              </div>
            </div>
            <p class="mt-3 whitespace-pre-wrap text-sm leading-7 text-slate-700">{{ comment.content }}</p>
            <div
              v-if="comment.imageUrls.length > 0"
              class="mt-3 grid gap-3 sm:grid-cols-3"
            >
              <img
                v-for="(imageUrl, index) in comment.imageUrls"
                :key="`${comment.commentId}-${index}`"
                :src="imageUrl"
                alt="回复图片"
                class="h-28 w-full rounded-[18px] border border-black/10 object-cover"
              >
            </div>
            <p
              v-if="comment.parentCommentId"
              class="mt-3 text-xs text-[var(--app-muted)]"
            >
              回复自 #{{ comment.parentCommentId }}
            </p>
          </section>
        </div>
      </article>
    </section>
  </section>
</template>
