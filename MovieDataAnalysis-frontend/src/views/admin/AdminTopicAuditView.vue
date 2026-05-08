<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import {
  approveTopic,
  approveTopicComment,
  deleteTopic,
  deleteTopicComment,
  fetchTopicAudits,
  fetchTopicCommentAudits,
  rejectTopic,
  rejectTopicComment,
} from '@/api/admin'
import type { PageResponse, TopicAuditVO, TopicCommentAuditVO } from '@/types/api'

type AuditTab = 'topics' | 'comments'
type AuditAction = 'approve' | 'reject' | 'delete'

const statusOptions = [
  { label: '待审核', value: 'PENDING' },
  { label: '已通过', value: 'APPROVED' },
  { label: '已驳回', value: 'REJECTED' },
  { label: '已删除', value: 'DELETED' },
  { label: '全部', value: '' },
]

const activeTab = ref<AuditTab>('topics')
const auditStatus = ref('PENDING')
const keyword = ref('')
const loading = ref(false)
const actingKey = ref('')
const errorMessage = ref('')
const actionMessage = ref('')
const remarks = ref<Record<string, string>>({})
const topicPage = ref<PageResponse<TopicAuditVO>>(emptyPage())
const commentPage = ref<PageResponse<TopicCommentAuditVO>>(emptyPage())

const currentPage = computed(() => activeTab.value === 'topics' ? topicPage.value : commentPage.value)
const hasPrev = computed(() => currentPage.value.pageNo > 1)
const hasNext = computed(() => currentPage.value.pageNo < currentPage.value.totalPages)

function emptyPage<T>(): PageResponse<T> {
  return {
    pageNo: 1,
    pageSize: 10,
    total: 0,
    totalPages: 0,
    records: [],
  }
}

async function loadAudits(targetPage = 1) {
  loading.value = true
  errorMessage.value = ''
  try {
    const params = {
      auditStatus: auditStatus.value || undefined,
      keyword: keyword.value.trim() || undefined,
      pageNo: targetPage,
      pageSize: currentPage.value.pageSize,
    }
    if (activeTab.value === 'topics') {
      topicPage.value = await fetchTopicAudits(params)
    } else {
      commentPage.value = await fetchTopicCommentAudits(params)
    }
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '话题审核列表加载失败'
  } finally {
    loading.value = false
  }
}

async function submitTopicAction(topic: TopicAuditVO, action: AuditAction) {
  const key = `topic-${topic.topicId}`
  actingKey.value = key
  errorMessage.value = ''
  actionMessage.value = ''
  const payload = { auditRemark: remarks.value[key]?.trim() || undefined }
  try {
    if (action === 'approve') {
      await approveTopic(topic.topicId, payload)
      actionMessage.value = `话题 #${topic.topicId} 已审核通过`
    } else if (action === 'reject') {
      await rejectTopic(topic.topicId, payload)
      actionMessage.value = `话题 #${topic.topicId} 已驳回`
    } else {
      await deleteTopic(topic.topicId, payload)
      actionMessage.value = `话题 #${topic.topicId} 已删除`
    }
    remarks.value[key] = ''
    await loadAudits(topicPage.value.pageNo)
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '话题审核操作失败'
  } finally {
    actingKey.value = ''
  }
}

async function submitCommentAction(comment: TopicCommentAuditVO, action: AuditAction) {
  const key = `comment-${comment.commentId}`
  actingKey.value = key
  errorMessage.value = ''
  actionMessage.value = ''
  const payload = { auditRemark: remarks.value[key]?.trim() || undefined }
  try {
    if (action === 'approve') {
      await approveTopicComment(comment.commentId, payload)
      actionMessage.value = `回复 #${comment.commentId} 已审核通过`
    } else if (action === 'reject') {
      await rejectTopicComment(comment.commentId, payload)
      actionMessage.value = `回复 #${comment.commentId} 已驳回`
    } else {
      await deleteTopicComment(comment.commentId, payload)
      actionMessage.value = `回复 #${comment.commentId} 已删除`
    }
    remarks.value[key] = ''
    await loadAudits(commentPage.value.pageNo)
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '回复审核操作失败'
  } finally {
    actingKey.value = ''
  }
}

function switchTab(tab: AuditTab) {
  if (activeTab.value === tab) {
    return
  }
  activeTab.value = tab
  errorMessage.value = ''
  actionMessage.value = ''
  void loadAudits(1)
}

function statusText(status: string) {
  if (status === 'PENDING') return '待审核'
  if (status === 'APPROVED') return '已通过'
  if (status === 'REJECTED') return '已驳回'
  if (status === 'DELETED') return '已删除'
  return status
}

function statusClass(status: string) {
  if (status === 'APPROVED') return 'deck-status-ok'
  if (status === 'PENDING') return 'deck-status-warn'
  if (status === 'REJECTED') return 'deck-status-neutral'
  if (status === 'DELETED') return 'deck-status-danger'
  return 'deck-status-neutral'
}

onMounted(() => {
  void loadAudits()
})
</script>

<template>
  <section
    class="deck-workspace"
    data-e2e="topic-audit-page"
  >
    <aside class="deck-sidebar p-5">
      <p class="deck-kicker">Topic Audit</p>
      <h2 class="mt-3 deck-heading">话题与回复审核</h2>
      <p class="mt-4 deck-copy">
        话题和回复默认进入待审核，管理员通过后才会进入公开社区列表。
      </p>
      <RouterLink
        class="deck-button deck-button-muted mt-5 w-full"
        to="/admin"
      >
        返回管理首页
      </RouterLink>

      <div class="mt-6 grid grid-cols-2 gap-2">
        <button
          :class="[
            'deck-button px-3 py-2 text-sm',
            activeTab === 'topics' ? 'deck-button-primary' : 'deck-button-muted',
          ]"
          type="button"
          @click="switchTab('topics')"
        >
          话题审核
        </button>
        <button
          :class="[
            'deck-button px-3 py-2 text-sm',
            activeTab === 'comments' ? 'deck-button-primary' : 'deck-button-muted',
          ]"
          type="button"
          @click="switchTab('comments')"
        >
          回复审核
        </button>
      </div>

      <div class="mt-4 space-y-3">
        <select
          v-model="auditStatus"
          class="deck-input"
        >
          <option
            v-for="option in statusOptions"
            :key="option.value || 'ALL'"
            :value="option.value"
          >
            {{ option.label }}
          </option>
        </select>
        <input
          v-model="keyword"
          class="deck-input"
          placeholder="按标题、内容或用户搜索"
          type="search"
          @keyup.enter="loadAudits(1)"
        >
        <button
          class="deck-button deck-button-primary w-full"
          :disabled="loading"
          type="button"
          @click="loadAudits(1)"
        >
          {{ loading ? '加载中...' : '查询' }}
        </button>
      </div>
      <div class="rail-stat mt-6">
        <p class="deck-kicker text-[0.6rem]">Total</p>
        <p class="rail-number mt-2 text-neutral-950">{{ currentPage.total }}</p>
        <p class="mt-1 text-sm text-[var(--app-muted)]">条审核记录</p>
      </div>
    </aside>

    <div class="space-y-4">
      <section class="deck-panel-strong p-5 sm:p-6">
        <p class="deck-kicker">Moderation</p>
        <h3 class="mt-2 text-3xl font-black text-neutral-950">内容审核队列</h3>
        <p class="mt-3 deck-copy">侧栏切换话题/回复，主区保持同一审核节奏。</p>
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

    <div
      v-if="loading"
      class="rounded-[28px] border border-[var(--app-border)] bg-white/75 p-8 text-sm text-[var(--app-muted)]"
    >
      正在加载审核列表...
    </div>

    <div
      v-else-if="activeTab === 'topics' && topicPage.records.length === 0"
      class="rounded-[28px] border border-dashed border-amber-300 bg-amber-50/70 p-8 text-sm text-amber-900"
      data-e2e="topic-audit-empty"
    >
      当前筛选条件下没有话题。
    </div>

    <div
      v-else-if="activeTab === 'comments' && commentPage.records.length === 0"
      class="rounded-[28px] border border-dashed border-amber-300 bg-amber-50/70 p-8 text-sm text-amber-900"
      data-e2e="topic-comment-audit-empty"
    >
      当前筛选条件下没有回复。
    </div>

    <div
      v-else-if="activeTab === 'topics'"
      class="space-y-4"
      data-e2e="topic-audit-list"
    >
      <article
        v-for="topic in topicPage.records"
        :key="topic.topicId"
        class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5 shadow-[0_16px_50px_rgba(120,53,15,0.06)]"
      >
        <div class="flex flex-col gap-4 xl:flex-row xl:items-start xl:justify-between">
          <div class="min-w-0 flex-1">
            <div class="flex flex-wrap items-center gap-2">
              <span :class="['deck-status', statusClass(topic.auditStatus)]">
                {{ statusText(topic.auditStatus) }}
              </span>
              <span class="deck-status deck-status-neutral">
                {{ topic.status }}
              </span>
              <span class="text-xs text-[var(--app-muted)]">#{{ topic.topicId }}</span>
            </div>
            <h3 class="mt-3 text-xl font-semibold text-slate-950">{{ topic.title }}</h3>
            <p class="mt-1 text-sm text-[var(--app-muted)]">
              {{ topic.nickname || topic.username || `用户 ${topic.userId}` }} · {{ topic.createdAt }}
            </p>
            <p class="mt-4 whitespace-pre-line text-sm leading-7 text-slate-700">{{ topic.content }}</p>
            <div
              v-if="topic.imageUrls.length > 0"
              class="mt-4 grid gap-3 sm:grid-cols-3"
            >
              <img
                v-for="(imageUrl, index) in topic.imageUrls"
                :key="`${topic.topicId}-${index}`"
                :src="imageUrl"
                alt="话题审核图片"
                class="h-28 w-full rounded-[18px] border border-black/10 object-cover"
              >
            </div>
            <div class="mt-4 flex flex-wrap gap-2 text-xs text-[var(--app-muted)]">
              <span>{{ topic.likeCount }} 赞</span>
              <span>{{ topic.commentCount }} 回复</span>
              <span>{{ topic.favoriteCount }} 收藏</span>
              <span>更新 {{ topic.updatedAt }}</span>
            </div>
          </div>

          <div class="w-full shrink-0 xl:w-80">
            <textarea
              v-model="remarks[`topic-${topic.topicId}`]"
              class="deck-input min-h-24"
              maxlength="500"
              placeholder="审核备注，可选"
            ></textarea>
            <div class="mt-3 grid grid-cols-3 gap-2">
              <button
                class="deck-button deck-button-success px-3 py-2 text-sm"
                :disabled="actingKey === `topic-${topic.topicId}` || topic.auditStatus === 'APPROVED'"
                type="button"
                @click="submitTopicAction(topic, 'approve')"
              >
                通过
              </button>
              <button
                class="deck-button deck-button-warning px-3 py-2 text-sm"
                :disabled="actingKey === `topic-${topic.topicId}` || topic.auditStatus === 'REJECTED'"
                type="button"
                @click="submitTopicAction(topic, 'reject')"
              >
                驳回
              </button>
              <button
                class="deck-button deck-button-danger px-3 py-2 text-sm"
                :disabled="actingKey === `topic-${topic.topicId}` || topic.auditStatus === 'DELETED'"
                type="button"
                @click="submitTopicAction(topic, 'delete')"
              >
                删除
              </button>
            </div>
          </div>
        </div>
      </article>
    </div>

    <div
      v-else
      class="space-y-4"
      data-e2e="topic-comment-audit-list"
    >
      <article
        v-for="comment in commentPage.records"
        :key="comment.commentId"
        class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5 shadow-[0_16px_50px_rgba(120,53,15,0.06)]"
      >
        <div class="flex flex-col gap-4 xl:flex-row xl:items-start xl:justify-between">
          <div class="min-w-0 flex-1">
            <div class="flex flex-wrap items-center gap-2">
              <span :class="['deck-status', statusClass(comment.auditStatus)]">
                {{ statusText(comment.auditStatus) }}
              </span>
              <span class="text-xs text-[var(--app-muted)]">#{{ comment.commentId }}</span>
            </div>
            <h3 class="mt-3 text-xl font-semibold text-slate-950">{{ comment.topicTitle }}</h3>
            <p class="mt-1 text-sm text-[var(--app-muted)]">
              {{ comment.nickname || comment.username || `用户 ${comment.userId}` }} · {{ comment.createdAt }}
            </p>
            <p class="mt-4 whitespace-pre-line text-sm leading-7 text-slate-700">{{ comment.content }}</p>
            <div
              v-if="comment.imageUrls.length > 0"
              class="mt-4 grid gap-3 sm:grid-cols-3"
            >
              <img
                v-for="(imageUrl, index) in comment.imageUrls"
                :key="`${comment.commentId}-${index}`"
                :src="imageUrl"
                alt="回复审核图片"
                class="h-28 w-full rounded-[18px] border border-black/10 object-cover"
              >
            </div>
            <div class="mt-4 flex flex-wrap gap-2 text-xs text-[var(--app-muted)]">
              <span>话题 ID {{ comment.topicId }}</span>
              <span v-if="comment.parentCommentId">父回复 {{ comment.parentCommentId }}</span>
              <span>{{ comment.likeCount }} 赞</span>
              <span>更新 {{ comment.updatedAt }}</span>
            </div>
          </div>

          <div class="w-full shrink-0 xl:w-80">
            <textarea
              v-model="remarks[`comment-${comment.commentId}`]"
              class="deck-input min-h-24"
              maxlength="500"
              placeholder="审核备注，可选"
            ></textarea>
            <div class="mt-3 grid grid-cols-3 gap-2">
              <button
                class="deck-button deck-button-success px-3 py-2 text-sm"
                :disabled="actingKey === `comment-${comment.commentId}` || comment.auditStatus === 'APPROVED'"
                type="button"
                @click="submitCommentAction(comment, 'approve')"
              >
                通过
              </button>
              <button
                class="deck-button deck-button-warning px-3 py-2 text-sm"
                :disabled="actingKey === `comment-${comment.commentId}` || comment.auditStatus === 'REJECTED'"
                type="button"
                @click="submitCommentAction(comment, 'reject')"
              >
                驳回
              </button>
              <button
                class="deck-button deck-button-danger px-3 py-2 text-sm"
                :disabled="actingKey === `comment-${comment.commentId}` || comment.auditStatus === 'DELETED'"
                type="button"
                @click="submitCommentAction(comment, 'delete')"
              >
                删除
              </button>
            </div>
          </div>
        </div>
      </article>
    </div>

    <div class="flex flex-wrap items-center justify-between gap-3 rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-4 text-sm text-[var(--app-muted)]">
      <span>第 {{ currentPage.pageNo }} / {{ currentPage.totalPages || 1 }} 页，共 {{ currentPage.total }} 条</span>
      <div class="flex gap-2">
        <button
          class="rounded-2xl border border-[var(--app-border)] bg-white/80 px-4 py-2 font-semibold text-slate-700 transition hover:bg-white disabled:cursor-not-allowed disabled:opacity-50"
          :disabled="!hasPrev || loading"
          type="button"
          @click="loadAudits(currentPage.pageNo - 1)"
        >
          上一页
        </button>
        <button
          class="rounded-2xl border border-[var(--app-border)] bg-white/80 px-4 py-2 font-semibold text-slate-700 transition hover:bg-white disabled:cursor-not-allowed disabled:opacity-50"
          :disabled="!hasNext || loading"
          type="button"
          @click="loadAudits(currentPage.pageNo + 1)"
        >
          下一页
        </button>
      </div>
    </div>
    </div>
  </section>
</template>
