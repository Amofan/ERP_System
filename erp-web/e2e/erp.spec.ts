import { expect, test } from '@playwright/test'

async function login(page: import('@playwright/test').Page) {
  await page.goto('/login')
  await page.getByRole('button', { name: '登录' }).click()
  await expect(page).toHaveURL(/dashboard/, { timeout: 15_000 })
}

test('all planned routes render without page errors', async ({ page }) => {
  await login(page)
  const routes = ['/dashboard', '/sales/orders', '/purchase/orders', '/inventory/list', '/catalog/items', '/production/orders', '/production/boms', '/finance/receivables', '/reports/sales', '/customers', '/suppliers', '/system/users']
  const errors: string[] = []
  page.on('pageerror', (error) => errors.push(error.message))
  for (const route of routes) {
    await page.goto(route)
    await expect(page.locator('.app-header')).toBeVisible()
    await expect(page.locator('.app-sidebar')).toBeVisible()
  }
  expect(errors).toEqual([])
})

test('sales page supports query, drawer validation and pagination', async ({ page }) => {
  await login(page)
  await page.goto('/sales/orders')
  await expect(page.getByText('SO2024060001')).toBeVisible()
  await page.getByRole('button', { name: '新增' }).click()
  await expect(page.getByText('新增家具销售订单')).toBeVisible()
  await page.getByRole('button', { name: '保存' }).click()
  await expect(page.getByText('请填写客户')).toBeVisible()
  await page.getByRole('button', { name: '取消' }).click()
  await page.getByPlaceholder('请输入客户/经销商').fill('北京宜居')
  await page.getByRole('button', { name: '查询' }).click()
  await expect(page.locator('.el-table__body tr')).toHaveCount(6)
})

test('desktop and mobile layouts avoid horizontal document overflow', async ({ page }) => {
  await page.setViewportSize({ width: 1600, height: 900 })
  await login(page)
  await expect(page.getByText('本月家具订单额')).toBeVisible()
  await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth <= document.documentElement.clientWidth)).toBe(true)
  await page.screenshot({ path: 'artifacts/dashboard-1600.png', fullPage: true })
  await page.setViewportSize({ width: 1920, height: 1080 })
  await page.screenshot({ path: 'artifacts/dashboard-1920.png', fullPage: true })
  await page.setViewportSize({ width: 390, height: 844 })
  await page.goto('/dashboard')
  await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth <= document.documentElement.clientWidth)).toBe(true)
  await page.screenshot({ path: 'artifacts/dashboard-mobile.png', fullPage: true })
})

test('persisted initial-password requirement opens a non-dismissible password dialog', async ({ page }) => {
  await page.addInitScript(() => {
    localStorage.setItem('erp_token', 'mock-jwt-token')
    localStorage.setItem('erp_user', JSON.stringify({ id: 1, username: 'admin', realName: '张管理员', roles: ['SUPER_ADMIN'], permissions: [] }))
    localStorage.setItem('erp_must_change_password', 'true')
  })
  await page.goto('/dashboard')
  const dialog = page.getByRole('dialog', { name: '首次登录修改密码' })
  await expect(dialog).toBeVisible()
  await expect(dialog.getByRole('button', { name: '取消' })).toHaveCount(0)
  await expect(dialog.locator('.el-dialog__headerbtn')).toHaveCount(0)
})

test('furniture industry views render their visual signals on desktop and mobile', async ({ page }) => {
  await page.setViewportSize({ width: 1600, height: 900 })
  await login(page)
  await expect(page.getByRole('heading', { name: '东兴家具经营看板' })).toBeVisible()
  await expect(page.getByRole('img', { name: '6m家具销售额趋势折线图' })).toBeVisible()
  await expect(page.getByRole('img', { name: '各家具品类销售额占比环形图' })).toBeVisible()
  await page.screenshot({ path: 'artifacts/furniture-dashboard-1600.png', fullPage: false, animations: 'disabled' })

  await page.goto('/sales/orders')
  await page.locator('.el-table__body tr').first().getByText('查看', { exact: true }).click()
  const drawer = page.locator('.el-drawer')
  await expect(drawer.getByText('家具属性', { exact: true })).toBeVisible()
  await expect(drawer.getByText('展示信息，不参与提交', { exact: true })).toBeVisible()
  const productImage = drawer.locator('.furniture-thumbnail img')
  await expect(productImage).toBeVisible()
  expect(await productImage.evaluate((image: HTMLImageElement) => image.complete && image.naturalWidth > 0)).toBe(true)
  await page.screenshot({ path: 'artifacts/furniture-sales-drawer-1600.png', fullPage: false, animations: 'disabled' })
  await drawer.getByRole('button', { name: '关闭' }).click()

  await page.goto('/reports/sales')
  await expect(page.getByRole('heading', { name: '家具销售分析' })).toBeVisible()
  await expect(page.locator('canvas')).toHaveCount(4)
  await page.screenshot({ path: 'artifacts/furniture-report-1600.png', fullPage: false, animations: 'disabled' })

  await page.setViewportSize({ width: 390, height: 844 })
  for (const route of ['/dashboard', '/sales/orders', '/reports/sales']) {
    await page.goto(route)
    await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth <= document.documentElement.clientWidth)).toBe(true)
  }
  await page.goto('/sales/orders')
  await page.locator('.el-table__body tr').first().getByText('查看', { exact: true }).click()
  await expect(page.locator('.furniture-profile')).toBeVisible()
  await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth <= document.documentElement.clientWidth)).toBe(true)
  await page.screenshot({ path: 'artifacts/furniture-sales-drawer-390.png', fullPage: false, animations: 'disabled' })
})
