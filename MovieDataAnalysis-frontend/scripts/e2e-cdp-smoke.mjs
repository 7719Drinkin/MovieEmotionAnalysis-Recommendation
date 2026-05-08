import { createReadStream, existsSync, statSync } from 'node:fs'
import { createServer } from 'node:http'
import { extname, join, normalize, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'
import { chromium } from '@playwright/test'

const rootDir = resolve(fileURLToPath(new URL('..', import.meta.url)))
const distDir = join(rootDir, 'dist')
const frontendPort = Number(process.env.E2E_FRONTEND_PORT ?? 4173)
const backendBaseUrl = process.env.E2E_BACKEND_BASE_URL ?? 'http://127.0.0.1:8080'
const cdpEndpoint = process.env.E2E_CDP_ENDPOINT ?? 'http://127.0.0.1:9222'
const baseUrl = `http://127.0.0.1:${frontendPort}`
const closeBrowserAfterRun = process.env.E2E_CLOSE_BROWSER !== 'false'

const contentTypes = {
  '.css': 'text/css; charset=utf-8',
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.png': 'image/png',
  '.svg': 'image/svg+xml',
  '.ico': 'image/x-icon',
}

if (!existsSync(join(distDir, 'index.html'))) {
  throw new Error('dist/index.html not found. Run npm run build before the CDP smoke test.')
}

const server = createServer(async (request, response) => {
  try {
    if (request.url?.startsWith('/api/v1/')) {
      await proxyToBackend(request, response)
      return
    }
    await serveStatic(request, response)
  } catch (error) {
    response.writeHead(500, { 'content-type': 'text/plain; charset=utf-8' })
    response.end(error instanceof Error ? error.message : String(error))
  }
})

try {
  await listen(server, frontendPort)
  await waitForCdp(cdpEndpoint)

  const browser = await chromium.connectOverCDP(cdpEndpoint)
  const context = browser.contexts()[0] ?? await browser.newContext()
  const page = await context.newPage()

  await page.goto(baseUrl, { waitUntil: 'networkidle' })
  await page.evaluate(() => localStorage.clear())
  await visibleText(page, '规则推荐第一版')

  await page.goto(`${baseUrl}/analytics`, { waitUntil: 'networkidle' })
  await visibleText(page, '数据统计分析')
  await visibleText(page, '总电影数')
  await visibleText(page, '整体情感倾向')

  await page.goto(`${baseUrl}/community`, { waitUntil: 'networkidle' })
  await visibleText(page, '话题社区与评论洞察')
  await visibleText(page, '社区话题')
  await visibleText(page, '话题配图')

  await page.goto(`${baseUrl}/login?redirect=/admin`, { waitUntil: 'networkidle' })
  await page.getByPlaceholder('用户名 / 邮箱 / 手机号').fill('seed_admin')
  await page.getByPlaceholder('至少 6 位').fill('admin123456')
  await page.getByRole('button', { name: '登录' }).click()
  await page.waitForURL(`${baseUrl}/admin`, { timeout: 15000 })
  await page.waitForLoadState('networkidle')
  await visibleText(page, 'TMDb 数据源')
  await visibleText(page, 'SnowNLP 情感分析')

  await page.goto(`${baseUrl}/admin/reviews`, { waitUntil: 'networkidle' })
  await page.locator('[data-e2e="review-audit-page"]').waitFor({ state: 'visible', timeout: 15000 })

  await page.goto(`${baseUrl}/admin/topics`, { waitUntil: 'networkidle' })
  await page.locator('[data-e2e="topic-audit-page"]').waitFor({ state: 'visible', timeout: 15000 })

  await page.goto(`${baseUrl}/admin/users`, { waitUntil: 'networkidle' })
  await page.locator('[data-e2e="admin-users-page"]').waitFor({ state: 'visible', timeout: 15000 })

  await page.goto(`${baseUrl}/admin/movies`, { waitUntil: 'networkidle' })
  await page.locator('[data-e2e="admin-movies-page"]').waitFor({ state: 'visible', timeout: 15000 })

  await page.goto(`${baseUrl}/admin/tags`, { waitUntil: 'networkidle' })
  await page.locator('[data-e2e="admin-tags-page"]').waitFor({ state: 'visible', timeout: 15000 })

  await page.goto(`${baseUrl}/me`, { waitUntil: 'networkidle' })
  await page.locator('[data-e2e="user-center-page"]').waitFor({ state: 'visible', timeout: 15000 })
  await visibleText(page, '个人中心')
  await visibleText(page, '资料维护')
  await visibleText(page, '我的收藏')

  console.log(`CDP Playwright smoke passed: ${baseUrl}`)

  if (closeBrowserAfterRun) {
    await closeBrowser(page, browser)
  } else {
    await browser.close().catch(() => undefined)
  }
} finally {
  server.close()
}

async function serveStatic(request, response) {
  const rawPath = decodeURIComponent(new URL(request.url ?? '/', baseUrl).pathname)
  const relativePath = rawPath === '/' ? '/index.html' : rawPath
  let filePath = normalize(join(distDir, relativePath))
  if (!filePath.startsWith(distDir) || !existsSync(filePath) || !statSync(filePath).isFile()) {
    filePath = join(distDir, 'index.html')
  }
  response.writeHead(200, {
    'content-type': contentTypes[extname(filePath)] ?? 'application/octet-stream',
  })
  createReadStream(filePath).pipe(response)
}

async function proxyToBackend(request, response) {
  const target = new URL(request.url ?? '/', backendBaseUrl)
  const body = request.method === 'GET' || request.method === 'HEAD'
    ? undefined
    : await readBody(request)
  const backendResponse = await fetch(target, {
    method: request.method,
    headers: request.headers,
    body,
    duplex: body ? 'half' : undefined,
  })
  response.writeHead(backendResponse.status, Object.fromEntries(backendResponse.headers.entries()))
  response.end(Buffer.from(await backendResponse.arrayBuffer()))
}

function readBody(request) {
  return new Promise((resolveBody, reject) => {
    const chunks = []
    request.on('data', (chunk) => chunks.push(chunk))
    request.on('error', reject)
    request.on('end', () => resolveBody(Buffer.concat(chunks)))
  })
}

function listen(targetServer, port) {
  return new Promise((resolveListen, reject) => {
    targetServer.once('error', reject)
    targetServer.listen(port, '127.0.0.1', resolveListen)
  })
}

async function waitForCdp(endpoint) {
  for (let attempt = 0; attempt < 40; attempt += 1) {
    try {
      const response = await fetch(`${endpoint}/json/version`)
      if (response.ok) {
        return
      }
    } catch {
      // Retry until the externally launched browser exposes CDP.
    }
    await new Promise((resolveTimeout) => setTimeout(resolveTimeout, 250))
  }
  throw new Error(`CDP endpoint is not ready: ${endpoint}`)
}

async function visibleText(page, text) {
  await page.getByText(text).first().waitFor({ state: 'visible', timeout: 15000 })
}

async function closeBrowser(page, browser) {
  try {
    const session = await page.context().newCDPSession(page)
    await session.send('Browser.close')
  } catch {
    await browser.close().catch(() => undefined)
  }
}
