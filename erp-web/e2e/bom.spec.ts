import { expect, test, type Locator, type Page } from '@playwright/test'

async function login(page: Page) {
  await page.goto('/login')
  await page.getByRole('button', { name: '登录' }).click()
  await expect(page).toHaveURL(/dashboard/, { timeout: 15_000 })
}

const field = (drawer: Locator, label: string) => drawer.locator('.el-form-item').filter({ hasText: label }).first()

test('BOM draft can be created, activated and inspected on both target viewports', async ({ page }) => {
  test.setTimeout(45_000)
  const version = `E2E-${Date.now()}`
  await page.setViewportSize({ width: 1600, height: 900 })
  await login(page)
  await page.goto('/production/boms')
  await expect(page.getByRole('heading', { name: '家具 BOM 管理' })).toBeVisible()
  await page.screenshot({ path: 'artifacts/bom-list-1600.png', fullPage: false, animations: 'disabled' })

  await page.getByRole('button', { name: '新建 BOM' }).click()
  const drawer = page.locator('.el-drawer')
  await field(drawer, '成品家具').locator('.el-select').click()
  await page.getByRole('option').filter({ hasText: 'P1001 云栖布艺沙发' }).click()
  await field(drawer, '版本号').locator('input').fill(version)
  await drawer.getByRole('button', { name: '添加物料' }).click()
  const materialRow = drawer.locator('.material-row').first()
  await materialRow.locator('.el-select').click()
  await page.getByRole('option').filter({ hasText: 'P1004 白蜡木板材' }).click()
  await expect(materialRow.locator('input').last()).toHaveValue('张')
  await page.screenshot({ path: 'artifacts/bom-editor-1600.png', fullPage: false, animations: 'disabled' })
  await drawer.getByRole('button', { name: '保存草稿' }).click()
  await expect(page.getByText('BOM 草稿已保存')).toBeVisible()

  const row = page.locator('.el-table__body tr').filter({ hasText: version }).first()
  await expect(row).toContainText('DRAFT')
  await row.getByRole('button', { name: '启用' }).click()
  await expect(page.getByRole('dialog', { name: '启用 BOM' })).toContainText('同成品旧有效版本会自动归档')
  await page.getByRole('dialog', { name: '启用 BOM' }).getByRole('button', { name: 'OK' }).click()
  await expect(page.getByText('启用成功')).toBeVisible()
  await expect(page.locator('.el-table__body tr').filter({ hasText: version }).first()).toContainText('ACTIVE')

  await page.setViewportSize({ width: 390, height: 844 })
  await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth <= document.documentElement.clientWidth)).toBe(true)
  const mobileRow = page.locator('.el-table__body tr').filter({ hasText: version }).first()
  await mobileRow.getByRole('button', { name: '查看' }).click()
  await expect(page.getByText('启用版本只读')).toBeVisible()
  await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth <= document.documentElement.clientWidth)).toBe(true)
  await page.screenshot({ path: 'artifacts/bom-detail-390.png', fullPage: false, animations: 'disabled' })
})
