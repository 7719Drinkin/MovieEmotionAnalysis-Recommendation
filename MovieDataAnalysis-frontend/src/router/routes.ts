import type { RouteRecordRaw } from 'vue-router'

export const appRoutes: RouteRecordRaw[] = [
  {
    path: '/',
    component: () => import('@/layouts/AppLayout.vue'),
    children: [
      {
        path: '',
        name: 'home',
        component: () => import('@/views/public/HomeView.vue'),
        meta: { title: '系统概览' },
      },
      {
        path: 'movies',
        name: 'movies',
        component: () => import('@/views/public/MovieDiscoveryView.vue'),
        meta: { title: '电影资源' },
      },
      {
        path: 'movies/:movieId',
        name: 'movie-detail',
        component: () => import('@/views/public/MovieDetailView.vue'),
        meta: { title: '电影详情' },
      },
      {
        path: 'analytics',
        name: 'analytics',
        component: () => import('@/views/public/AnalyticsOverviewView.vue'),
        meta: { title: '数据分析' },
      },
      {
        path: 'community',
        name: 'community',
        component: () => import('@/views/public/CommunityHubView.vue'),
        meta: { title: '互动社区' },
      },
      {
        path: 'community/topics/:topicId',
        name: 'topic-detail',
        component: () => import('@/views/public/TopicDetailView.vue'),
        meta: { title: '话题详情' },
      },
      {
        path: 'login',
        name: 'login',
        component: () => import('@/views/public/AuthView.vue'),
        meta: { title: '登录' },
      },
      {
        path: 'register',
        name: 'register',
        component: () => import('@/views/public/AuthView.vue'),
        meta: { title: '注册' },
      },
      {
        path: 'me',
        name: 'user-center',
        component: () => import('@/views/public/UserCenterView.vue'),
        meta: { title: '个人中心', requiresAuth: true },
      },
      {
        path: 'admin',
        name: 'admin',
        component: () => import('@/views/admin/AdminDashboardView.vue'),
        meta: { title: '管理后台', requiresAuth: true, requiredRole: 'ADMIN' },
      },
      {
        path: 'admin/reviews',
        name: 'admin-reviews',
        component: () => import('@/views/admin/AdminReviewAuditView.vue'),
        meta: { title: '评论审核', requiresAuth: true, requiredRole: 'ADMIN' },
      },
      {
        path: 'admin/topics',
        name: 'admin-topics',
        component: () => import('@/views/admin/AdminTopicAuditView.vue'),
        meta: { title: '话题审核', requiresAuth: true, requiredRole: 'ADMIN' },
      },
      {
        path: 'admin/users',
        name: 'admin-users',
        component: () => import('@/views/admin/AdminUserManagementView.vue'),
        meta: { title: '用户管理', requiresAuth: true, requiredRole: 'ADMIN' },
      },
      {
        path: 'admin/movies',
        name: 'admin-movies',
        component: () => import('@/views/admin/AdminMovieManagementView.vue'),
        meta: { title: '电影维护', requiresAuth: true, requiredRole: 'ADMIN' },
      },
      {
        path: 'admin/tags',
        name: 'admin-tags',
        component: () => import('@/views/admin/AdminTagManagementView.vue'),
        meta: { title: '标签与类型', requiresAuth: true, requiredRole: 'ADMIN' },
      },
      {
        path: 'admin/source-sync-jobs/:jobId',
        name: 'admin-source-sync-job-detail',
        component: () => import('@/views/admin/AdminSourceSyncJobDetailView.vue'),
        meta: { title: '同步任务详情', requiresAuth: true, requiredRole: 'ADMIN' },
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: () => import('@/views/public/NotFoundView.vue'),
    meta: { title: '页面不存在' },
  },
]
