import { expect, test } from '@playwright/test'

async function login(page: import('@playwright/test').Page) {
  await page.goto('/login')
  await page.getByRole('button', { name: '登录' }).click()
  await expect(page).toHaveURL(/dashboard/, { timeout: 15_000 })
}

test('ten planned routes render without page errors', async ({ page }) => {
  await login(page)
  const routes = ['/dashboard', '/sales/orders', '/purchase/orders', '/inventory/list', '/production/orders', '/finance/receivables', '/reports/sales', '/customers', '/suppliers', '/system/users']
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
  await expect(page.getByText('新增销售订单')).toBeVisible()
  await page.getByRole('button', { name: '保存' }).click()
  await expect(page.getByText('请填写客户')).toBeVisible()
  await page.getByRole('button', { name: '取消' }).click()
  await page.getByPlaceholder('请输入客户名称').fill('北京科技')
  await page.getByRole('button', { name: '查询' }).click()
  await expect(page.locator('.el-table__body tr')).toHaveCount(6)
})

test('desktop and mobile layouts avoid horizontal document overflow', async ({ page }) => {
  await page.setViewportSize({ width: 1600, height: 900 })
  await login(page)
  await expect(page.getByText('销售订单金额')).toBeVisible()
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
