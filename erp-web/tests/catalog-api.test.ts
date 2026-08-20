import { beforeEach, describe, expect, it, vi } from 'vitest'
import request from '@/utils/request'
import { resetMockData } from '@/mock/service'

vi.mock('@/utils/request', () => ({
  default: { get: vi.fn(), post: vi.fn(), put: vi.fn() },
}))

describe('catalogApi', () => {
  beforeEach(() => {
    vi.resetModules()
    vi.clearAllMocks()
    resetMockData()
  })

  it('keeps mock catalog fields, filtering and optimistic updates coherent', async () => {
    vi.stubEnv('VITE_USE_MOCK', 'true')
    const { catalogApi } = await import('@/api/catalog')
    const page = await catalogApi.list({ page: 1, pageSize: 20, itemType: 'FINISHED_GOOD', seriesName: '云栖' })
    expect(page.records.length).toBeGreaterThan(0)
    expect(page.records.every((item) => item.itemType === 'FINISHED_GOOD')).toBe(true)

    const created = await catalogApi.create({
      sku: 'FG-TEST-001', productName: '测试家具', itemType: 'FINISHED_GOOD', category: '测试家具',
      modelCode: 'TEST-01', seriesName: '云栖测试', specification: '1000 x 500 mm', unit: '件',
      unitCost: 100, warningThreshold: 2, imageUrl: '/assets/products/placeholder.svg',
    })
    expect(created).toMatchObject({ quantity: 0, availableQuantity: 0, rowVersion: 0 })
    const updated = await catalogApi.update(created.id, { ...created, productName: '测试家具二代' })
    expect(updated).toMatchObject({ productName: '测试家具二代', rowVersion: 1 })
    await expect(catalogApi.update(created.id, { ...created, productName: '过期修改' })).rejects.toThrow('产品资料已被其他用户修改')
  })

  it('uses the dedicated real catalog endpoints and payload', async () => {
    vi.stubEnv('VITE_USE_MOCK', 'false')
    vi.mocked(request.get).mockResolvedValue({ total: 0, page: 1, pageSize: 10, records: [] })
    vi.mocked(request.post).mockResolvedValue({ id: 9 })
    vi.mocked(request.put).mockResolvedValue({ id: 9 })
    const { catalogApi } = await import('@/api/catalog')

    await catalogApi.list({ page: 1, pageSize: 10, itemType: 'BOARD' })
    await catalogApi.create({ sku: 'MAT-9', productName: '板材', itemType: 'BOARD', unit: '张' })
    await catalogApi.update(9, { sku: 'MAT-9', productName: '板材', itemType: 'BOARD', unit: '张', rowVersion: 0 })

    expect(request.get).toHaveBeenCalledWith('/inventory/items', { params: { page: 1, pageSize: 10, itemType: 'BOARD' } })
    expect(request.post).toHaveBeenCalledWith('/inventory/items', expect.objectContaining({ sku: 'MAT-9' }))
    expect(request.put).toHaveBeenCalledWith('/inventory/items/9', expect.objectContaining({ rowVersion: 0 }))
  })
})
