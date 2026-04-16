export const APP_TITLE = import.meta.env.VITE_APP_TITLE ?? 'Movie Data Analysis'

export const PRIMARY_NAV = [
  { label: '首页概览', to: '/' },
  { label: '电影资源', to: '/movies' },
  { label: '数据分析', to: '/analytics' },
  { label: '互动社区', to: '/community' },
  { label: '管理后台', to: '/admin' },
] as const
