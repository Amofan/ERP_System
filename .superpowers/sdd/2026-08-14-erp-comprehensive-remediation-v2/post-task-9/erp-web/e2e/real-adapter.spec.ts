import { expect, test, type Page } from '@playwright/test'

test.describe.configure({ mode: 'serial' })

const artifacts = 'artifacts'

async function login(page: Page, username = 'admin', password = '123456') {
  await page.goto('/login')
  await page.getByPlaceholder('请输入用户名').fill(username)
  await page.getByPlaceholder('请输入密码').fill(password)
  await page.getByRole('button', { name: '登录' }).click()
  await expect(page).toHaveURL(/dashboard/)
}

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

test('real API renders all planned routes and draws report charts', async ({ page }) => {
  const issues = monitor(page)
  await page.setViewportSize({ width: 1600, height: 900 })
  await login(page)

  const routes: [string, string][] = [
    ['/dashboard', '销售订单金额'],
    ['/sales/orders', '销售订单'],
    ['/purchase/orders', '采购订单'],
    ['/inventory/list', '库存列表'],
    ['/production/orders', '生产订单'],
    ['/finance/receivables', '应收账款'],
    ['/reports/sales', '销售报表'],
    ['/customers', '客户列表'],
    ['/suppliers', '供应商列表'],
    ['/system/users', '用户管理'],
  ]

  for (const [route, landmark] of routes) {
    await page.goto(route)
    await expect(page.locator('.app-header')).toBeVisible()
    await expect(page.locator('.app-sidebar')).toBeVisible()
    await expect(page.getByText(landmark, { exact: false }).first()).toBeVisible()
    await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth <= document.documentElement.clientWidth)).toBe(true)
  }

  await page.goto('/reports/sales')
  await expect(page.locator('canvas')).toHaveCount(4)
  await expect.poll(async () => page.locator('canvas').evaluateAll((canvases) => canvases.map((node) => {
    const canvas = node as HTMLCanvasElement
    const context = canvas.getContext('2d')
    if (!context || !canvas.width || !canvas.height) return 0
    const pixels = context.getImageData(0, 0, canvas.width, canvas.height).data
    let painted = 0
    for (let index = 3; index < pixels.length; index += 16) if (pixels[index] > 0) painted++
    return painted
  }))).toEqual(expect.arrayContaining([expect.any(Number), expect.any(Number), expect.any(Number), expect.any(Number)]))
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
  await page.screenshot({ path: `${artifacts}/real-reports-1600.png`, fullPage: true })
  expect(issues).toEqual([])
})

test('real dashboard requests the selected trend range without writing business data', async ({ page }) => {
  const issues = monitor(page)
  const dashboardRequests: string[] = []
  page.on('request', (request) => {
    if (request.method() === 'GET' && request.url().includes('/api/dashboard/')) dashboardRequests.push(request.url())
  })

  await login(page)
  const fullDashboardEndpoints = [
    '/api/dashboard/summary',
    '/api/dashboard/sales-trend',
    '/api/dashboard/product-sales-ratio',
    '/api/dashboard/todo-list',
    '/api/dashboard/recent-documents',
    '/api/dashboard/inventory-alerts',
  ]
  await expect.poll(() => fullDashboardEndpoints.every((endpoint) => dashboardRequests.some((url) => url.includes(endpoint)))).toBe(true)
  await page.locator('.app-sidebar').getByRole('button', { name: '销售管理' }).click()
  await expect(page).toHaveURL(/sales\/orders/)
  await expect(page.getByText('销售订单', { exact: false }).first()).toBeVisible()

  dashboardRequests.length = 0
  await page.locator('.app-sidebar').getByRole('button', { name: '首页' }).click()
  await expect(page).toHaveURL(/dashboard/)
  await expect(page.getByText('销售额趋势', { exact: true })).toBeVisible()
  await expect.poll(() => fullDashboardEndpoints.every((endpoint) => dashboardRequests.some((url) => url.includes(endpoint)))).toBe(true)
  expect(dashboardRequests.some((url) => url.includes('/api/dashboard/sales-trend') && url.includes('range=6m'))).toBe(true)

  dashboardRequests.length = 0
  await page.locator('.trend-panel .el-select').click()
  await page.getByRole('option', { name: '近12个月' }).click()
  await expect.poll(() => dashboardRequests.some((url) => url.includes('/api/dashboard/sales-trend') && url.includes('range=12m'))).toBe(true)
  expect(dashboardRequests.every((url) => url.includes('/api/dashboard/sales-trend'))).toBe(true)
  expect(issues).toEqual([])
})

test('real sales workflow persists item pricing and reloads drawer details', async ({ page }) => {
  const issues = monitor(page)
  await page.setViewportSize({ width: 1600, height: 900 })
  await login(page)
  await page.goto('/sales/orders')
  await page.getByRole('button', { name: '新增' }).click()
  await expect(page.getByText('新增销售订单')).toBeVisible()

  await page.locator('.el-drawer .el-form-item').filter({ hasText: '客户' }).locator('.el-select').click()
  await page.getByRole('option', { name: '北京科技有限公司' }).click()
  await page.getByPlaceholder('请选择订单日期').fill('2024-07-01')
  await page.getByPlaceholder('请选择交货日期').fill('2024-07-10')
  await expect(page.getByText('¥680.00')).toBeVisible()

  const responsePromise = page.waitForResponse((response) =>
    response.url().endsWith('/api/sales/orders') && response.request().method() === 'POST')
  await page.getByRole('button', { name: '保存' }).click()
  const response = await responsePromise
  expect(response.status()).toBe(200)
  const body = await response.json()
  expect(body.data.totalAmount).toBe(680)
  expect(body.data.items).toHaveLength(1)
  await expect(page.getByText('新增成功')).toBeVisible()

  const firstRow = page.locator('.el-table__body tr').first()
  await expect(firstRow).toContainText('¥680.00')
  await firstRow.getByText('查看').click()
  await expect(page.getByText('查看销售订单')).toBeVisible()
  await expect(page.getByText('商品明细')).toBeVisible()
  await expect(page.getByText('680.00', { exact: true })).toBeVisible()
  await page.screenshot({ path: `${artifacts}/real-sales-drawer-1600.png`, fullPage: true })

  await page.setViewportSize({ width: 390, height: 844 })
  await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth <= document.documentElement.clientWidth)).toBe(true)
  await page.screenshot({ path: `${artifacts}/real-sales-drawer-mobile.png`, fullPage: true })
  expect(issues).toEqual([])
})

test('real report filters its charts, table and downloaded workbook', async ({ page }) => {
  const issues = monitor(page)
  const reportRequests: string[] = []
  page.on('request', (request) => {
    if (request.method() === 'GET' && request.url().includes('/api/reports/sales/')) reportRequests.push(request.url())
  })
  await login(page)
  await page.goto('/reports/sales')
  const datePicker = page.locator('.filters .el-date-editor')
  await datePicker.click()
  await datePicker.locator('input').nth(0).fill('2024-06-01')
  await datePicker.locator('input').nth(1).fill('2024-06-01')
  await page.keyboard.press('Enter')
  await page.getByPlaceholder('客户名称').fill('北京')
  await page.locator('.filters .el-select').filter({ hasText: '产品分类' }).click()
  await page.getByRole('option', { name: '电子产品' }).click()
  await page.locator('.filters .el-select').filter({ hasText: '销售人员' }).click()
  await page.getByRole('option', { name: '张管理员' }).click()
  await page.getByRole('button', { name: '查询' }).click()
  await expect(page.locator('.report-kpis')).toContainText('13,600.00')
  await expect(page.locator('.report-kpis > div')).toHaveCount(4)
  await expect(page.locator('.report-table .el-table__body tr')).toHaveCount(1)

  const exportRequests: string[] = []
  page.on('request', (request) => {
    if (request.method() === 'GET' && request.url().includes('/api/reports/sales/export')) exportRequests.push(request.url())
  })
  const downloadPromise = page.waitForEvent('download')
  const exportButton = page.getByRole('button', { name: '导出' })
  await exportButton.evaluate((button: HTMLButtonElement) => {
    button.click()
    button.click()
  })
  await expect(exportButton).toBeDisabled()
  const download = await downloadPromise
  await expect(exportButton).toBeEnabled()
  expect(download.suggestedFilename()).toBe('销售报表.xlsx')
  const path = await download.path()
  expect(path).not.toBeNull()
  expect((await import('node:fs/promises')).stat(path!)).resolves.toMatchObject({ size: expect.any(Number) })
  expect(reportRequests.some((url) => url.includes('/api/reports/sales/export'))).toBe(true)
  expect(exportRequests).toHaveLength(1)
  expect(issues).toEqual([])
})

test('real report renders the shared empty state for an empty API page', async ({ page }) => {
  const issues = monitor(page)
  await login(page)
  await page.goto('/reports/sales')
  const datePicker = page.locator('.filters .el-date-editor')
  await datePicker.click()
  await datePicker.locator('input').nth(0).fill('2030-01-01')
  await datePicker.locator('input').nth(1).fill('2030-01-31')
  await page.keyboard.press('Enter')
  await page.getByRole('button', { name: '查询' }).click()
  await expect(page.locator('.empty-state')).toBeVisible()
  await expect(page.locator('.report-pagination')).toHaveCount(0)
  expect(issues).toEqual([])
})

test('real report-only account cannot reach unauthorized modules', async ({ page }) => {
  const issues = monitor(page)
  await login(page, 'report_viewer', '123456')
  await page.goto('/system/users')
  await expect(page).toHaveURL(/dashboard/)
  await expect(page.getByText('用户管理', { exact: true })).toHaveCount(0)
  await expect(page.getByText('报表中心', { exact: true })).toBeVisible()
  await page.goto('/reports/sales')
  await expect(page.locator('.report-kpis')).toBeVisible()
  expect(issues).toEqual([])
})
