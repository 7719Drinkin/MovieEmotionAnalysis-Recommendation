<script setup lang="ts">
const charts = [
  '核心数据概览仪表盘',
  '电影排行榜与评分人数切换',
  '类型占比饼图与平均评分环形图',
  '年度产量趋势与类型分布面积图',
  '评论情感占比与单片情感报告',
]
</script>

<template>
  <section class="space-y-5">
    <div class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface-strong)] p-6">
      <p class="text-sm font-medium uppercase tracking-[0.28em] text-[var(--app-muted)]">Analytics</p>
      <h2 class="mt-3 text-3xl font-semibold text-slate-900">ECharts 视图位已经预留，等接口接入后直接灌数据。</h2>
      <p class="mt-4 max-w-3xl text-sm leading-7 text-[var(--app-muted)]">
        这一层对应需求文档中的“核心数据概览、影片洞察、情感分析”。图表组件后续按
        `overview / rankings / genres / trends / sentiment` 五组接口分片加载。
      </p>
    </div>

    <div class="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
      <article
        v-for="chart in charts"
        :key="chart"
        class="rounded-[24px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5"
      >
        <p class="text-sm font-medium text-slate-900">{{ chart }}</p>
        <div class="mt-4 flex h-40 items-center justify-center rounded-2xl border border-dashed border-amber-300 bg-white/70 text-sm text-[var(--app-muted)]">
          图表容器占位
        </div>
      </article>
    </div>
  </section>
</template>
