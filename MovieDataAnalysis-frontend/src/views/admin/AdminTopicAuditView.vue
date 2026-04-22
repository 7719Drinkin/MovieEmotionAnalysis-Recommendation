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
  if (status === 'APPROVED') return 'bg-emerald-100 text-emerald-800'
  if (status === 'PENDING') return 'bg-blue-100 text-blue-800'
  if (status === 'REJECTED') return 'bg-orange-100 text-orange-800'
  if (status === 'DELETED') return 'bg-red-100 text-red-800'
  return 'bg-slate-100 text-slate-700'
}

onMounted(() => {
  void loadAudits()
})
</script>

<template>
  <section
    class="space-y-5"
    data-e2e="topic-audit-page"
  >
    <div class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface-strong)] p-6 shadow-[0_18px_60px_rgba(120,53,15,0.08)]">
      <div class="flex flex-col gap-4 lg:flex-row lg:items-end lg:justify-between">
        <div>
          <p class="text-sm font-medium uppercase tracking-[0.28em] text-[var(--app-muted)]">Topic Audit</p>
          <h2 class="mt-3 text-3xl font-semibold text-slate-900">话题与回复审核管理</h2>
          <p class="mt-4 max-w-2xl text-sm leading-7 text-[var(--app-muted)]">
            用户发布的话题和回复默认进入待审核状态，管理员通过后才会进入公开社区列表。
          </p>
        </div>
        <RouterLink
          class="rounded-2xl border border-[var(--app-border)] bg-white/80 px-4 py-3 text-sm font-semibold text-slate-700 transition hover:bg-white"
          to="/admin"
        >
          返回管理首页
        </RouterLink>
      </div>
    </div>

    <div class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5">
      <div class="flex flex-wrap gap-2">
        <button
          :class="[
            'rounded-2xl px-4 py-2 text-sm font-semibold transition',
            activeTab === 'topics' ? 'bg-slate-950 text-white' : 'bg-white/80 text-slate-700 hover:bg-white',
          ]"
          type="button"
          @click="switchTab('topics')"
        >
          话题审核
        </button>
        <button
          :class="[
            'rounded-2xl px-4 py-2 text-sm font-semibold transition',
            activeTab === 'comments' ? 'bg-slate-950 text-white' : 'bg-white/80 text-slate-700 hover:bg-white',
          ]"
          type="button"
          @click="switchTab('comments')"
        >
          回复审核
        </button>
      </div>

      <div class="mt-4 grid gap-3 md:grid-cols-[180px_1fr_auto]">
        <select
          v-model="auditStatus"
          class="rounded-2xl border border-[var(--app-border)] bg-white/80 px-4 py-3 text-sm text-slate-800 outline-none focus:border-amber-400"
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
          class="rounded-2xl border border-[var(--app-border)] bg-white/80 px-4 py-3 text-sm text-slate-800 outline-none focus:border-amber-400"
          placeholder="按标题、内容或用户搜索"
          type="search"
          @keyup.enter="loadAudits(1)"
        >
        <button
          class="rounded-2xl bg-[var(--app-accent-strong)] px-5 py-3 text-sm font-semibold text-white transition hover:bg-[var(--app-accent)] disabled:cursor-not-allowed disabled:opacity-50"
          :disabled="loading"
          type="button"
          @click="loadAudits(1)"
        >
          {{ loading ? '加载中...' : '查询' }}
        </button>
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
              <span :class="['rounded-full px-3 py-1 text-xs font-semibold', statusClass(topic.auditStatus)]">
                {{ statusText(topic.auditStatus) }}
              </span>
              <span class="rounded-full bg-slate-100 px-3 py-1 text-xs font-semibold text-slate-700">
                {{ topic.status }}
              </span>
              <span class="text-xs text-[var(--app-muted)]">#{{ topic.topicId }}</span>
            </div>
            <h3 class="mt-3 text-xl font-semibold text-slate-950">{{ topic.title }}</h3>
            <p class="mt-1 text-sm text-[var(--app-muted)]">
              {{ topic.nickname || topic.username || `用户 ${topic.userId}` }} · {{ topic.createdAt }}
            </p>
            <p class="mt-4 whitespace-pre-line text-sm leading-7 text-slate-700">{{ topic.content }}</p>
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
              class="min-h-24 w-full rounded-2xl border border-[var(--app-border)] bg-white/80 px-4 py-3 text-sm text-slate-800 outline-none focus:border-amber-400"
              maxlength="500"
              placeholder="审核备注，可选"
            ></textarea>
            <div class="mt-3 grid grid-cols-3 gap-2">
              <button
                class="rounded-2xl bg-emerald-600 px-3 py-2 text-sm font-semibold text-white transition hover:bg-emerald-700 disabled:cursor-not-allowed disabled:opacity-50"
                :disabled="actingKey === `topic-${topic.topicId}` || topic.auditStatus === 'APPROVED'"
                type="button"
                @click="submitTopicAction(topic, 'approve')"
              >
                通过
              </button>
              <button
                class="rounded-2xl bg-orange-500 px-3 py-2 text-sm font-semibold text-white transition hover:bg-orange-600 disabled:cursor-not-allowed disabled:opacity-50"
                :disabled="actingKey === `topic-${topic.topicId}` || topic.auditStatus === 'REJECTED'"
                type="button"
                @click="submitTopicAction(topic, 'reject')"
              >
                驳回
              </button>
              <button
                class="rounded-2xl bg-red-600 px-3 py-2 text-sm font-semibold text-white transition hover:bg-red-700 disabled:cursor-not-allowed disabled:opacity-50"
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
              <span :class="['rounded-full px-3 py-1 text-xs font-semibold', statusClass(comment.auditStatus)]">
                {{ statusText(comment.auditStatus) }}
              </span>
              <span class="text-xs text-[var(--app-muted)]">#{{ comment.commentId }}</span>
            </div>
            <h3 class="mt-3 text-xl font-semibold text-slate-950">{{ comment.topicTitle }}</h3>
            <p class="mt-1 text-sm text-[var(--app-muted)]">
              {{ comment.nickname || comment.username || `用户 ${comment.userId}` }} · {{ comment.createdAt }}
            </p>
            <p class="mt-4 whitespace-pre-line text-sm leading-7 text-slate-700">{{ comment.content }}</p>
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
              class="min-h-24 w-full rounded-2xl border border-[var(--app-border)] bg-white/80 px-4 py-3 text-sm text-slate-800 outline-none focus:border-amber-400"
              maxlength="500"
              placeholder="审核备注，可选"
            ></textarea>
            <div class="mt-3 grid grid-cols-3 gap-2">
              <button
                class="rounded-2xl bg-emerald-600 px-3 py-2 text-sm font-semibold text-white transition hover:bg-emerald-700 disabled:cursor-not-allowed disabled:opacity-50"
                :disabled="actingKey === `comment-${comment.commentId}` || comment.auditStatus === 'APPROVED'"
                type="button"
                @click="submitCommentAction(comment, 'approve')"
              >
                通过
              </button>
              <button
                class="rounded-2xl bg-orange-500 px-3 py-2 text-sm font-semibold text-white transition hover:bg-orange-600 disabled:cursor-not-allowed disabled:opacity-50"
                :disabled="actingKey === `comment-${comment.commentId}` || comment.auditStatus === 'REJECTED'"
                type="button"
                @click="submitCommentAction(comment, 'reject')"
              >
                驳回
              </button>
              <button
                class="rounded-2xl bg-red-600 px-3 py-2 text-sm font-semibold text-white transition hover:bg-red-700 disabled:cursor-not-allowed disabled:opacity-50"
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
  </section>
</template>
