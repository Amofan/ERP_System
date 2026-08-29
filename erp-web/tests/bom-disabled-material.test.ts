import { beforeEach, describe, expect, it, vi } from 'vitest'

vi.mock('@/mock/seed', async (importOriginal) => {
  const actual = await importOriginal<typeof import('@/mock/seed')>()
  return {
    ...actual,
    createSeedData: () => {
      const data = actual.createSeedData()
      const material = data.inventory.find((item) => item.id === 4)
      if (material) material.status = 'DISABLED'
      return data
    },
  }
})

describe('disabled production materials', () => {
  beforeEach(async () => {
    const { resetMockData } = await import('@/mock/service')
    resetMockData()
  })

  it('does not expose disabled materials through the production lookup', async () => {
    const { mockService } = await import('@/mock/service')

    const materials = await mockService.lookup('production-materials')

    expect(materials.some((item) => item.value === 4)).toBe(false)
  })

  it('rejects disabled materials submitted directly to a BOM', async () => {
    const { mockService } = await import('@/mock/service')

    await expect(mockService.bomCreate({
      finishedItemId: 1,
      versionNo: 'DISABLED-MATERIAL',
      items: [{ materialItemId: 4, quantity: 1, lossRate: 0, unit: '副', sequenceNo: 1 }],
    })).rejects.toThrow('BOM 明细只能选择启用的生产物料')
  })
})
