import { expect, test, type Locator, type Page } from '@playwright/test'

async function login(page: Page) {
  await page.goto('/login')
  await page.getByRole('button', { name: '登录' }).click()
  await expect(page).toHaveURL(/dashboard/, { timeout: 15_000 })
}

const field = (drawer: Locator, label: string) => drawer.locator('.el-form-item').filter({ hasText: label }).first()

test('catalog filters, creates and presents stable desktop and mobile layouts', async ({ page }) => {
  const sku = `E2E-FG-${Date.now()}`
  await page.setViewportSize({ width: 1600, height: 900 })
  await login(page)
  await page.goto('/catalog/items')
  await expect(page.getByRole('heading', { name: '家具产品与物料' })).toBeVisible()
  await expect(page.locator('.el-table__body')).toContainText('云栖布艺沙发')
  await page.locator('.el-table__body tr').filter({ hasText: 'P1001' }).first().getByRole('button', { name: '查看' }).filter({ visible: true }).click()
  await expect(page.getByText('产品与物料详情', { exact: true })).toBeVisible()
  await page.locator('.el-drawer').getByRole('button', { name: '关闭' }).click()
  await expect(page.locator('.el-drawer')).toBeHidden()

  await page.getByPlaceholder('SKU').fill('P1001')
  await page.getByRole('button', { name: '查询' }).click()
  await expect(page.locator('.el-table__body tr')).toHaveCount(1)
  await expect(page.locator('.el-table__body tr').first()).toContainText('云栖布艺沙发')
  await page.getByRole('button', { name: '重置' }).click()

  await page.getByRole('button', { name: '新增产品/物料' }).click()
  const drawer = page.locator('.el-drawer')
  await expect(drawer.getByText('新增产品/物料', { exact: true })).toBeVisible()
  await drawer.getByRole('button', { name: '保存' }).click()
  await expect(page.getByText('请填写 SKU、名称和单位')).toBeVisible()
  await field(drawer, 'SKU').locator('input').fill(sku)
  await field(drawer, '名称').locator('input').fill('E2E 模块沙发')
  await field(drawer, '类别').locator('input').fill('客厅家具')
  await field(drawer, '计量单位').locator('input').fill('套')
  await field(drawer, '产品型号').locator('input').fill('E2E-SF-01')
  await field(drawer, '产品系列').locator('input').fill('E2E 系列')
  await field(drawer, '规格尺寸').locator('input').fill('2000 x 900 x 850 mm')
  await field(drawer, '图片地址').locator('input').fill('/furniture-placeholder.svg')
  await page.screenshot({ path: 'artifacts/catalog-editor-1600.png', fullPage: false, animations: 'disabled' })
  await drawer.getByRole('button', { name: '保存' }).click()
  await expect(page.getByText('新增成功')).toBeVisible()
  await expect(drawer).toBeHidden()
  await expect(page.locator('.el-table__body')).toContainText(sku)

  const createdRow = page.locator('.el-table__body tr').filter({ hasText: sku }).first()
  await createdRow.getByRole('button', { name: '查看' }).filter({ visible: true }).click()
  await expect(page.getByText('产品与物料详情', { exact: true })).toBeVisible()

  await page.setViewportSize({ width: 390, height: 844 })
  await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth <= document.documentElement.clientWidth)).toBe(true)
  await expect(page.getByText('库存变化需通过入库或出库操作完成。')).toBeVisible()
  await page.screenshot({ path: 'artifacts/catalog-detail-390.png', fullPage: false, animations: 'disabled' })
})
