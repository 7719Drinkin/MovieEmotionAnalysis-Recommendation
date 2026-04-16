<script setup lang="ts">
const sections = [
  '评分与评论管理',
  '热门评论与点赞',
  '话题发布与回复',
  '内容审核状态同步',
]
</script>

<template>
  <section class="space-y-5">
    <div class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface-strong)] p-6">
      <p class="text-sm font-medium uppercase tracking-[0.28em] text-[var(--app-muted)]">Community</p>
      <h2 class="mt-3 text-3xl font-semibold text-slate-900">互动模块先把结构定清楚，再接评论、话题和审核流。</h2>
      <p class="mt-4 max-w-3xl text-sm leading-7 text-[var(--app-muted)]">
        当前布局已经按用户评论、热门评论榜、话题互动和审核状态回显分区，后续可以直接挂接 `/movies/{movieId}/reviews`、`/reviews/hot`、`/topics` 等接口。
      </p>
    </div>

    <div class="grid gap-4 md:grid-cols-2">
      <article
        v-for="section in sections"
        :key="section"
        class="rounded-[24px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5"
      >
        <h3 class="text-lg font-semibold text-slate-900">{{ section }}</h3>
        <p class="mt-2 text-sm leading-6 text-[var(--app-muted)]">
          占位组件只负责给页面层定形，不提前写死交互逻辑，避免后续真实接口接入时返工。
        </p>
      </article>
    </div>
  </section>
</template>
