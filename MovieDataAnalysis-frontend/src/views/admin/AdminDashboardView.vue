<script setup lang="ts">
const adminBlocks = [
  {
    title: '数据源同步',
    description: '对应 TMDb 数据源、同步任务、实时日志和失败重试。',
    status: '待接入接口',
  },
  {
    title: 'ETL 任务管理',
    description: '承接 Python ETL 执行、运行实例 runId、回调状态和日志查询。',
    status: '骨架已预留',
  },
  {
    title: '模型训练中心',
    description: '用于情感分析与推荐模型的配置、训练、发布和回滚。',
    status: '文档已收敛',
  },
  {
    title: '审核与风控',
    description: '评论、话题、用户状态、告警列表和角色配置。',
    status: '待联调实现',
  },
]
</script>

<template>
  <section class="space-y-5">
    <div class="grid gap-5 lg:grid-cols-[1.15fr_0.85fr]">
      <div class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface-strong)] p-6 shadow-[0_18px_60px_rgba(120,53,15,0.08)]">
        <p class="text-sm font-medium uppercase tracking-[0.28em] text-[var(--app-muted)]">Admin Control</p>
        <h2 class="mt-3 text-3xl font-semibold text-slate-900">后台骨架已经就位，下一步只差业务接口接线。</h2>
        <p class="mt-4 max-w-2xl text-sm leading-7 text-[var(--app-muted)]">
          当前页面围绕任务调度、审核中心、模型训练、数据源同步四块搭结构，后续可直接映射文档中的 `/admin/*` 路由。
        </p>
      </div>

      <div class="rounded-[28px] border border-[var(--app-border)] bg-slate-900 p-6 text-white shadow-[0_20px_80px_rgba(15,23,42,0.28)]">
        <p class="text-sm uppercase tracking-[0.28em] text-amber-200/80">Sprint Focus</p>
        <div class="mt-4 space-y-3 text-sm">
          <div class="rounded-2xl bg-white/8 p-4">
            <p class="text-slate-300">后端优先级</p>
            <p class="mt-1 font-medium">数据源同步、任务日志、权限体系</p>
          </div>
          <div class="rounded-2xl bg-white/8 p-4">
            <p class="text-slate-300">前端优先级</p>
            <p class="mt-1 font-medium">仪表盘、任务列表、详情 SSE 页面</p>
          </div>
        </div>
      </div>
    </div>

    <div class="grid gap-4 md:grid-cols-2">
      <article
        v-for="block in adminBlocks"
        :key="block.title"
        class="rounded-[24px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5"
      >
        <div class="flex items-start justify-between gap-3">
          <div>
            <h3 class="text-lg font-semibold text-slate-900">{{ block.title }}</h3>
            <p class="mt-2 text-sm leading-6 text-[var(--app-muted)]">{{ block.description }}</p>
          </div>
          <span class="rounded-full bg-amber-100 px-3 py-1 text-xs font-semibold text-amber-900">
            {{ block.status }}
          </span>
        </div>
      </article>
    </div>
  </section>
</template>
