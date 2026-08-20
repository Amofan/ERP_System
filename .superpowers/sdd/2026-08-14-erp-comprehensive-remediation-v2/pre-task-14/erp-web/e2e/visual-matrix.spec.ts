import { expect, test } from '@playwright/test'

const pages: [string, string, string][] = [
  ['/dashboard', '销售订单金额', 'dashboard'],
  ['/sales/orders', '销售订单', 'sales-orders'],
  ['/purchase/orders', '采购订单', 'purchase-orders'],
  ['/inventory/list', '库存列表', 'inventory-list'],
  ['/production/orders', '生产订单', 'production-orders'],
  ['/finance/receivables', '应收账款', 'finance-receivables'],
  ['/reports/sales', '销售报表', 'reports-sales'],
  ['/customers', '客户列表', 'customers'],
  ['/suppliers', '供应商列表', 'suppliers'],
  ['/system/users', '用户管理', 'system-users'],
]

async function login(page: import('@playwright/test').Page) {
  await page.goto('/login')
  await page.getByRole('button', { name: '登录' }).click()
  await expect(page).toHaveURL(/dashboard/, { timeout: 15_000 })
}

async function waitForVisualStability(page: import('@playwright/test').Page) {
  await expect(page.locator('.el-loading-mask')).toHaveCount(0)
  await page.evaluate(async () => {
    await Promise.all(document.getAnimations().map((animation) => animation.finished.catch(() => undefined)))
    await new Promise<void>((resolve) => requestAnimationFrame(() => requestAnimationFrame(() => resolve())))
  })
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

async function expectNoLocalClipping(page: import('@playwright/test').Page, route: string) {
  const clipped = await page.evaluate((currentRoute) => {
    const failures: string[] = []
    const inside = (child: Element, parent: Element, label: string) => {
      const childBox = child.getBoundingClientRect()
      const parentBox = parent.getBoundingClientRect()
      if (childBox.left < parentBox.left - 1 || childBox.right > parentBox.right + 1 || childBox.bottom > parentBox.bottom + 1) {
        failures.push(label)
      }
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

test('10 planned pages render stable desktop and mobile visual matrix', async ({ page }) => {
  test.setTimeout(90_000)
  const issues: string[] = []
  page.on('pageerror', (error) => issues.push(`pageerror: ${error.message}`))
  page.on('console', (message) => { if (message.type() === 'error') issues.push(`console: ${message.text()}`) })
  await login(page)

  for (const [route, landmark, name] of pages) {
    await page.setViewportSize({ width: 1600, height: 900 })
    await page.goto(route)
    await expect(page.locator('.app-header')).toBeVisible()
    await expect(page.locator('.app-sidebar')).toBeVisible()
    await expect(page.getByText(landmark, { exact: false }).first()).toBeVisible()
    await waitForVisualStability(page)
    await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth <= document.documentElement.clientWidth)).toBe(true)
    await expectNoLocalClipping(page, route)
    await page.screenshot({ path: `artifacts/matrix-${name}-1600.png`, fullPage: true })

    await page.setViewportSize({ width: 390, height: 844 })
    await waitForVisualStability(page)
    await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth <= document.documentElement.clientWidth)).toBe(true)
    await expectNoLocalClipping(page, route)
    if (route !== '/dashboard' && route !== '/reports/sales') {
      await expect(page.getByRole('columnheader', { name: '操作' })).toHaveCSS('width', /^(?:[1-9]\d|1[01]\d|120)px$/)
    }
    await page.screenshot({ path: `artifacts/matrix-${name}-390.png`, fullPage: true })
  }

  expect(issues).toEqual([])
})

test('dashboard links and charts expose meaningful destinations and names', async ({ page }) => {
  await login(page)
  await waitForVisualStability(page)

  const moreLinks = page.getByRole('link', { name: '更多' })
  await expect(moreLinks).toHaveCount(3)
  await expect(moreLinks.nth(0)).toHaveAttribute('href', '/sales/orders')
  await expect(moreLinks.nth(1)).toHaveAttribute('href', '/sales/orders')
  await expect(moreLinks.nth(2)).toHaveAttribute('href', '/inventory/list')
  await expect(page.getByRole('img', { name: '6m销售额趋势折线图' })).toBeVisible()
  await expect(page.getByRole('img', { name: '各产品类别销售额占比环形图' })).toBeVisible()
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

  const search = page.getByRole('textbox', { name: '全局页面搜索' })
  await search.fill('销售订单')
  const salesResult = page.getByRole('option', { name: /销售订单.*\/sales\/orders/ })
  await expect(salesResult).toBeVisible()
  await salesResult.focus()
  await salesResult.press('Enter')
  await expect(page).toHaveURL(/\/sales\/orders$/)

  await search.fill('不存在的页面')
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
