import { expect, test, type Page } from '@playwright/test'
import { composeRoutes, composeScreenshotPath, composeViewports } from './compose-structure-manifest'

const loginWaitTimeout = 15_000

function routeLabel(path: string) {
  return path === '/dashboard' ? 'dashboard' : path.replace(/^\//, '').replace(/\//g, '-')
}

function monitor(page: Page) {
  const issues: string[] = []
  page.on('pageerror', (error) => issues.push(`pageerror: ${error.message}`))
  page.on('response', (response) => {
    if (response.url().includes('/api/') && response.status() >= 400) {
      issues.push(`api: ${response.status()} ${response.request().method()} ${response.url()}`)
    }
  })
  return issues
}

const isLoginResponse = (response: Awaited<ReturnType<Page['waitForResponse']>>) =>
  response.url().endsWith('/api/auth/login') && response.request().method() === 'POST'

async function login(page: Page) {
  await page.goto('/')
  await expect(page).toHaveURL(/\/login$/)
  await page.getByPlaceholder('请输入用户名').fill('admin')
  await page.getByPlaceholder('请输入密码').fill('123456')
  const loginResponse = page.waitForResponse(isLoginResponse, { timeout: loginWaitTimeout })
  await page.getByRole('button', { name: '登录' }).click()
  expect((await loginResponse).status()).toBe(200)
  await expect(page).toHaveURL(/\/dashboard$/, { timeout: loginWaitTimeout })
  await expect(page.getByText('张管理员', { exact: true })).toBeVisible()
}

test('compose login waits for an accepted response before asserting dashboard navigation', async ({ page }) => {
  await page.route('**/api/auth/login', async (route) => {
    await new Promise((resolve) => setTimeout(resolve, 6_000))
    await route.continue()
  })

  const issues = monitor(page)
  await login(page)

  expect(issues).toEqual([])
})

async function waitForVisualStability(page: Page) {
  await page.addStyleTag({
    content: '*,*::before,*::after{animation:none!important;caret-color:transparent!important;transition:none!important;scroll-behavior:auto!important}',
  })
  await page.evaluate(async () => {
    await document.fonts.ready
    document.getAnimations().forEach((animation) => animation.pause())
    await new Promise<void>((resolve) => requestAnimationFrame(() => requestAnimationFrame(() => resolve())))
  })
  await expect(page.locator('.el-loading-mask')).toHaveCount(0)
  await page.waitForFunction(async () => {
    const canvases = Array.from(document.querySelectorAll<HTMLCanvasElement>('canvas'))
    if (!canvases.length) return true
    if (canvases.some((canvas) => canvas.width === 0 || canvas.height === 0)) return false
    const before = canvases.map((canvas) => canvas.toDataURL()).join('|')
    await new Promise((resolve) => setTimeout(resolve, 120))
    return before === canvases.map((canvas) => canvas.toDataURL()).join('|')
  })
}

async function expectNoOverflow(page: Page) {
  await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth <= document.documentElement.clientWidth)).toBe(true)
}

async function expectRoute(page: Page, routePath: string, title: string, viewportWidth: number) {
  await expect(page.locator('[data-testid="app-shell"]')).toBeVisible()
  await expect(page.locator('.app-header')).toBeVisible()
  if (viewportWidth > 900) {
    await expect(page.locator('.app-sidebar')).toBeVisible()
  } else {
    await expect(page.locator('.app-sidebar')).toHaveAttribute('aria-hidden', 'true')
  }
  await expect(page.getByRole('heading', { name: title })).toHaveCount(1)
  if (routePath === '/reports/sales') {
    await expect(page.locator('.report-table .el-table')).toBeVisible()
  }
  if (routePath === '/dashboard') {
    await expect(page.locator('.dashboard-heading')).toBeVisible()
    await expect(page.locator('.kpi-grid')).toBeVisible()
  }
  for (const selector of composeRoutes.find((item) => item.path === routePath)?.selectors ?? []) {
    await expect(page.locator(selector)).toBeVisible()
  }
}

for (const route of composeRoutes) {
  test(`compose structure: ${routeLabel(route.path)} renders across desktop and mobile viewports`, async ({ page }) => {
    const issues = monitor(page)
    await login(page)

    for (const viewport of composeViewports) {
      await page.setViewportSize(viewport)
      await page.goto(route.path)
      await expectRoute(page, route.path, route.title, viewport.width)
      await waitForVisualStability(page)
      await expectNoOverflow(page)
      await page.screenshot({ path: composeScreenshotPath(route, viewport), fullPage: false, animations: 'disabled' })
    }

    expect(issues).toEqual([])
  })
}
