import { beforeEach, describe, expect, it } from 'vitest'
import { mockService, resetMockData } from '@/mock/service'

describe('mockService', () => {
  beforeEach(() => resetMockData())

  it('filters and paginates business records', async () => {
    const result = await mockService.list('sales', {
      page: 1,
      pageSize: 10,
      keyword: '北京科技',
      status: 'PENDING_REVIEW',
    })

    expect(result.total).toBeGreaterThan(0)
    expect(result.records.length).toBeLessThanOrEqual(10)
    expect(result.records.every((row) => row.customerName === '北京科技有限公司')).toBe(true)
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

  it('continues approved sales and purchase orders to their next state', async () => {
    const sales = await mockService.list('sales', { page: 1, pageSize: 100, status: 'APPROVED' })
    const purchase = await mockService.list('purchase', { page: 1, pageSize: 100, status: 'APPROVED' })

    expect((await mockService.action('sales', sales.records[0].id, 'ship')).status).toBe('SHIPPED')
    expect((await mockService.action('purchase', purchase.records[0].id, 'receive')).status).toBe('RECEIVED')
  })

  it('updates stock and recalculates inventory status', async () => {
    const page = await mockService.list('inventory', { page: 1, pageSize: 20 })
    const item = page.records.find((row) => row.status === 'WARNING')!

    const stocked = await mockService.action('inventory', item.id, 'stock-in', { quantity: 100 })
    expect(stocked.availableQuantity).toBe(Number(item.availableQuantity) + 100)
    expect(stocked.status).toBe('NORMAL')
  })

  it('recalculates report data when filters are applied', async () => {
    const report = await mockService.report({ customer: '北京科技', salesperson: '张管理员' })
    expect(report.customerTop.every((item) => item.name === '北京科技有限公司')).toBe(true)
    expect(report.details.length).toBeGreaterThan(0)
    expect(report.summary[0].value).toBeGreaterThan(0)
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
        mockService.report({ salespersonId: salesperson.value }),
        mockService.report({ salesperson: salesperson.label }),
      ])
      expect(byId).toEqual(byLabel)
    }))
  })
})
