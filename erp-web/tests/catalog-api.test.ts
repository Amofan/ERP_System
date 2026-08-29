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
    const page = await catalogApi.list({ page: 1, pageSize: 20, itemType: 'FINISHED_GOOD', seriesName: '标准' })
    expect(page.records.length).toBeGreaterThan(0)
    expect(page.records.every((item) => item.itemType === 'FINISHED_GOOD')).toBe(true)

    const created = await catalogApi.create({
      sku: 'FG-TEST-001', productName: '测试设备', itemType: 'FINISHED_GOOD', category: '测试设备',
      modelCode: 'TEST-01', seriesName: '标准测试', specification: '1000 x 500 mm', unit: '件',
      unitCost: 100, warningThreshold: 2, imageUrl: '/assets/products/placeholder.svg',
    })
    expect(created).toMatchObject({ quantity: 0, availableQuantity: 0, rowVersion: 0 })
    const updated = await catalogApi.update(created.id, { ...created, productName: '测试设备二代' })
    expect(updated).toMatchObject({ productName: '测试设备二代', rowVersion: 1 })
    await expect(catalogApi.update(created.id, { ...created, productName: '过期修改' })).rejects.toThrow('产品资料已被其他用户修改')
  })

  it('uses the API image URL contract in Mock mode', async () => {
    vi.stubEnv('VITE_USE_MOCK', 'true')
    const { catalogApi } = await import('@/api/catalog')
    const payload = (index: number, imageUrl: string) => ({
      sku: `IMAGE-TEST-${index}`, productName: `图片校验${index}`, itemType: 'FINISHED_GOOD' as const,
      category: '测试设备', modelCode: `IMAGE-${index}`, seriesName: '图片测试', specification: '1000 x 500 mm', unit: '件',
      unitCost: 100, warningThreshold: 2, imageUrl,
    })

    for (const [index, imageUrl] of ['', '/product-placeholder.svg', '/assets/a.png', 'https://cdn.example.com/a.png'].entries()) {
      await expect(catalogApi.create(payload(index, imageUrl))).resolves.toMatchObject({ imageUrl })
    }
    for (const [index, imageUrl] of ['//example.com/a.png', 'http://example.com/a.png', 'javascript:alert(1)', 'data:image/png;base64,AAAA', 'https://', 'https://user@example.com/a.png'].entries()) {
      await expect(catalogApi.create(payload(index + 10, imageUrl))).rejects.toThrow('图片地址只允许项目内相对路径或 HTTPS')
    }
  })

  it.each(['', '/product-placeholder.svg', '/assets/a.png', 'https://cdn.example.com/a.png'])(
    'accepts the catalog image URL contract value %j in Mock mode',
    async (imageUrl) => {
      vi.stubEnv('VITE_USE_MOCK', 'true')
      const { catalogApi } = await import('@/api/catalog')

      await expect(catalogApi.create({
        sku: `FG-IMAGE-SAFE-${Math.random().toString(36).slice(2)}`,
        productName: '图片契约测试成品', itemType: 'FINISHED_GOOD', category: '测试设备',
        modelCode: 'IMAGE-01', seriesName: '图片测试', specification: '1000 x 500 mm', unit: '件',
        unitCost: 100, warningThreshold: 2, imageUrl,
      })).resolves.toMatchObject({ imageUrl })
    },
  )

  it.each([
    '//example.com/a.png',
    'http://example.com/a.png',
    'javascript:alert(1)',
    'data:image/png;base64,AAAA',
    'https://',
    'https://user@example.com/a.png',
  ])('rejects unsafe catalog image URL %j with the backend canonical message in Mock mode', async (imageUrl) => {
    vi.stubEnv('VITE_USE_MOCK', 'true')
    const { catalogApi } = await import('@/api/catalog')

    await expect(catalogApi.create({
      sku: `FG-IMAGE-UNSAFE-${Math.random().toString(36).slice(2)}`,
      productName: '不安全图片测试成品', itemType: 'FINISHED_GOOD', category: '测试设备',
      modelCode: 'IMAGE-02', seriesName: '图片测试', specification: '1000 x 500 mm', unit: '件',
      unitCost: 100, warningThreshold: 2, imageUrl,
    })).rejects.toThrow('图片地址只允许项目内相对路径或 HTTPS')
  })

  it('uses the dedicated real catalog endpoints and payload', async () => {
    vi.stubEnv('VITE_USE_MOCK', 'false')
    vi.mocked(request.get).mockResolvedValue({ total: 0, page: 1, pageSize: 10, records: [] })
    vi.mocked(request.post).mockResolvedValue({ id: 9 })
    vi.mocked(request.put).mockResolvedValue({ id: 9 })
    const { catalogApi } = await import('@/api/catalog')

    await catalogApi.list({ page: 1, pageSize: 10, itemType: 'RAW_MATERIAL' })
    await catalogApi.create({ sku: 'MAT-9', productName: '钢板', itemType: 'RAW_MATERIAL', unit: '张' })
    await catalogApi.update(9, { sku: 'MAT-9', productName: '钢板', itemType: 'RAW_MATERIAL', unit: '张', rowVersion: 0 })

    expect(request.get).toHaveBeenCalledWith('/inventory/items', { params: { page: 1, pageSize: 10, itemType: 'RAW_MATERIAL' } })
    expect(request.post).toHaveBeenCalledWith('/inventory/items', expect.objectContaining({ sku: 'MAT-9' }))
    expect(request.put).toHaveBeenCalledWith('/inventory/items/9', expect.objectContaining({ rowVersion: 0 }))
  })
})
