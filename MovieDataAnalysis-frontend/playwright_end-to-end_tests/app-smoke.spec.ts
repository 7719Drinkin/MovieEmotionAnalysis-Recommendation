import { expect, test } from '@playwright/test'

test('analytics dashboard loads core sections', async ({ page }) => {
  await page.goto('/analytics')

  await expect(page.getByRole('heading', { name: '数据统计分析' })).toBeVisible()
  await expect(page.getByText('总电影数')).toBeVisible()
  await expect(page.getByRole('heading', { name: '电影排行榜' })).toBeVisible()
  await expect(page.getByRole('heading', { name: '整体情感倾向' })).toBeVisible()
  await expect(page.getByRole('heading', { name: '类型分布' })).toBeVisible()
  await expect(page.getByRole('heading', { name: '年度电影产量趋势' })).toBeVisible()
  await expect(page.locator('canvas').first()).toBeVisible()
})

test('movie discovery and admin pages are reachable', async ({ page }) => {
  await page.goto('/movies')
  await expect(page.getByRole('heading', { name: /电影/ })).toBeVisible()

  await page.goto('/community')
  await expect(page.getByRole('heading', { name: '评分评论与情感分析入口' })).toBeVisible()
  await expect(page.getByText('评论发布与点赞可在电影详情页完成')).toBeVisible()
  await expect(page.getByRole('heading', { name: '热门评论榜' })).toBeVisible()

  await page.goto('/admin')
  await expect(page.getByRole('heading', { name: 'TMDb 数据源' })).toBeVisible()
  await expect(page.getByRole('heading', { name: '最近同步任务' })).toBeVisible()
  await expect(page.getByRole('heading', { name: 'SnowNLP 情感分析' })).toBeVisible()
})
