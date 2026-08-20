import { copyFileSync, existsSync, mkdirSync, readFileSync, readdirSync, rmSync } from 'node:fs'
import path from 'node:path'
import { expect, test, type Page, type TestInfo } from '@playwright/test'

type Viewport = { width: number; height: number }
type VisualPage = {
  route: string
  name: string
  rootSelector: string
  requiredLandmarks: string[]
}
type VisualManifest = {
  threshold: number
  maxDiffPixelRatio: number
  viewports: Viewport[]
  pages: VisualPage[]
}

const manifest = JSON.parse(readFileSync(path.resolve('../docs/audits/visual-baseline-manifest.json'), 'utf8')) as VisualManifest
const captureMobileCandidates = process.env.ERP_CAPTURE_MOBILE_CANDIDATES === '1'

async function login(page: Page) {
  await page.goto('/login')
  await page.getByRole('button', { name: '登录' }).click()
  await expect(page).toHaveURL(/dashboard/, { timeout: 15_000 })
}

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
    const canvases = Array.from(document.querySelectorAll<HTMLCanvasElement>('.echart-root canvas'))
    if (!canvases.length) return true
    if (canvases.some((canvas) => canvas.width === 0 || canvas.height === 0)) return false
    const before = canvases.map((canvas) => canvas.toDataURL()).join('|')
    await new Promise((resolve) => setTimeout(resolve, 120))
    const after = canvases.map((canvas) => canvas.toDataURL()).join('|')
    return before === after
  })
}

async function expectRequiredLandmarks(page: Page, visualPage: VisualPage, viewport: Viewport) {
  await expect(page.locator(visualPage.rootSelector)).toHaveCount(1)
  const attachmentOnly = (selector: string) => selector.includes('.sr-only')
    || (selector === '.app-sidebar' && viewport.width <= 900)
  for (const selector of visualPage.requiredLandmarks) {
    const landmark = page.locator(selector)
    await expect(landmark, `${visualPage.route} is missing ${selector}`).not.toHaveCount(0)
    if (attachmentOnly(selector)) continue
    const visibleCount = await landmark.evaluateAll((elements) => elements.filter((element) => {
      const style = getComputedStyle(element)
      const box = element.getBoundingClientRect()
      return style.display !== 'none' && style.visibility !== 'hidden' && box.width > 0 && box.height > 0
    }).length)
    expect(visibleCount, `${visualPage.route} does not show ${selector}`).toBeGreaterThan(0)
  }

  const attachmentOnlySelectors = visualPage.requiredLandmarks.filter(attachmentOnly)
  const clipped = await page.evaluate(({ selectors, attachmentOnlySelectors }) => {
    const failures: string[] = []
    for (const selector of selectors) {
      if (attachmentOnlySelectors.includes(selector)) continue
      const element = Array.from(document.querySelectorAll(selector)).find((candidate) => {
        const style = getComputedStyle(candidate)
        const box = candidate.getBoundingClientRect()
        return style.display !== 'none' && style.visibility !== 'hidden' && box.width > 0 && box.height > 0
      })
      if (!element) continue
      const box = element.getBoundingClientRect()
      if (box.width <= 0 || box.height <= 0 || box.left < -1 || box.right > window.innerWidth + 1) failures.push(selector)
    }
    return failures
  }, { selectors: visualPage.requiredLandmarks, attachmentOnlySelectors })
  expect(clipped, `${visualPage.route} has required landmarks clipped horizontally`).toEqual([])
}

async function expectNavigationSemantics(page: Page, route: string, viewport: Viewport) {
  if (viewport.width <= 900) return
  const expectedPaths = ['/dashboard', '/sales/orders', '/purchase/orders', '/inventory/list', '/production/orders', '/finance/receivables', '/reports/sales', '/customers', '/suppliers', '/system/users']
  for (const path of expectedPaths) await expect(page.locator(`.menu-item[data-path="${path}"]`), `desktop navigation is missing ${path}`).toBeVisible()
  const current = page.locator(`.menu-item[data-path="${route}"]`)
  await expect(current).toHaveAttribute('aria-current', 'page')
  await expect(current).toHaveClass(/active/)
}

async function expectPageContracts(page: Page, route: string, viewport: Viewport) {
  if (route === '/finance/receivables') await expect(page.locator('.business-page .summary-grid')).toBeVisible()
  if (route === '/reports/sales') {
    const trendChart = page.getByRole('img', { name: '月度销售额与成本趋势组合图' })
    await expect(trendChart).toHaveAttribute('data-series-names', '销售额,成本')
    await expect(trendChart).toHaveAttribute('data-series-types', 'bar,line')
  }
  if (route === '/suppliers' && viewport.width > 900) {
    await expect(page.locator('[data-testid="app-shell"]')).toHaveCSS('filter', 'none')
    await expect(page.getByPlaceholder('请输入供应商编码')).toBeVisible()
    await expect(page.getByRole('button', { name: '导出', exact: true })).toBeVisible()
  }
}

async function expectNoLocalClipping(page: Page, route: string) {
  const clipped = await page.evaluate((currentRoute) => {
    const failures: string[] = []
    const inside = (child: Element, parent: Element, label: string) => {
      const childBox = child.getBoundingClientRect()
      const parentBox = parent.getBoundingClientRect()
      if (childBox.left < parentBox.left - 1 || childBox.right > parentBox.right + 1 || childBox.bottom > parentBox.bottom + 1) failures.push(label)
    }

    if (currentRoute === '/reports/sales') {
      document.querySelectorAll('.report-kpis > div').forEach((cell, index) => {
        const value = cell.querySelector('strong')
        if (value) inside(value, cell, `report KPI ${index + 1}`)
      })
    }
    if (currentRoute === '/dashboard') {
      document.querySelectorAll('.bottom-grid > .panel').forEach((panel, index) => {
        const table = panel.querySelector('.el-table')
        if (table) inside(table, panel, `dashboard table ${index + 1}`)
      })
    }
    return failures
  }, route)
  expect(clipped, `${route} has content clipped by its local container`).toEqual([])
}

async function expectNoControlOverlap(page: Page, route: string) {
  const overlaps = await page.evaluate(() => {
    const failures: string[] = []
    const groups = [
      ['toolbar', '.toolbar-buttons .el-button'],
      ['report filters', '.report-page .filters > *'],
      ['report KPIs', '.report-kpis > div'],
      ['dashboard KPIs', '.kpi-grid > .kpi-card'],
    ] as const
    for (const [label, selector] of groups) {
      const boxes = Array.from(document.querySelectorAll(selector)).filter((element) => {
        const style = getComputedStyle(element)
        return style.display !== 'none' && style.visibility !== 'hidden'
      }).map((element) => element.getBoundingClientRect())
      boxes.forEach((box, index) => boxes.slice(index + 1).forEach((other, offset) => {
        const horizontal = Math.min(box.right, other.right) - Math.max(box.left, other.left)
        const vertical = Math.min(box.bottom, other.bottom) - Math.max(box.top, other.top)
        if (horizontal > 3 && vertical > 3) failures.push(`${label} ${index + 1}/${index + offset + 2}`)
      }))
    }
    return failures
  })
  expect(overlaps, `${route} has incoherent control overlap`).toEqual([])
}

async function expectCanvasesPainted(page: Page, route: string) {
  const samples = await page.locator('.echart-root canvas').evaluateAll((canvases) => canvases.map((node) => {
    const canvas = node as HTMLCanvasElement
    const context = canvas.getContext('2d')
    if (!context || canvas.width === 0 || canvas.height === 0) return 0
    const pixels = context.getImageData(0, 0, canvas.width, canvas.height).data
    let painted = 0
    for (let index = 3; index < pixels.length; index += 64) if (pixels[index] > 0) painted++
    return painted
  }))
  expect(samples.every((sample) => sample > 20), `${route} has a blank ECharts canvas`).toBe(true)
}

function findDiffFiles(directory: string): string[] {
  if (!existsSync(directory)) return []
  return readdirSync(directory, { withFileTypes: true }).flatMap((entry) => {
    const entryPath = path.join(directory, entry.name)
    if (entry.isDirectory()) return findDiffFiles(entryPath)
    return entry.name.endsWith('-diff.png') ? [entryPath] : []
  })
}

async function captureAndCompare(page: Page, testInfo: TestInfo, visualPage: VisualPage, viewport: Viewport) {
  const viewportKey = `${viewport.width}x${viewport.height}`
  const actualDirectory = path.resolve('test-results/visual/actual', viewportKey)
  const diffDirectory = path.resolve('test-results/visual/diff', viewportKey)
  const actualPath = path.join(actualDirectory, `${visualPage.name}.png`)
  const diffPath = path.join(diffDirectory, `${visualPage.name}.png`)
  mkdirSync(actualDirectory, { recursive: true })
  mkdirSync(diffDirectory, { recursive: true })
  rmSync(diffPath, { force: true })
  await page.screenshot({ path: actualPath, fullPage: false, animations: 'disabled' })

  if (viewport.width === 390 && captureMobileCandidates) return

  try {
    await expect(page).toHaveScreenshot([viewportKey, `${visualPage.name}.png`], {
      animations: 'disabled',
      fullPage: false,
      threshold: manifest.threshold,
      maxDiffPixelRatio: manifest.maxDiffPixelRatio,
    })
  } catch (error) {
    const generatedDiff = findDiffFiles(testInfo.outputDir).at(-1)
    if (generatedDiff) copyFileSync(generatedDiff, diffPath)
    throw error
  }
}

test.describe('prototype visual acceptance matrix', () => {
  for (const visualPage of manifest.pages) {
    for (const viewport of manifest.viewports) {
      const viewportKey = `${viewport.width}x${viewport.height}`
      test(`${visualPage.name} ${viewportKey}`, async ({ page }, testInfo) => {
        test.setTimeout(45_000)
        const issues: string[] = []
        page.on('pageerror', (error) => issues.push(`pageerror: ${error.message}`))
        page.on('console', (message) => {
          if (message.type() === 'error') issues.push(`console: ${message.text()}`)
        })

        await page.setViewportSize(viewport)
        await login(page)
        await page.goto(visualPage.route)
        await waitForVisualStability(page)
        await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth <= document.documentElement.clientWidth)).toBe(true)
        await expectRequiredLandmarks(page, visualPage, viewport)
        await expectNavigationSemantics(page, visualPage.route, viewport)
        await expectPageContracts(page, visualPage.route, viewport)
        await expectNoLocalClipping(page, visualPage.route)
        await expectNoControlOverlap(page, visualPage.route)
        await expectCanvasesPainted(page, visualPage.route)
        expect(issues, `${visualPage.route} emitted browser errors`).toEqual([])
        await captureAndCompare(page, testInfo, visualPage, viewport)
      })
    }
  }
})

test('dashboard links and charts expose meaningful destinations and names', async ({ page }) => {
  await login(page)
  await waitForVisualStability(page)

  const moreLinks = page.getByRole('link', { name: '更多' })
  await expect(moreLinks).toHaveCount(3)
  await expect(moreLinks.nth(0)).toHaveAttribute('href', '/sales/orders')
  await expect(moreLinks.nth(1)).toHaveAttribute('href', '/sales/orders')
  await expect(moreLinks.nth(2)).toHaveAttribute('href', '/inventory/list')
  await expect(page.getByRole('img', { name: '6m家具销售额趋势折线图' })).toBeVisible()
  await expect(page.getByRole('img', { name: '各家具品类销售额占比环形图' })).toBeVisible()
})

test('mobile business tables keep primary and contextual row actions available', async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 })
  await login(page)
  await page.goto('/sales/orders')
  await waitForVisualStability(page)

  const firstRowActions = page.locator('.el-table__body tr').first().locator('.el-table-fixed-column--right')
  await expect(firstRowActions.getByText('查看', { exact: true })).toBeVisible()
  await firstRowActions.getByText('更多', { exact: true }).click()
  await expect(page.getByRole('menuitem', { name: '编辑' })).toBeVisible()
  await expect(page.getByRole('menuitem', { name: '删除' })).toBeVisible()
  await expect(page.getByRole('menuitem', { name: '审核' })).toBeVisible()
})

test('header names and keyboard actions expose real search and account behavior', async ({ page }) => {
  await login(page)

  for (const name of ['切换侧栏', '搜索页面', '切换全屏', '打开应用菜单', '查看通知', '打开用户菜单']) {
    await expect(page.getByRole('button', { name })).toBeVisible()
  }

  const headerSidebarToggle = page.getByRole('button', { name: '切换侧栏' })
  await headerSidebarToggle.focus()
  await expect(headerSidebarToggle).toBeFocused()
  await headerSidebarToggle.press('Enter')
  await expect(page.locator('.app-sidebar')).toHaveClass(/collapsed/)

  const sidebarToggle = page.getByRole('button', { name: '展开侧栏' })
  await sidebarToggle.focus()
  await sidebarToggle.press('Space')
  await expect(page.locator('.app-sidebar')).not.toHaveClass(/collapsed/)

  const searchButton = page.getByRole('button', { name: '搜索页面' })
  await searchButton.focus()
  await searchButton.press('Enter')
  const search = page.getByRole('textbox', { name: '全局页面搜索' })
  await search.fill('家具销售订单')
  const salesResult = page.getByRole('option', { name: /家具销售订单.*\/sales\/orders/ })
  await expect(salesResult).toBeVisible()
  await salesResult.focus()
  await salesResult.press('Enter')
  await expect(page).toHaveURL(/\/sales\/orders$/)

  await searchButton.focus()
  await searchButton.press('Enter')
  await page.getByRole('textbox', { name: '全局页面搜索' }).fill('不存在的页面')
  await expect(page.getByText('暂无匹配页面')).toBeVisible()

  const notification = page.getByRole('button', { name: '查看通知' })
  await notification.focus()
  await notification.press('Space')
  await expect(page.getByText('暂无通知')).toBeVisible()

  const userMenu = page.getByRole('button', { name: '打开用户菜单' })
  await userMenu.focus()
  await userMenu.press('Enter')
  await expect(page.getByRole('menuitem', { name: '退出登录' })).toBeVisible()
  await page.getByRole('menuitem', { name: '个人信息摘要' }).click()
  await expect(page.getByRole('dialog', { name: '个人信息摘要' })).toContainText('admin')
  await page.getByRole('dialog', { name: '个人信息摘要' }).getByRole('button', { name: '关闭' }).click()

  await userMenu.press('Enter')
  await page.getByRole('menuitem', { name: '修改密码' }).click()
  await expect(page.getByRole('dialog', { name: '修改密码' })).toBeVisible()
})
