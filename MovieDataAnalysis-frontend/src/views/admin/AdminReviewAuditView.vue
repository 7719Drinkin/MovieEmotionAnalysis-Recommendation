<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { approveReview, deleteReview, fetchReviewAudits, rejectReview } from '@/api/admin'
import type { PageResponse, ReviewAuditVO } from '@/types/api'

const statusOptions = [
  { label: '待审核', value: 'PENDING' },
  { label: '已通过', value: 'APPROVED' },
  { label: '已驳回', value: 'REJECTED' },
  { label: '已删除', value: 'DELETED' },
  { label: '全部', value: '' },
]

const page = ref<PageResponse<ReviewAuditVO>>({
  pageNo: 1,
  pageSize: 10,
  total: 0,
  totalPages: 0,
  records: [],
})
const auditStatus = ref('PENDING')
const keyword = ref('')
const loading = ref(false)
const actionReviewId = ref<number | null>(null)
const errorMessage = ref('')
const actionMessage = ref('')
const remarks = ref<Record<number, string>>({})

const hasPrev = computed(() => page.value.pageNo > 1)
const hasNext = computed(() => page.value.pageNo < page.value.totalPages)

async function loadReviews(targetPage = 1) {
  loading.value = true
  errorMessage.value = ''
  try {
    page.value = await fetchReviewAudits({
      auditStatus: auditStatus.value || undefined,
      keyword: keyword.value.trim() || undefined,
      pageNo: targetPage,
      pageSize: page.value.pageSize,
    })
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '评论审核列表加载失败'
  } finally {
    loading.value = false
  }
}

async function submitAction(review: ReviewAuditVO, action: 'approve' | 'reject' | 'delete') {
  actionReviewId.value = review.reviewId
  errorMessage.value = ''
  actionMessage.value = ''
  const payload = { auditRemark: remarks.value[review.reviewId]?.trim() || undefined }
  try {
    if (action === 'approve') {
      await approveReview(review.reviewId, payload)
      actionMessage.value = `评论 #${review.reviewId} 已审核通过`
    } else if (action === 'reject') {
      await rejectReview(review.reviewId, payload)
      actionMessage.value = `评论 #${review.reviewId} 已驳回`
    } else {
      await deleteReview(review.reviewId, payload)
      actionMessage.value = `评论 #${review.reviewId} 已删除`
    }
    remarks.value[review.reviewId] = ''
    await loadReviews(page.value.pageNo)
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '审核操作失败'
  } finally {
    actionReviewId.value = null
  }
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

function sentimentText(label?: string | null) {
  if (label === 'POSITIVE') return '正向'
  if (label === 'NEGATIVE') return '负向'
  if (label === 'NEUTRAL') return '中性'
  return '未分析'
}

onMounted(() => {
  void loadReviews()
})
</script>

<template>
  <section
    class="deck-workspace"
    data-e2e="review-audit-page"
  >
    <aside class="deck-sidebar p-5">
      <p class="deck-kicker">Review Audit</p>
      <h2 class="mt-3 deck-heading">评论审核管理</h2>
      <p class="mt-4 deck-copy">
        新评论默认进入待审核，通过后才会出现在电影详情、热门评论和情感分析样本中。
      </p>
      <RouterLink
        class="deck-button deck-button-muted mt-5 w-full"
        to="/admin"
      >
        返回管理首页
      </RouterLink>

      <div class="mt-6 space-y-3">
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
          placeholder="按电影、用户或评论内容搜索"
          type="search"
          @keyup.enter="loadReviews(1)"
        >
        <button
          class="deck-button deck-button-primary w-full"
          :disabled="loading"
          type="button"
          @click="loadReviews(1)"
        >
          {{ loading ? '加载中...' : '查询' }}
        </button>
      </div>
      <div class="rail-stat mt-6">
        <p class="deck-kicker text-[0.6rem]">Total</p>
        <p class="rail-number mt-2 text-neutral-950">{{ page.total }}</p>
        <p class="mt-1 text-sm text-[var(--app-muted)]">条评论</p>
      </div>
    </aside>

    <div class="space-y-4">
      <section class="deck-panel-strong p-5 sm:p-6">
        <p class="deck-kicker">Queue</p>
        <h3 class="mt-2 text-3xl font-black text-neutral-950">待处理评论队列</h3>
        <p class="mt-3 deck-copy">保持审核动作集中在列表右侧，备注、通过、驳回和删除不会打断阅读。</p>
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
      正在加载评论审核列表...
    </div>

    <div
      v-else-if="page.records.length === 0"
      class="rounded-[28px] border border-dashed border-amber-300 bg-amber-50/70 p-8 text-sm text-amber-900"
      data-e2e="review-audit-empty"
    >
      当前筛选条件下没有评论。
    </div>

    <div
      v-else
      class="space-y-4"
      data-e2e="review-audit-list"
    >
      <article
        v-for="review in page.records"
        :key="review.reviewId"
        class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5 shadow-[0_16px_50px_rgba(120,53,15,0.06)]"
      >
        <div class="flex flex-col gap-4 xl:flex-row xl:items-start xl:justify-between">
          <div class="min-w-0 flex-1">
            <div class="flex flex-wrap items-center gap-2">
              <span :class="['deck-status', statusClass(review.auditStatus)]">
                {{ statusText(review.auditStatus) }}
              </span>
              <span class="deck-status deck-status-neutral">
                {{ sentimentText(review.sentimentLabel) }}
              </span>
              <span class="text-xs text-[var(--app-muted)]">#{{ review.reviewId }}</span>
            </div>
            <h3 class="mt-3 text-xl font-semibold text-slate-950">{{ review.movieTitle }}</h3>
            <p class="mt-1 text-sm text-[var(--app-muted)]">
              {{ review.nickname || review.username || `用户 ${review.userId}` }} · {{ review.createdAt }}
            </p>
            <p class="mt-4 whitespace-pre-line text-sm leading-7 text-slate-700">{{ review.content }}</p>
            <div class="mt-4 flex flex-wrap gap-2 text-xs text-[var(--app-muted)]">
              <span v-if="review.score">评分 {{ review.score }}</span>
              <span>{{ review.likeCount }} 赞</span>
              <span>电影 ID {{ review.movieId }}</span>
              <span>更新时间 {{ review.updatedAt }}</span>
            </div>
          </div>

          <div class="w-full shrink-0 xl:w-80">
            <textarea
              v-model="remarks[review.reviewId]"
              class="deck-input min-h-24"
              maxlength="500"
              placeholder="审核备注，可选"
            ></textarea>
            <div class="mt-3 grid grid-cols-3 gap-2">
              <button
                class="deck-button deck-button-success px-3 py-2 text-sm"
                :disabled="actionReviewId === review.reviewId || review.auditStatus === 'APPROVED'"
                type="button"
                @click="submitAction(review, 'approve')"
              >
                通过
              </button>
              <button
                class="deck-button deck-button-warning px-3 py-2 text-sm"
                :disabled="actionReviewId === review.reviewId || review.auditStatus === 'REJECTED'"
                type="button"
                @click="submitAction(review, 'reject')"
              >
                驳回
              </button>
              <button
                class="deck-button deck-button-danger px-3 py-2 text-sm"
                :disabled="actionReviewId === review.reviewId || review.auditStatus === 'DELETED'"
                type="button"
                @click="submitAction(review, 'delete')"
              >
                删除
              </button>
            </div>
          </div>
        </div>
      </article>
    </div>

    <div class="flex flex-wrap items-center justify-between gap-3 rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface)] p-4 text-sm text-[var(--app-muted)]">
      <span>第 {{ page.pageNo }} / {{ page.totalPages || 1 }} 页，共 {{ page.total }} 条</span>
      <div class="flex gap-2">
        <button
          class="rounded-2xl border border-[var(--app-border)] bg-white/80 px-4 py-2 font-semibold text-slate-700 transition hover:bg-white disabled:cursor-not-allowed disabled:opacity-50"
          :disabled="!hasPrev || loading"
          type="button"
          @click="loadReviews(page.pageNo - 1)"
        >
          上一页
        </button>
        <button
          class="rounded-2xl border border-[var(--app-border)] bg-white/80 px-4 py-2 font-semibold text-slate-700 transition hover:bg-white disabled:cursor-not-allowed disabled:opacity-50"
          :disabled="!hasNext || loading"
          type="button"
          @click="loadReviews(page.pageNo + 1)"
        >
          下一页
        </button>
      </div>
    </div>
    </div>
  </section>
</template>
