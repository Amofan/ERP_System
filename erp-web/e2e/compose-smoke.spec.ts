import { expect, test, type Page } from '@playwright/test'

type Viewport = { width: number; height: number }

const routes: [string, string][] = [
  ['/dashboard', '本月家具订单额'],
  ['/sales/orders', '家具销售订单'],
  ['/purchase/orders', '原材料采购单'],
  ['/inventory/list', '成品与物料库存'],
  ['/catalog/items', '家具产品与物料'],
  ['/production/orders', '家具生产任务'],
  ['/production/boms', '家具 BOM 管理'],
  ['/finance/receivables', '客户回款管理'],
  ['/reports/sales', '家具订单额'],
  ['/customers', '经销商与定制客户'],
  ['/suppliers', '原料与配件供应商'],
  ['/system/users', '企业组织与权限'],
]

const viewports: Viewport[] = [
  { width: 1600, height: 900 },
  { width: 1920, height: 1080 },
  { width: 390, height: 844 },
]

const appShellSelector = '[data-testid="app-shell"]'

function monitor(page: Page) {
  const issues: string[] = []
  page.on('pageerror', (error) => issues.push(`pageerror: ${error.message}`))
  page.on('console', (message) => {
    if (message.type() === 'error') issues.push(`console: ${message.text()}`)
  })
  page.on('response', (response) => {
    if (response.url().includes('/api/') && response.status() >= 400) {
      issues.push(`api: ${response.status()} ${response.request().method()} ${response.url()}`)
    }
  })
  return issues
}

async function login(page: Page) {
  await page.goto('/')
  await expect(page).toHaveURL(/\/login$/)
  await page.getByPlaceholder('请输入用户名').fill('admin')
  await page.getByPlaceholder('请输入密码').fill('123456')
  await page.getByRole('button', { name: '登录' }).click()
  await expect(page).toHaveURL(/dashboard/)
  await expect(page.getByText('张管理员', { exact: true })).toBeVisible()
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
    return before === canvases.map((canvas) => canvas.toDataURL()).join('|')
  })
}

async function expectAppShell(page: Page) {
  const appShell = page.locator(appShellSelector)
  await expect(appShell).toHaveCount(1)
  await expect(appShell).toBeVisible()
  const clipped = await appShell.evaluate((element) => {
    const box = element.getBoundingClientRect()
    return box.width <= 0 || box.height <= 0 || box.left < -1 || box.right > window.innerWidth + 1
  })
  expect(clipped, 'application shell is clipped horizontally').toBe(false)
}

async function expectNoOverflow(page: Page, route: string) {
  await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth <= document.documentElement.clientWidth)).toBe(true)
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

test('running Compose stack passes the real desktop and mobile acceptance matrix', async ({ page }) => {
  const issues = monitor(page)
  await login(page)

  for (const [route, landmark] of routes) {
    for (const viewport of viewports) {
      await page.setViewportSize(viewport)
      await page.goto(route)
      await expectAppShell(page)
      await expect(page.locator('.app-header')).toBeVisible()
      await expect(page.locator('.app-sidebar')).toBeVisible()
      await expect(page.locator('main')).toContainText(landmark)
      await waitForVisualStability(page)
      await expectNoOverflow(page, route)
    }
  }

  await page.setViewportSize({ width: 1600, height: 900 })
  await page.goto('/dashboard')
  await waitForVisualStability(page)
  await expect(page.locator('.bottom-grid .el-table__body').first().locator('tr').nth(4)).toBeVisible()
  await page.screenshot({ path: 'artifacts/compose-dashboard-1600.png', fullPage: false, animations: 'disabled' })

  await page.goto('/reports/sales')
  await waitForVisualStability(page)
  await expect(page.getByRole('img', { name: '月度家具销售额与成本趋势组合图' })).toBeVisible()
  await expect(page.locator('canvas')).toHaveCount(4)
  const painted = await page.locator('canvas').evaluateAll((canvases) => canvases.map((node) => {
    const canvas = node as HTMLCanvasElement
    const context = canvas.getContext('2d')
    if (!context) return 0
    const pixels = context.getImageData(0, 0, canvas.width, canvas.height).data
    let count = 0
    for (let index = 3; index < pixels.length; index += 16) if (pixels[index] > 0) count++
    return count
  }))
  expect(painted.every((count) => count > 100)).toBe(true)
  await page.screenshot({ path: 'artifacts/compose-reports-1600.png', fullPage: false, animations: 'disabled' })

  await page.setViewportSize({ width: 390, height: 844 })
  await waitForVisualStability(page)
  await expectNoOverflow(page, '/reports/sales')
  const mobileTableLayout = await page.locator('.report-table').evaluate((container) => {
    const table = container.querySelector('.el-table')
    const valueCell = container.querySelector('.el-table__body .cell')
    return {
      containerScrolls: container.scrollWidth > container.clientWidth,
      tableWidth: table?.getBoundingClientRect().width ?? 0,
      whiteSpace: valueCell ? getComputedStyle(valueCell).whiteSpace : '',
    }
  })
  expect(mobileTableLayout.containerScrolls).toBe(true)
  expect(mobileTableLayout.tableWidth).toBeGreaterThanOrEqual(760)
  expect(mobileTableLayout.whiteSpace).toBe('nowrap')
  await page.screenshot({ path: 'artifacts/compose-reports-390.png', fullPage: false, animations: 'disabled' })
  expect(issues).toEqual([])
})
