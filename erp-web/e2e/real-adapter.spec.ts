import { expect, test, type Locator, type Page } from '@playwright/test'
import { loginAs, monitorUnexpectedIssues, uniqueName } from './fixtures/real-api'

test.describe.configure({ mode: 'serial' })

const artifacts = 'artifacts'

type ApiEnvelope<T> = { code: number; message: string; data: T }

const rowContaining = (page: Page, value: string) => page.locator('.el-table__body tr').filter({ hasText: value }).first()
const drawerField = (page: Page, label: string) => page.locator('.el-drawer .el-form-item').filter({ hasText: label }).first()

async function selectDrawerOption(page: Page, label: string, option: string) {
  await drawerField(page, label).locator('.el-select').click()
  await page.getByRole('option', { name: option, exact: true }).click()
}

async function fillDrawerField(page: Page, label: string, value: string | number) {
  const input = drawerField(page, label).locator('input, textarea').last()
  await input.fill(String(value))
}

async function browserApi<T>(page: Page, path: string, method = 'GET', body?: Record<string, unknown>) {
  return page.evaluate(async ({ path, method, body }) => {
    const token = localStorage.getItem('erp_token')
    const response = await fetch(path, {
      method,
      headers: { Authorization: `Bearer ${token}`, ...(body ? { 'Content-Type': 'application/json' } : {}) },
      body: body ? JSON.stringify(body) : undefined,
    })
    const payload = await response.json() as ApiEnvelope<unknown>
    return { status: response.status, payload }
  }, { path, method, body }) as Promise<{ status: number; payload: ApiEnvelope<T> }>
}

async function confirmRowAction(page: Page, row: Locator, label: string) {
  const openMenuAction = page.locator('.el-dropdown-menu:visible').getByRole('menuitem', { name: label, exact: true })
  if (await openMenuAction.count()) await openMenuAction.click()
  else {
    const direct = row.getByRole('button', { name: label, exact: true })
    if (await direct.count()) await direct.click()
    else {
      await row.getByRole('button', { name: '更多', exact: true }).click()
      await page.locator('.el-dropdown-menu:visible').getByRole('menuitem', { name: label, exact: true }).click()
    }
  }
  await expect(page.getByText(`确定${label}该记录吗？`, { exact: true })).toBeVisible()
  await page.getByRole('dialog', { name: '操作确认' }).getByRole('button', { name: 'OK', exact: true }).click()
  await expect(page.getByText(`${label}成功`, { exact: true })).toBeVisible()
}

async function assertProductionState(page: Page, productName: string, status: string, directActions: string[], workflowActions: string[]) {
  await page.reload()
  const row = rowContaining(page, productName)
  await expect(row).toBeVisible()
  await expect(row.getByText(status, { exact: true })).toBeVisible()
  for (const label of ['编辑', '删除']) {
    await expect(row.getByRole('button', { name: label, exact: true })).toHaveCount(directActions.includes(label) ? 1 : 0)
  }
  if (!workflowActions.length) {
    await expect(row.getByRole('button', { name: '更多', exact: true })).toHaveCount(0)
    return row
  }
  await row.getByRole('button', { name: '更多', exact: true }).click()
  const visibleItems = page.locator('.el-dropdown-menu:visible').getByRole('menuitem')
  await expect(visibleItems).toHaveCount(workflowActions.length)
  expect((await visibleItems.allTextContents()).map((text) => text.trim()).sort()).toEqual([...workflowActions].sort())
  return row
}

test('real API renders all planned routes and draws report charts', async ({ page }) => {
  const monitor = monitorUnexpectedIssues(page)
  await page.setViewportSize({ width: 1600, height: 900 })
  await loginAs(page, 'admin')

  const routes: [string, string][] = [
    ['/dashboard', '本月销售订单额'],
    ['/sales/orders', '销售订单'],
    ['/purchase/orders', '采购订单'],
    ['/inventory/list', '库存管理'],
    ['/catalog/items', '产品与物料'],
    ['/production/orders', '生产任务'],
    ['/production/boms', 'BOM管理'],
    ['/finance/receivables', '应收管理'],
    ['/reports/sales', '销售分析'],
    ['/customers', '客户管理'],
    ['/suppliers', '供应商管理'],
    ['/system/users', '用户与权限'],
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
  monitor.assertClean()
})

test('real product and BOM foundation persists contracts and rejects sales materials', async ({ page }) => {
  const monitor = monitorUnexpectedIssues(page)
  const suffix = Date.now().toString(36).toUpperCase()
  await loginAs(page, 'admin')

  const finishedPayload = {
    sku: `E2E-FG-${suffix}`,
    productName: `E2E 成品 ${suffix}`,
    itemType: 'FINISHED_GOOD',
    category: '电气设备',
    modelCode: `MODEL-${suffix}`,
    seriesName: 'E2E 系列',
    material: '白蜡木 + 棉麻',
    color: '烟灰蓝',
    specification: '2000 x 900 x 850 mm',
    unit: '套',
    unitCost: 2200,
    warningThreshold: 5,
    imageUrl: '/product-placeholder.svg',
    rowVersion: 0,
  }
  const createdFinished = await browserApi<{ id: number; rowVersion: number }>(page, '/api/inventory/items', 'POST', finishedPayload)
  expect(createdFinished.status).toBe(200)
  const finishedId = createdFinished.payload.data.id

  const updatedFinished = await browserApi<{ productName: string; rowVersion: number }>(page, `/api/inventory/items/${finishedId}`, 'PUT', {
    ...finishedPayload,
    productName: `${finishedPayload.productName} 已更新`,
    rowVersion: createdFinished.payload.data.rowVersion,
  })
  expect(updatedFinished.status).toBe(200)
  expect(updatedFinished.payload.data.productName).toContain('已更新')
  expect(updatedFinished.payload.data.rowVersion).toBe(1)

  const materialPayload = {
    sku: `E2E-MAT-${suffix}`,
    productName: `E2E 板材 ${suffix}`,
    itemType: 'RAW_MATERIAL',
    category: '金属材料',
    modelCode: '',
    seriesName: '',
    material: '白橡木',
    color: '',
    specification: '2440 x 1220 x 18 mm',
    unit: '张',
    unitCost: 320,
    warningThreshold: 20,
    imageUrl: '',
    rowVersion: 0,
  }
  const createdMaterial = await browserApi<{ id: number }>(page, '/api/inventory/items', 'POST', materialPayload)
  expect(createdMaterial.status).toBe(200)
  const materialId = createdMaterial.payload.data.id

  const createdBom = await browserApi<{ id: number; status: string }>(page, '/api/boms', 'POST', {
    finishedItemId: finishedId,
    versionNo: 'V1',
    effectiveDate: '2026-09-01',
    remark: 'real adapter E2E',
    rowVersion: 0,
    items: [{ materialItemId: materialId, quantity: 2.5, lossRate: 3, unit: '张', sequenceNo: 1 }],
  })
  expect(createdBom.status).toBe(200)
  expect(createdBom.payload.data.status).toBe('DRAFT')
  const activated = await browserApi<{ status: string }>(page, `/api/boms/${createdBom.payload.data.id}/activate`, 'POST', {})
  expect(activated.status).toBe(200)
  expect(activated.payload.data.status).toBe('ACTIVE')
  const active = await browserApi<{ id: number; status: string }>(page, `/api/boms/products/${finishedId}/active`)
  expect(active.payload.data).toMatchObject({ id: createdBom.payload.data.id, status: 'ACTIVE' })

  const rejectedSale = await monitor.expectApiError(
    { method: 'POST', path: '/api/sales/orders', status: 400 },
    () => browserApi<null>(page, '/api/sales/orders', 'POST', {
      customerId: 1,
      orderDate: '2026-08-17',
      deliveryDate: '2026-08-20',
      items: [{ itemId: materialId, quantity: 1, unitPrice: 100, discount: 100 }],
    }),
  )
  expect(rejectedSale.payload.message).toBe('销售订单只能选择启用的成品')

  await page.goto('/catalog/items')
  await page.getByPlaceholder('SKU').fill(finishedPayload.sku)
  await page.getByRole('button', { name: '查询' }).click()
  await expect(rowContaining(page, finishedPayload.sku)).toContainText('已更新')
  await page.goto('/production/boms')
  await expect(rowContaining(page, finishedPayload.productName)).toContainText('ACTIVE')
  monitor.assertClean()
})

test('real BOM stale update returns 409 and preserves the open draft editor', async ({ page }) => {
  const monitor = monitorUnexpectedIssues(page)
  const suffix = uniqueName('BOM-STALE')
  const versionNo = `V-${Date.now().toString(36).toUpperCase()}`
  const finishedPayload = {
    sku: `E2E-STALE-FG-${suffix}`,
    productName: `E2E 冲突成品 ${suffix}`,
    itemType: 'FINISHED_GOOD',
    category: '测试分类',
    modelCode: `STALE-${suffix}`,
    seriesName: '冲突回归',
    material: '',
    color: '',
    specification: '1000 x 800 x 600 mm',
    unit: '套',
    unitCost: 1000,
    warningThreshold: 1,
    imageUrl: '',
    rowVersion: 0,
  }
  const materialPayload = {
    sku: `E2E-STALE-MAT-${suffix}`,
    productName: `E2E 冲突物料 ${suffix}`,
    itemType: 'RAW_MATERIAL',
    category: '测试材料',
    modelCode: '',
    seriesName: '',
    material: '',
    color: '',
    specification: '1000 x 20 mm',
    unit: '米',
    unitCost: 10,
    warningThreshold: 1,
    imageUrl: '',
    rowVersion: 0,
  }

  await loginAs(page, 'admin')
  const createdFinished = await browserApi<{ id: number }>(page, '/api/inventory/items', 'POST', finishedPayload)
  expect(createdFinished.status).toBe(200)
  const createdMaterial = await browserApi<{ id: number }>(page, '/api/inventory/items', 'POST', materialPayload)
  expect(createdMaterial.status).toBe(200)

  const createdBom = await browserApi<{ id: number; rowVersion: number }>(page, '/api/boms', 'POST', {
    finishedItemId: createdFinished.payload.data.id,
    versionNo,
    effectiveDate: '2026-09-01',
    remark: '初始草稿',
    rowVersion: 0,
    items: [{ materialItemId: createdMaterial.payload.data.id, quantity: 2.5, lossRate: 3, unit: '米', sequenceNo: 1 }],
  })
  expect(createdBom.status).toBe(200)

  await page.goto('/production/boms')
  const row = rowContaining(page, versionNo)
  await expect(row).toBeVisible()
  await row.getByRole('button', { name: '编辑', exact: true }).click()
  const drawer = page.locator('.el-drawer:visible')
  await expect(drawer).toBeVisible()

  const editedVersion = `${versionNo}-LOCAL`
  const editedRemark = '保留本地编辑内容'
  const materialRow = drawer.locator('.material-row').first()
  await fillDrawerField(page, '版本号', editedVersion)
  await fillDrawerField(page, '备注', editedRemark)
  await materialRow.locator('.el-input-number input').first().fill('4.25')
  await expect(materialRow.locator('.el-input-number input').first()).toHaveValue('4.25')

  const advanced = await browserApi<{ rowVersion: number }>(page, `/api/boms/${createdBom.payload.data.id}`, 'PUT', {
    finishedItemId: createdFinished.payload.data.id,
    versionNo,
    effectiveDate: '2026-09-01',
    remark: '服务端已推进版本',
    rowVersion: createdBom.payload.data.rowVersion,
    items: [{ materialItemId: createdMaterial.payload.data.id, quantity: 2.5, lossRate: 3, unit: '米', sequenceNo: 1 }],
  })
  expect(advanced.status).toBe(200)
  expect(advanced.payload.data.rowVersion).toBe(createdBom.payload.data.rowVersion + 1)

  const stale = await monitor.expectApiError(
    { method: 'PUT', path: `/api/boms/${createdBom.payload.data.id}`, status: 409 },
    async () => {
      const response = page.waitForResponse((candidate) =>
        candidate.url().endsWith(`/api/boms/${createdBom.payload.data.id}`) && candidate.request().method() === 'PUT')
      await drawer.getByRole('button', { name: '保存草稿', exact: true }).click()
      return response
    },
  )
  const stalePayload = await stale.json() as ApiEnvelope<null>
  expect(stalePayload.message).toBe('BOM 已被其他用户修改，请刷新后重试')
  await expect(page.locator('.el-message__content').filter({ hasText: 'BOM 已被其他用户修改，请刷新后重试' }).last()).toBeVisible()
  await expect(drawer).toBeVisible()
  await expect(drawerField(page, '版本号').locator('input')).toHaveValue(editedVersion)
  await expect(drawerField(page, '备注').locator('textarea')).toHaveValue(editedRemark)
  await expect(materialRow.locator('.el-input-number input').first()).toHaveAttribute('aria-valuenow', '4.25')
  await expect(materialRow.locator('.el-input-number input').first()).toHaveValue('4.2500')
  monitor.assertClean()
})

test('real dashboard requests the selected trend range without writing business data', async ({ page }) => {
  const monitor = monitorUnexpectedIssues(page)
  const dashboardRequests: string[] = []
  page.on('request', (request) => {
    if (request.method() === 'GET' && request.url().includes('/api/dashboard/')) dashboardRequests.push(request.url())
  })

  await loginAs(page, 'admin')
  const fullDashboardEndpoints = [
    '/api/dashboard/summary',
    '/api/dashboard/sales-trend',
    '/api/dashboard/product-sales-ratio',
    '/api/dashboard/todo-list',
    '/api/dashboard/recent-documents',
    '/api/dashboard/inventory-alerts',
  ]
  await expect.poll(() => fullDashboardEndpoints.every((endpoint) => dashboardRequests.some((url) => url.includes(endpoint)))).toBe(true)
  await page.locator('.app-sidebar').getByRole('button', { name: '销售订单' }).click()
  await expect(page).toHaveURL(/sales\/orders/)
  await expect(page.getByText('销售订单', { exact: false }).first()).toBeVisible()

  dashboardRequests.length = 0
  await page.locator('.app-sidebar').getByRole('button', { name: '经营看板' }).click()
  await expect(page).toHaveURL(/dashboard/)
  await expect(page.getByText('销售趋势', { exact: true })).toBeVisible()
  await expect.poll(() => fullDashboardEndpoints.every((endpoint) => dashboardRequests.some((url) => url.includes(endpoint)))).toBe(true)
  expect(dashboardRequests.some((url) => url.includes('/api/dashboard/sales-trend') && url.includes('range=6m'))).toBe(true)

  dashboardRequests.length = 0
  await page.locator('.trend-panel .el-select').click()
  await page.getByRole('option', { name: '近12个月' }).click()
  await expect.poll(() => dashboardRequests.some((url) => url.includes('/api/dashboard/sales-trend') && url.includes('range=12m'))).toBe(true)
  expect(dashboardRequests.every((url) => url.includes('/api/dashboard/sales-trend'))).toBe(true)
  monitor.assertClean()
})

test('real sales workflow persists item pricing and reloads drawer details', async ({ page }) => {
  const monitor = monitorUnexpectedIssues(page)
  await page.setViewportSize({ width: 1600, height: 900 })
  await loginAs(page, 'admin')
  await page.goto('/sales/orders')
  await page.getByRole('button', { name: '新增' }).click()
  await expect(page.getByText('新增销售订单')).toBeVisible()

  await page.locator('.el-drawer .el-form-item').filter({ hasText: '客户' }).locator('.el-select').click()
  await page.getByRole('option', { name: '北京科技有限公司' }).click()
  await page.getByPlaceholder('请选择订单日期').fill('2024-07-01')
  await page.getByPlaceholder('请选择订单日期').press('Enter')
  await page.getByPlaceholder('请选择交付日期').fill('2024-07-10')
  await page.getByPlaceholder('请选择交付日期').press('Enter')
  const itemRow = page.locator('.el-drawer .item-row').first()
  await itemRow.locator('.el-select').click()
  await page.getByRole('option', { name: '标准控制柜', exact: true }).click()
  const itemNumbers = itemRow.locator('.el-input-number input')
  await itemNumbers.nth(0).fill('1')
  await itemNumbers.nth(1).fill('680')
  await itemNumbers.nth(2).fill('100')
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
  await expect(page.getByText('产品明细')).toBeVisible()
  await expect(page.getByText('680.00', { exact: true })).toBeVisible()
  await page.screenshot({ path: `${artifacts}/real-sales-drawer-1600.png`, fullPage: true })

  await page.setViewportSize({ width: 390, height: 844 })
  await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth <= document.documentElement.clientWidth)).toBe(true)
  await page.screenshot({ path: `${artifacts}/real-sales-drawer-mobile.png`, fullPage: true })
  monitor.assertClean()
})

test('real report filters its charts, table and downloaded workbook', async ({ page }) => {
  const monitor = monitorUnexpectedIssues(page)
  const reportRequests: string[] = []
  page.on('request', (request) => {
    if (request.method() === 'GET' && request.url().includes('/api/reports/sales/')) reportRequests.push(request.url())
  })
  await loginAs(page, 'admin')
  await page.goto('/reports/sales')
  const datePicker = page.locator('.filters .el-date-editor')
  await datePicker.click()
  await datePicker.locator('input').nth(0).fill('2024-06-01')
  await datePicker.locator('input').nth(1).fill('2024-06-01')
  await page.keyboard.press('Enter')
  await page.getByPlaceholder('客户/经销商').fill('北京')
  await page.locator('.filters .el-select').filter({ hasText: '产品品类' }).click()
  await page.getByRole('option', { name: '电气设备' }).click()
  await page.locator('.filters .el-select').filter({ hasText: '销售人员' }).click()
  await page.getByRole('option', { name: '张管理员' }).click()
  await page.getByRole('button', { name: '查询' }).click()
  await expect(page.locator('.report-kpis')).toContainText('13,600')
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
  expect(download.suggestedFilename()).toBe('销售分析.xlsx')
  const path = await download.path()
  expect(path).not.toBeNull()
  expect((await import('node:fs/promises')).stat(path!)).resolves.toMatchObject({ size: expect.any(Number) })
  expect(reportRequests.some((url) => url.includes('/api/reports/sales/export'))).toBe(true)
  expect(exportRequests).toHaveLength(1)
  monitor.assertClean()
})

test('real report renders the shared empty state for an empty API page', async ({ page }) => {
  const monitor = monitorUnexpectedIssues(page)
  await loginAs(page, 'admin')
  await page.goto('/reports/sales')
  const datePicker = page.locator('.filters .el-date-editor')
  await datePicker.click()
  await datePicker.locator('input').nth(0).fill('2030-01-01')
  await datePicker.locator('input').nth(1).fill('2030-01-31')
  await page.keyboard.press('Enter')
  await page.getByRole('button', { name: '查询' }).click()
  await expect(page.locator('.empty-state')).toBeVisible()
  await expect(page.locator('.report-pagination')).toHaveCount(0)
  monitor.assertClean()
})

test('real report-only account cannot reach unauthorized modules', async ({ page }) => {
  const monitor = monitorUnexpectedIssues(page)
  await loginAs(page, 'report_viewer')
  await page.goto('/system/users')
  await expect(page).toHaveURL(/dashboard/)
  await expect(page.getByText('用户与权限', { exact: true })).toHaveCount(0)
  await expect(page.getByRole('button', { name: '销售分析', exact: true })).toBeVisible()
  await page.goto('/reports/sales')
  await expect(page.locator('.report-kpis')).toBeVisible()
  monitor.assertClean()
})

test('real customer and supplier lifecycles feed dynamic lookups and preserve referenced records', async ({ page }) => {
  const monitor = monitorUnexpectedIssues(page)
  const customerName = uniqueName('E2E客户')
  const supplierName = uniqueName('E2E供应商')
  await loginAs(page, 'admin')

  await page.goto('/customers')
  await page.getByRole('button', { name: '新增', exact: true }).click()
  await fillDrawerField(page, '客户名称', customerName)
  await selectDrawerOption(page, '客户类型', '科技企业')
  await fillDrawerField(page, '联系人', '测试联系人')
  await fillDrawerField(page, '联系电话', '13900001001')
  await selectDrawerOption(page, '状态', '正常')
  await fillDrawerField(page, '地址', '初始客户地址')
  const customerCreated = page.waitForResponse((response) => response.url().endsWith('/api/customers') && response.request().method() === 'POST')
  await page.getByRole('button', { name: '保存', exact: true }).click()
  const customerBody = await (await customerCreated).json() as ApiEnvelope<{ id: number }>
  await expect(page.getByText('新增成功', { exact: true })).toBeVisible()
  await page.reload()
  let row = rowContaining(page, customerName)
  await expect(row).toBeVisible()
  await row.getByRole('button', { name: '编辑', exact: true }).click()
  await fillDrawerField(page, '联系人', '已编辑联系人')
  await fillDrawerField(page, '地址', '已编辑客户地址')
  await page.getByRole('button', { name: '保存', exact: true }).click()
  await expect(page.getByText('保存成功', { exact: true })).toBeVisible()
  await page.reload()
  row = rowContaining(page, customerName)
  await confirmRowAction(page, row, '停用')
  await page.reload()
  row = rowContaining(page, customerName)
  await expect(row.getByText('停用', { exact: true })).toBeVisible()
  await confirmRowAction(page, row, '启用')
  await page.reload()
  row = rowContaining(page, customerName)
  await expect(row.getByText('正常', { exact: true })).toBeVisible()
  await row.getByRole('button', { name: '查看', exact: true }).click()
  await expect(drawerField(page, '联系人').getByText('已编辑联系人', { exact: true })).toBeVisible()
  await expect(drawerField(page, '地址').getByText('已编辑客户地址', { exact: true })).toBeVisible()
  await page.getByRole('button', { name: '关闭', exact: true }).click()

  const referencedCustomer = await monitor.expectApiError(
    { method: 'DELETE', path: '/api/customers/1', status: 409 },
    () => browserApi<null>(page, '/api/customers/1', 'DELETE'),
  )
  expect(referencedCustomer.payload.message).toBe('客户已被业务单据引用，不能删除')
  expect((await browserApi<{ customerName: string }>(page, '/api/customers/1')).payload.data.customerName).toBe('北京科技有限公司')

  await page.goto('/sales/orders')
  await page.getByRole('button', { name: '新增', exact: true }).click()
  await drawerField(page, '客户').locator('.el-select').click()
  await expect(page.getByRole('option', { name: customerName, exact: true })).toBeVisible()
  await page.keyboard.press('Escape')
  await page.getByRole('button', { name: '取消', exact: true }).click()
  const salesRow = rowContaining(page, 'SO2024060001')
  await salesRow.getByRole('button', { name: '查看', exact: true }).click()
  await expect(drawerField(page, '客户').getByText('北京科技有限公司', { exact: true })).toBeVisible()
  await expect(drawerField(page, '客户').getByText('1', { exact: true })).toHaveCount(0)
  await page.getByRole('button', { name: '关闭', exact: true }).click()

  await page.goto('/suppliers')
  await page.getByRole('button', { name: '新增', exact: true }).click()
  await fillDrawerField(page, '供应商名称', supplierName)
  await selectDrawerOption(page, '供应品类', '原材料供应商')
  await fillDrawerField(page, '联系人', '测试供应商联系人')
  await fillDrawerField(page, '联系电话', '13900002001')
  await selectDrawerOption(page, '状态', '正常')
  await fillDrawerField(page, '地址', '初始供应商地址')
  const supplierCreated = page.waitForResponse((response) => response.url().endsWith('/api/suppliers') && response.request().method() === 'POST')
  await page.getByRole('button', { name: '保存', exact: true }).click()
  const supplierBody = await (await supplierCreated).json() as ApiEnvelope<{ id: number }>
  await expect(page.getByText('新增成功', { exact: true })).toBeVisible()
  await page.reload()
  row = rowContaining(page, supplierName)
  await expect(row).toBeVisible()
  await row.getByRole('button', { name: '编辑', exact: true }).click()
  await fillDrawerField(page, '联系人', '已编辑供应商联系人')
  await fillDrawerField(page, '地址', '已编辑供应商地址')
  await page.getByRole('button', { name: '保存', exact: true }).click()
  await expect(page.getByText('保存成功', { exact: true })).toBeVisible()
  await page.reload()
  row = rowContaining(page, supplierName)
  await confirmRowAction(page, row, '停用')
  await page.reload()
  row = rowContaining(page, supplierName)
  await expect(row.getByText('停用', { exact: true })).toBeVisible()
  await confirmRowAction(page, row, '启用')
  await page.reload()
  row = rowContaining(page, supplierName)
  await expect(row.getByText('正常', { exact: true })).toBeVisible()
  await row.getByRole('button', { name: '查看', exact: true }).click()
  await expect(drawerField(page, '联系人').getByText('已编辑供应商联系人', { exact: true })).toBeVisible()
  await expect(drawerField(page, '地址').getByText('已编辑供应商地址', { exact: true })).toBeVisible()
  await page.getByRole('button', { name: '关闭', exact: true }).click()

  const referencedSupplier = await monitor.expectApiError(
    { method: 'DELETE', path: '/api/suppliers/1', status: 409 },
    () => browserApi<null>(page, '/api/suppliers/1', 'DELETE'),
  )
  expect(referencedSupplier.payload.message).toBe('供应商已被业务单据引用，不能删除')
  expect((await browserApi<{ supplierName: string }>(page, '/api/suppliers/1')).payload.data.supplierName).toBe('广州恒源贸易有限公司')

  await page.goto('/purchase/orders')
  await page.getByRole('button', { name: '新增', exact: true }).click()
  await drawerField(page, '供应商').locator('.el-select').click()
  await expect(page.getByRole('option', { name: supplierName, exact: true })).toBeVisible()
  await page.keyboard.press('Escape')
  await page.getByRole('button', { name: '取消', exact: true }).click()
  const purchaseRow = page.locator('.el-table__body tr').first()
  await purchaseRow.getByRole('button', { name: '查看', exact: true }).click()
  await expect(drawerField(page, '供应商').getByText('广州恒源贸易有限公司', { exact: true })).toBeVisible()
  await expect(drawerField(page, '供应商').getByText('1', { exact: true })).toHaveCount(0)
  await page.getByRole('button', { name: '关闭', exact: true }).click()

  expect((await browserApi<null>(page, `/api/customers/${customerBody.data.id}`, 'DELETE')).status).toBe(200)
  expect((await browserApi<null>(page, `/api/suppliers/${supplierBody.data.id}`, 'DELETE')).status).toBe(200)
  monitor.assertClean()
})

test('real purchase workflow persists approval and receive while rejecting duplicate receive', async ({ page }) => {
  const monitor = monitorUnexpectedIssues(page)
  await loginAs(page, 'admin')
  await page.goto('/purchase/orders')
  await page.getByRole('button', { name: '新增', exact: true }).click()
  await selectDrawerOption(page, '供应商', '广州恒源贸易有限公司')
  await fillDrawerField(page, '采购金额', 321.09)
  await fillDrawerField(page, '采购日期', '2026-08-15')
  await fillDrawerField(page, '承诺到货日', '2026-08-18')
  await fillDrawerField(page, '采购备注', uniqueName('采购流程'))
  const createdResponse = page.waitForResponse((response) => response.url().endsWith('/api/purchase/orders') && response.request().method() === 'POST')
  await page.getByRole('button', { name: '保存', exact: true }).click()
  const created = await (await createdResponse).json() as ApiEnvelope<{ id: number; orderNo: string }>
  await expect(page.getByText('新增成功', { exact: true })).toBeVisible()
  await page.reload()
  let row = rowContaining(page, created.data.orderNo)
  await expect(row.getByText('待确认', { exact: true })).toBeVisible()
  await confirmRowAction(page, row, '审核')
  await page.reload()
  row = rowContaining(page, created.data.orderNo)
  await expect(row.getByText('待验收入库', { exact: true })).toBeVisible()
  await confirmRowAction(page, row, '收货')
  await page.reload()
  row = rowContaining(page, created.data.orderNo)
  await expect(row.getByText('已到货', { exact: true })).toBeVisible()

  const duplicate = await monitor.expectApiError(
    { method: 'POST', path: `/api/purchase/orders/${created.data.id}/receive`, status: 400 },
    () => browserApi<null>(page, `/api/purchase/orders/${created.data.id}/receive`, 'POST', {}),
  )
  expect(duplicate.payload.message).toBe('当前状态不能收货')
  expect((await browserApi<{ status: string }>(page, `/api/purchase/orders/${created.data.id}`)).payload.data.status).toBe('RECEIVED')
  monitor.assertClean()
})

test('real inventory workflow changes exact available stock and rejects overdraw', async ({ page }) => {
  const monitor = monitorUnexpectedIssues(page)
  const stockInRequests: { itemId: number; quantity: number }[] = []
  page.on('request', (request) => {
    if (request.url().endsWith('/api/inventory/stock-in') && request.method() === 'POST') {
      stockInRequests.push(request.postDataJSON() as { itemId: number; quantity: number })
    }
  })
  await loginAs(page, 'admin')
  await page.goto('/inventory/list')
  const initialItem = (await browserApi<{ quantity: number; availableQuantity: number }>(page, '/api/inventory/items/1')).payload.data
  const initial = initialItem.availableQuantity
  let row = rowContaining(page, 'FG-CABINET-001')
  await row.getByRole('button', { name: '更多', exact: true }).click()
  await page.getByRole('menuitem', { name: '入库', exact: true }).click()
  const stockInInput = page.locator('.el-dialog:visible .el-input-number input')
  await stockInInput.fill('3')
  const stockInResponse = page.waitForResponse((response) => response.url().endsWith('/api/inventory/stock-in') && response.request().method() === 'POST')
  await page.getByRole('button', { name: '确认', exact: true }).evaluate((button: HTMLButtonElement) => button.click())
  const stockInHttpResponse = await stockInResponse
  const stockInResponseBody = await stockInHttpResponse.json() as ApiEnvelope<{ quantity: number; availableQuantity: number }>
  expect(stockInHttpResponse.status()).toBe(200)
  expect(stockInResponseBody.data.quantity).toBe(initialItem.quantity + 3)
  expect(stockInResponseBody.data.availableQuantity).toBe(initial + 3)
  await expect(page.getByText('入库成功', { exact: true })).toBeVisible()
  await page.reload()
  const afterStockIn = (await browserApi<{ quantity: number; availableQuantity: number }>(page, '/api/inventory/items/1')).payload.data
  expect(stockInRequests).toEqual([{ itemId: 1, quantity: 3 }])
  expect(afterStockIn.quantity).toBe(initialItem.quantity + 3)
  expect(afterStockIn.availableQuantity).toBe(initial + 3)

  row = rowContaining(page, 'FG-CABINET-001')
  await row.getByRole('button', { name: '更多', exact: true }).click()
  await page.getByRole('menuitem', { name: '出库', exact: true }).click()
  await page.locator('.el-dialog:visible .el-input-number input').fill('2')
  const stockOutResponse = page.waitForResponse((response) => response.url().endsWith('/api/inventory/stock-out') && response.request().method() === 'POST')
  await page.getByRole('button', { name: '确认', exact: true }).evaluate((button: HTMLButtonElement) => button.click())
  expect((await stockOutResponse).status()).toBe(200)
  await expect(page.getByText('出库成功', { exact: true })).toBeVisible()
  await page.reload()
  const changed = (await browserApi<{ availableQuantity: number }>(page, '/api/inventory/items/1')).payload.data.availableQuantity
  expect(changed).toBe(initial + 1)

  const overdraw = await monitor.expectApiError(
    { method: 'POST', path: '/api/inventory/stock-out', status: 400 },
    () => browserApi<null>(page, '/api/inventory/stock-out', 'POST', { itemId: 1, quantity: changed + 1 }),
  )
  expect(overdraw.payload.message).toBe('出库数量不能超过可用库存')
  expect((await browserApi<{ availableQuantity: number }>(page, '/api/inventory/items/1')).payload.data.availableQuantity).toBe(changed)
  expect((await browserApi<{ availableQuantity: number }>(page, '/api/inventory/stock-out', 'POST', { itemId: 1, quantity: 1 })).payload.data.availableQuantity).toBe(initial)
  monitor.assertClean()
})

test('real production workflow exposes only legal actions through completion', async ({ page }) => {
  const monitor = monitorUnexpectedIssues(page)
  const productName = uniqueName('E2E产品')
  await loginAs(page, 'admin')
  await page.goto('/production/orders')
  await page.getByRole('button', { name: '新增', exact: true }).click()
  await fillDrawerField(page, '产品名称', productName)
  await fillDrawerField(page, '计划数量', 7)
  await fillDrawerField(page, '计划开工日', '2026-08-16')
  await fillDrawerField(page, '预计完工日', '2026-08-20')
  await page.getByRole('button', { name: '保存', exact: true }).click()
  await expect(page.getByText('新增成功', { exact: true })).toBeVisible()

  let row = await assertProductionState(page, productName, '待排产', ['编辑', '删除'], ['下达'])
  await confirmRowAction(page, row, '下达')
  row = await assertProductionState(page, productName, '待生产', ['编辑'], ['开始生产'])
  await confirmRowAction(page, row, '开始生产')
  row = await assertProductionState(page, productName, '生产中', [], ['暂停', '完成'])
  await confirmRowAction(page, row, '暂停')
  row = await assertProductionState(page, productName, '已暂停', ['编辑'], ['开始生产'])
  await confirmRowAction(page, row, '开始生产')
  row = await assertProductionState(page, productName, '生产中', [], ['暂停', '完成'])
  await confirmRowAction(page, row, '完成')
  row = await assertProductionState(page, productName, '待质检', [], [])
  await expect(row.getByRole('button', { name: '查看', exact: true })).toHaveCount(1)
  monitor.assertClean()
})

test('real receivable workflow applies 0.01 exactly and rejects overpayment', async ({ page }) => {
  const monitor = monitorUnexpectedIssues(page)
  await loginAs(page, 'admin')
  await page.goto('/finance/receivables')
  const pageData = (await browserApi<{ records: { id: number; billNo: string; receivedAmount: number; outstandingAmount: number }[] }>(page, '/api/finance/receivables?page=1&pageSize=10')).payload.data
  const target = pageData.records.find((record) => Number(record.outstandingAmount) >= 1)
  expect(target).toBeTruthy()
  let row = rowContaining(page, target!.billNo)
  await row.getByRole('button', { name: '更多', exact: true }).click()
  await page.getByRole('menuitem', { name: '登记收款', exact: true }).click()
  await page.locator('.el-dialog:visible .el-input-number input').fill('0.01')
  await page.getByRole('button', { name: '确认', exact: true }).click()
  await expect(page.getByText('登记收款成功', { exact: true })).toBeVisible()
  await page.reload()
  row = rowContaining(page, target!.billNo)
  await expect(row).toBeVisible()
  const changed = (await browserApi<{ receivedAmount: number; outstandingAmount: number }>(page, `/api/finance/receivables/${target!.id}`)).payload.data
  expect(Number(changed.receivedAmount)).toBe(Number(target!.receivedAmount) + 0.01)
  expect(Number(changed.outstandingAmount)).toBe(Number(target!.outstandingAmount) - 0.01)

  const overpayment = await monitor.expectApiError(
    { method: 'POST', path: `/api/finance/receivables/${target!.id}/receive`, status: 400 },
    () => browserApi<null>(page, `/api/finance/receivables/${target!.id}/receive`, 'POST', { amount: Number(changed.outstandingAmount) + 0.01 }),
  )
  expect(overpayment.payload.message).toBe('收款金额不能超过未收金额')
  const unchanged = (await browserApi<{ receivedAmount: number; outstandingAmount: number }>(page, `/api/finance/receivables/${target!.id}`)).payload.data
  expect(Number(unchanged.receivedAmount)).toBe(Number(changed.receivedAmount))
  expect(Number(unchanged.outstandingAmount)).toBe(Number(changed.outstandingAmount))
  monitor.assertClean()
})

test('real user workflow enforces one report role, token invalidation and password reset', async ({ browser }) => {
  const adminContext = await browser.newContext({ baseURL: 'http://127.0.0.1:5174' })
  const userContext = await browser.newContext({ baseURL: 'http://127.0.0.1:5174' })
  const adminPage = await adminContext.newPage()
  const userPage = await userContext.newPage()
  const adminMonitor = monitorUnexpectedIssues(adminPage)
  const userMonitor = monitorUnexpectedIssues(userPage)
  const username = uniqueName('report').toLowerCase()
  const realName = uniqueName('报表用户')
  const phone = `139${Date.now().toString().slice(-8)}`

  const loginWith = async (page: Page, account: string, password: string) => {
    await page.goto('/login')
    await page.getByPlaceholder('请输入用户名').fill(account)
    await page.getByPlaceholder('请输入密码').fill(password)
    await page.getByRole('button', { name: '登录', exact: true }).click()
    await expect(page).toHaveURL(/dashboard/)
  }

  await loginAs(adminPage, 'admin')
  await adminPage.goto('/system/users')
  await adminPage.getByRole('button', { name: '新增', exact: true }).click()
  await fillDrawerField(adminPage, '用户名', username)
  await fillDrawerField(adminPage, '姓名', realName)
  await selectDrawerOption(adminPage, '角色', '报表查看员')
  await fillDrawerField(adminPage, '手机号', phone)
  await selectDrawerOption(adminPage, '部门', '销售部')
  await selectDrawerOption(adminPage, '状态', '正常')
  const createdResponse = adminPage.waitForResponse((response) => response.url().endsWith('/api/system/users') && response.request().method() === 'POST')
  await adminPage.getByRole('button', { name: '保存', exact: true }).click()
  const created = await (await createdResponse).json() as ApiEnvelope<{ id: number; roles: string[] }>
  expect(created.data.roles).toEqual(['REPORT_VIEWER'])
  await expect(adminPage.getByText('新增成功', { exact: true })).toBeVisible()

  await loginWith(userPage, username, '123456')
  const userSidebar = userPage.locator('.app-sidebar')
  await expect(userSidebar.getByRole('button', { name: '经营看板', exact: true })).toBeVisible()
  await expect(userSidebar.getByRole('button', { name: '销售分析', exact: true })).toBeVisible()
  for (const hiddenGroup of ['销售订单', '采购订单', '库存管理', '生产任务', '应收管理', '客户管理', '供应商管理', '用户与权限']) {
    await expect(userSidebar.getByRole('button', { name: hiddenGroup, exact: true })).toHaveCount(0)
  }
  await userPage.goto('/system/users')
  await expect(userPage).toHaveURL(/dashboard/)
  await userPage.goto('/reports/sales')
  await expect(userPage.locator('.report-kpis')).toBeVisible()

  await adminPage.goto('/system/users')
  let row = rowContaining(adminPage, username)
  await confirmRowAction(adminPage, row, '停用')
  const invalidated = await userMonitor.expectApiError(
    { method: 'GET', path: '/api/reports/sales/summary', status: 401 },
    () => browserApi<null>(userPage, '/api/reports/sales/summary'),
  )
  expect(invalidated.payload.message).toBe('登录已失效，请重新登录')

  await adminPage.reload()
  row = rowContaining(adminPage, username)
  await confirmRowAction(adminPage, row, '启用')
  await adminPage.reload()
  row = rowContaining(adminPage, username)
  await confirmRowAction(adminPage, row, '重置密码')

  const resetContext = await browser.newContext({ baseURL: 'http://127.0.0.1:5174' })
  const resetPage = await resetContext.newPage()
  const resetMonitor = monitorUnexpectedIssues(resetPage)
  await loginWith(resetPage, username, '123456')
  await expect(resetPage.getByRole('button', { name: '销售分析', exact: true })).toBeVisible()
  resetMonitor.assertClean()
  await resetContext.close()

  expect((await browserApi<null>(adminPage, `/api/system/users/${created.data.id}`, 'DELETE')).status).toBe(200)
  adminMonitor.assertClean()
  userMonitor.assertClean()
  await userContext.close()
  await adminContext.close()
})
