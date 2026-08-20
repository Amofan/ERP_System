import { beforeEach, describe, expect, it } from 'vitest'
import { mockService, resetMockData } from '@/mock/service'

describe('mockService', () => {
  beforeEach(() => resetMockData())

  it('filters and paginates business records', async () => {
    const result = await mockService.list('sales', {
      page: 1,
      pageSize: 10,
      keyword: '北京宜居',
      status: 'PENDING_REVIEW',
    })

    expect(result.total).toBeGreaterThan(0)
    expect(result.records.length).toBeLessThanOrEqual(10)
    expect(result.records.every((row) => row.customerName === '北京宜居家居经销中心')).toBe(true)
    expect(result.records.every((row) => row.status === 'PENDING_REVIEW')).toBe(true)
  })

  it('supports create, update and delete without mutating unrelated records', async () => {
    const created = await mockService.create('customers', {
      customerName: '青岛精工有限公司',
      customerType: '制造企业',
      status: 'ACTIVE',
    })
    expect(created.customerCode).toMatch(/^C\d{4}$/)

    const updated = await mockService.update('customers', created.id, { contactName: '林晓' })
    expect(updated.contactName).toBe('林晓')

    await mockService.remove('customers', created.id)
    const result = await mockService.list('customers', { page: 1, pageSize: 100, keyword: '青岛精工' })
    expect(result.total).toBe(0)
  })

  it('enforces sales workflow transitions', async () => {
    const page = await mockService.list('sales', { page: 1, pageSize: 20, status: 'PENDING_REVIEW' })
    const order = page.records[0]

    const approved = await mockService.action('sales', order.id, 'approve')
    expect(approved.status).toBe('PENDING_SHIP')

    const shipped = await mockService.action('sales', order.id, 'ship')
    expect(shipped.status).toBe('SHIPPED')

    await expect(mockService.action('sales', order.id, 'approve')).rejects.toThrow('当前状态不能审核')
  })

  it('rejects missing or empty sales items without inserting a record', async () => {
    const before = await mockService.list('sales', { page: 1, pageSize: 100 })
    const base = { customerId: 1, orderDate: '2024-06-01', deliveryDate: '2024-06-10' }

    await expect(mockService.create('sales', base)).rejects.toThrow('家具产品明细不能为空')
    await expect(mockService.create('sales', { ...base, items: [] })).rejects.toThrow('家具产品明细不能为空')

    const after = await mockService.list('sales', { page: 1, pageSize: 100 })
    expect(after.total).toBe(before.total)
  })

  it('continues approved sales and purchase orders to their next state', async () => {
    const sales = await mockService.list('sales', { page: 1, pageSize: 100, status: 'APPROVED' })
    const purchase = await mockService.list('purchase', { page: 1, pageSize: 100, status: 'APPROVED' })

    expect((await mockService.action('sales', sales.records[0].id, 'ship')).status).toBe('SHIPPED')
    const received = await mockService.action('purchase', purchase.records[0].id, 'receive')
    expect(received.status).toBe('RECEIVED')
    await expect(mockService.action('purchase', received.id, 'receive')).rejects.toThrow('当前状态不能收货')
    expect(await mockService.get('purchase', received.id)).toEqual(received)
  })

  it('rejects illegal state writes atomically', async () => {
    const sales = (await mockService.list('sales', { page: 1, pageSize: 100, status: 'SHIPPED' })).records[0]
    const purchase = (await mockService.list('purchase', { page: 1, pageSize: 100, status: 'RECEIVED' })).records[0]
    const production = (await mockService.list('production', { page: 1, pageSize: 100, status: 'COMPLETED' })).records[0]

    await expect(mockService.update('sales', sales.id, { remark: '不能修改' })).rejects.toThrow('仅待审核订单可编辑')
    await expect(mockService.remove('sales', sales.id)).rejects.toThrow('仅待审核或已取消订单可删除')
    await expect(mockService.update('purchase', purchase.id, { remark: '不能修改' })).rejects.toThrow('仅待审核订单可编辑')
    await expect(mockService.remove('purchase', purchase.id)).rejects.toThrow('仅待审核或已取消订单可删除')
    await expect(mockService.update('production', production.id, { remark: '不能修改' })).rejects.toThrow('当前状态不能编辑')
    await expect(mockService.remove('production', production.id)).rejects.toThrow('仅待下达或已取消订单可删除')

    expect(await mockService.get('sales', sales.id)).toEqual(sales)
    expect(await mockService.get('purchase', purchase.id)).toEqual(purchase)
    expect(await mockService.get('production', production.id)).toEqual(production)
  })

  it.each([
    ['sales', 'PENDING_REVIEW', 'SHIPPED'],
    ['purchase', 'PENDING_REVIEW', 'RECEIVED'],
    ['production', 'PENDING', 'COMPLETED'],
  ])('rejects %s status injection through normal updates', async (module, currentStatus, injectedStatus) => {
    const record = (await mockService.list(module, { page: 1, pageSize: 100, status: currentStatus })).records[0]
    const before = await mockService.get(module, record.id)

    await expect(mockService.update(module, record.id, { status: injectedStatus })).rejects.toThrow('状态只能通过业务操作修改')
    expect(await mockService.get(module, record.id)).toEqual(before)
  })

  it.each([
    ['sales', 'PENDING_REVIEW'],
    ['purchase', 'PENDING_REVIEW'],
    ['production', 'PENDING'],
  ])('allows %s updates that carry the unchanged hydrated status', async (module, currentStatus) => {
    const record = (await mockService.list(module, { page: 1, pageSize: 100, status: currentStatus })).records[0]
    const payload: Record<string, unknown> = { status: currentStatus, remark: '保留原状态的合法编辑' }
    if (module === 'sales') payload.items = [{
      itemId: record.itemId,
      quantity: record.quantity,
      unitPrice: record.unitPrice,
      discount: record.discount,
    }]

    const updated = await mockService.update(module, record.id, payload)
    expect(updated).toMatchObject({ status: currentStatus, remark: '保留原状态的合法编辑' })
  })

  it('rejects invalid workflow and payment amounts without mutating records', async () => {
    const released = (await mockService.list('production', { page: 1, pageSize: 100, status: 'PENDING' })).records[0]
    const receivable = (await mockService.list('receivables', { page: 1, pageSize: 100, status: 'UNPAID' })).records[0]
    const inventory = (await mockService.list('inventory', { page: 1, pageSize: 100 })).records[0]
    const beforeReceivable = await mockService.get('receivables', receivable.id)
    const beforeInventory = await mockService.get('inventory', inventory.id)

    await expect(mockService.action('production', released.id, 'start')).rejects.toThrow('当前状态不能开始生产')
    await expect(mockService.action('production', released.id, 'pause')).rejects.toThrow('仅生产中订单可暂停')
    await expect(mockService.action('production', released.id, 'complete')).rejects.toThrow('仅生产中订单可完成')
    await expect(mockService.action('receivables', receivable.id, 'receive', { amount: 0.001 })).rejects.toThrow('收款金额必须大于等于 0.01')
    await expect(mockService.action('receivables', receivable.id, 'receive', { amount: Number(receivable.outstandingAmount) + 0.01 })).rejects.toThrow('收款金额不能超过未收金额')
    await expect(mockService.action('inventory', inventory.id, 'stock-out', { quantity: Number(inventory.availableQuantity) + 1 })).rejects.toThrow('出库数量不能超过可用库存')

    expect(await mockService.get('production', released.id)).toEqual(released)
    expect(await mockService.get('receivables', receivable.id)).toEqual(beforeReceivable)
    expect(await mockService.get('inventory', inventory.id)).toEqual(beforeInventory)
  })

  it('settles valid split payments using exact two-decimal arithmetic', async () => {
    const receivable = await mockService.create('receivables', {
      customerName: '精度测试客户',
      billNo: 'AR-PRECISION',
      receivableAmount: 1,
      receivedAmount: 0,
      outstandingAmount: 1,
      status: 'UNPAID',
    })

    const partial = await mockService.action('receivables', receivable.id, 'receive', { amount: 0.07 })
    expect(partial).toMatchObject({ receivedAmount: 0.07, outstandingAmount: 0.93, status: 'PARTIAL' })

    const paid = await mockService.action('receivables', receivable.id, 'receive', { amount: 0.93 })
    expect(paid).toMatchObject({ receivedAmount: 1, outstandingAmount: 0, status: 'PAID' })
  })

  it('updates stock and recalculates inventory status', async () => {
    const page = await mockService.list('inventory', { page: 1, pageSize: 20 })
    const item = page.records.find((row) => row.status === 'WARNING')!

    const stocked = await mockService.action('inventory', item.id, 'stock-in', { quantity: 100 })
    expect(stocked.availableQuantity).toBe(Number(item.availableQuantity) + 100)
    expect(stocked.status).toBe('NORMAL')
  })

  it('recalculates report data when filters are applied', async () => {
    const report = await mockService.report({ customer: '北京宜居', salesperson: '张管理员' })
    expect(report.customerTop.every((item) => item.name === '北京宜居家居经销中心')).toBe(true)
    expect(report.details.records.length).toBeGreaterThan(0)
    expect(report.summary.salesAmount).toBeGreaterThan(0)
  })

  it('paginates report details and uses the current inventory category values consistently', async () => {
    const categories = await mockService.lookup('categories')
    for (const category of categories) {
      const report = await mockService.report({ category: String(category.value), page: 1, pageSize: 10 })
      expect(report.category.every((item) => item.name === category.label)).toBe(true)
    }
    const page = await mockService.report({ page: 2, pageSize: 1 })
    expect(page.details.page).toBe(2)
    expect(page.details.records).toHaveLength(1)
  })

  it('keeps every selectable salesperson ID coherent with its unique legacy label', async () => {
    const salespersons = await mockService.lookup('salespersons')
    const activeUsers = await mockService.list('users', { page: 1, pageSize: 100, status: 'ACTIVE' })
    const usersById = new Map(activeUsers.records.map((user) => [user.id, user]))

    expect(salespersons).toHaveLength(activeUsers.total)
    expect(salespersons.every((salesperson) => typeof salesperson.value === 'number')).toBe(true)
    expect(new Set(salespersons.map((salesperson) => salesperson.label)).size).toBe(salespersons.length)
    salespersons.forEach((salesperson) => {
      const user = usersById.get(Number(salesperson.value))
      expect(user).toMatchObject({ realName: salesperson.label, username: salesperson.code })
    })
    await Promise.all(salespersons.map(async (salesperson) => {
      const [byId, byLabel] = await Promise.all([
        mockService.report({ salespersonId: Number(salesperson.value) }),
        mockService.report({ salesperson: salesperson.label }),
      ])
      expect(byId).toEqual(byLabel)
    }))
  })
})
