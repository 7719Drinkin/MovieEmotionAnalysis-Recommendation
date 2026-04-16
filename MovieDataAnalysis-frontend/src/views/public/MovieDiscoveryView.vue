<script setup lang="ts">
const featureGroups = [
  {
    title: '公开电影浏览',
    items: ['分页查询', '多条件筛选', '电影详情', '演职员与媒体资源'],
  },
  {
    title: '个性化能力',
    items: ['热门推荐', '相似电影', '用户画像推荐', '反馈回流'],
  },
]
</script>

<template>
  <section class="space-y-5">
    <div class="rounded-[28px] border border-[var(--app-border)] bg-[var(--app-surface-strong)] p-6">
      <p class="text-sm font-medium uppercase tracking-[0.28em] text-[var(--app-muted)]">Movies</p>
      <h2 class="mt-3 text-3xl font-semibold text-slate-900">电影资源模块先把查询、详情和推荐的入口固定下来。</h2>
      <p class="mt-4 max-w-3xl text-sm leading-7 text-[var(--app-muted)]">
        TMDb 负责主数据，平台自己负责评分、评论、电影单和推荐反馈。这个页面后续会拆成搜索页、详情页、电影单页和推荐结果页。
      </p>
    </div>

    <div class="grid gap-4 md:grid-cols-2">
      <article
        v-for="group in featureGroups"
        :key="group.title"
        class="rounded-[24px] border border-[var(--app-border)] bg-[var(--app-surface)] p-5"
      >
        <h3 class="text-lg font-semibold text-slate-900">{{ group.title }}</h3>
        <ul class="mt-4 space-y-3 text-sm text-[var(--app-muted)]">
          <li
            v-for="item in group.items"
            :key="item"
            class="rounded-2xl bg-white/80 px-4 py-3"
          >
            {{ item }}
          </li>
        </ul>
      </article>
    </div>
  </section>
</template>
