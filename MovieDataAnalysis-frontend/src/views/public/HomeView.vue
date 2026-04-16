<script setup lang="ts">
const metrics = [
  { label: '主数据来源', value: 'TMDb API', note: '中文参数 zh-CN' },
  { label: '缓存层', value: 'Redis', note: '详情页与推荐结果缓存' },
  { label: 'ETL 执行', value: 'Python', note: '管理员可实时触发' },
  { label: '情感分析', value: 'SnowNLP', note: '中文评论一期基线模型' },
]

const workstreams = [
  'Spring Boot 4 + MyBatis + Redis 的基础分层',
  'Vue 3 + TypeScript + Tailwind + Element Plus 页面骨架',
  'TMDb 同步、任务协议、错误码与缓存规约',
]
</script>

<template>
  <section class="space-y-6">
    <div class="grid gap-5 lg:grid-cols-[1.1fr_0.9fr]">
      <div class="rounded-[32px] border border-[var(--app-border)] bg-[var(--app-surface-strong)] p-6 shadow-[0_18px_60px_rgba(120,53,15,0.08)]">
        <p class="text-sm font-medium uppercase tracking-[0.28em] text-[var(--app-muted)]">Project Baseline</p>
        <h2 class="mt-4 max-w-3xl text-4xl font-semibold leading-tight text-slate-900">
          电影数据分析与推荐系统的前后端骨架已经围绕原始需求文档收束到同一条技术线。
        </h2>
        <p class="mt-4 max-w-3xl text-sm leading-7 text-[var(--app-muted)]">
          当前骨架只解决“结构、依赖、目录、环境和未来接口承载方式”，不提前透支真实业务实现。这样后续接 MyBatis、任务调度、推荐算法和分析图表时不会被模板代码反向绑架。
        </p>

        <div class="mt-6 flex flex-wrap gap-3">
          <span class="rounded-full bg-amber-100 px-4 py-2 text-sm font-medium text-amber-900">Spring Boot 4.0.5</span>
          <span class="rounded-full bg-emerald-100 px-4 py-2 text-sm font-medium text-emerald-900">Vue 3 + TypeScript</span>
          <span class="rounded-full bg-sky-100 px-4 py-2 text-sm font-medium text-sky-900">Tailwind CSS 4</span>
          <span class="rounded-full bg-rose-100 px-4 py-2 text-sm font-medium text-rose-900">TMDb + Redis + Python ETL</span>
        </div>
      </div>

      <div class="rounded-[32px] bg-slate-900 p-6 text-white shadow-[0_22px_80px_rgba(15,23,42,0.25)]">
        <p class="text-sm font-medium uppercase tracking-[0.28em] text-amber-200/85">Current Focus</p>
        <ol class="mt-4 space-y-4 text-sm leading-7 text-slate-200">
          <li v-for="item in workstreams" :key="item" class="rounded-2xl bg-white/8 px-4 py-3">
            {{ item }}
          </li>
        </ol>
      </div>
    </div>

    <div class="grid gap-4 md:grid-cols-2 xl:grid-cols-4">
      <article
        v-for="metric in metrics"
        :key="metric.label"
        class="rounded-[24px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5"
      >
        <p class="text-sm text-[var(--app-muted)]">{{ metric.label }}</p>
        <h3 class="mt-3 text-2xl font-semibold text-slate-900">{{ metric.value }}</h3>
        <p class="mt-2 text-sm leading-6 text-[var(--app-muted)]">{{ metric.note }}</p>
      </article>
    </div>
  </section>
</template>
