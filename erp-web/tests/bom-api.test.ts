import { beforeEach, describe, expect, it, vi } from 'vitest'
import request from '@/utils/request'
import { resetMockData } from '@/mock/service'

vi.mock('@/utils/request', () => ({
  default: { get: vi.fn(), post: vi.fn(), put: vi.fn() },
}))

describe('bomApi', () => {
  beforeEach(() => {
    vi.resetModules()
    vi.clearAllMocks()
    resetMockData()
  })

  it('enforces mock BOM draft editing, activation and version conflicts', async () => {
    vi.stubEnv('VITE_USE_MOCK', 'true')
    const { bomApi } = await import('@/api/bom')
    const created = await bomApi.create({
      finishedItemId: 1, versionNo: 'TEST-V1', effectiveDate: '2026-08-18', remark: '',
      items: [{ materialItemId: 4, quantity: 2.5, lossRate: 3, unit: '张', sequenceNo: 1 }],
    })
    const updated = await bomApi.update(created.id, { ...created, items: [{ ...created.items[0], quantity: 3 }] })
    expect(updated.rowVersion).toBe(1)
    const active = await bomApi.activate(created.id)
    expect(active.status).toBe('ACTIVE')
    await expect(bomApi.update(created.id, { ...updated, remark: '不能修改' })).rejects.toThrow('仅草稿 BOM 可编辑')
  })

  it('rejects Mock BOM numeric and business errors without creating records', async () => {
    vi.stubEnv('VITE_USE_MOCK', 'true')
    const { bomApi } = await import('@/api/bom')
    const validItem = { materialItemId: 4, quantity: 1, lossRate: 0, unit: '张', sequenceNo: 1 }
    const payload = (versionNo: string, item = validItem) => ({ finishedItemId: 1, versionNo, items: [item] })
    const expectRejectedAndNotStored = async (versionNo: string, request: Parameters<typeof bomApi.create>[0], message: string) => {
      await expect(bomApi.create(request)).rejects.toThrow(message)
      const result = await bomApi.list({ page: 1, pageSize: 100 })
      expect(result.records).not.toContainEqual(expect.objectContaining({ versionNo }))
    }

    const numericCases = [
      [{ quantity: 0 }, 'BOM 用量必须大于 0'],
      [{ quantity: Number.NaN }, 'BOM 用量必须大于 0'],
      [{ quantity: Number.POSITIVE_INFINITY }, 'BOM 用量必须大于 0'],
      [{ quantity: 1.00001 }, 'BOM 用量最多保留 4 位小数'],
      [{ lossRate: -0.0001 }, '损耗率必须在 0 到 100 之间'],
      [{ lossRate: 100.00001 }, '损耗率必须在 0 到 100 之间'],
      [{ lossRate: Number.NaN }, '损耗率必须在 0 到 100 之间'],
      [{ lossRate: Number.POSITIVE_INFINITY }, '损耗率必须在 0 到 100 之间'],
      [{ lossRate: 1.00001 }, '损耗率最多保留 4 位小数'],
      [{ sequenceNo: -1 }, 'BOM 明细排序号必须为非负整数'],
      [{ sequenceNo: 1.5 }, 'BOM 明细排序号必须为非负整数'],
      [{ sequenceNo: Number.NaN }, 'BOM 明细排序号必须为非负整数'],
      [{ sequenceNo: Number.POSITIVE_INFINITY }, 'BOM 明细排序号必须为非负整数'],
    ] as const

    for (const [index, [patch, message]] of numericCases.entries()) {
      const versionNo = `NUMERIC-${index + 1}`
      await expectRejectedAndNotStored(versionNo, payload(versionNo, { ...validItem, ...patch }), message)
    }

    await expectRejectedAndNotStored('MISSING', payload('MISSING', { ...validItem, materialItemId: 999 }), 'BOM 物料不存在')
    await expectRejectedAndNotStored('FINISHED-MATERIAL', payload('FINISHED-MATERIAL', { ...validItem, materialItemId: 2 }), 'BOM 明细只能选择启用的生产物料')
    await expectRejectedAndNotStored('INVALID-FINISHED', { ...payload('INVALID-FINISHED'), finishedItemId: 4 }, 'BOM 成品必须是启用的成品')
    await expectRejectedAndNotStored('DUPLICATE', { ...payload('DUPLICATE'), items: [validItem, { ...validItem, quantity: 2 }] }, 'BOM 物料不能重复')
    await expectRejectedAndNotStored('SELF', payload('SELF', { ...validItem, materialItemId: 1 }), 'BOM 不能引用成品自身')
  })

  it('rejects a stale Mock update with the canonical message', async () => {
    vi.stubEnv('VITE_USE_MOCK', 'true')
    const { bomApi } = await import('@/api/bom')
    const created = await bomApi.create({
      finishedItemId: 1, versionNo: 'STALE-V1', items: [{ materialItemId: 4, quantity: 1, lossRate: 0, unit: '张', sequenceNo: 1 }],
    })
    await bomApi.update(created.id, { ...created, remark: '首次更新' })
    await expect(bomApi.update(created.id, { ...created, remark: '过期更新' })).rejects.toThrow('BOM 已被其他用户修改，请刷新后重试')
  })

  it('uses dedicated real BOM endpoints for list and state actions', async () => {
    vi.stubEnv('VITE_USE_MOCK', 'false')
    vi.mocked(request.get).mockResolvedValue({ total: 0, page: 1, pageSize: 10, records: [] })
    vi.mocked(request.post).mockResolvedValue({ id: 7 })
    vi.mocked(request.put).mockResolvedValue({ id: 7 })
    const { bomApi } = await import('@/api/bom')

    await bomApi.list({ page: 1, pageSize: 10, status: 'DRAFT' })
    await bomApi.get(7)
    await bomApi.create({ finishedItemId: 1, versionNo: 'V7', items: [] })
    await bomApi.update(7, { finishedItemId: 1, versionNo: 'V7', rowVersion: 0, items: [] })
    await bomApi.activate(7)
    await bomApi.archive(7)

    expect(request.get).toHaveBeenNthCalledWith(1, '/boms', { params: { page: 1, pageSize: 10, status: 'DRAFT' } })
    expect(request.get).toHaveBeenNthCalledWith(2, '/boms/7')
    expect(request.post).toHaveBeenCalledWith('/boms/7/activate')
    expect(request.post).toHaveBeenCalledWith('/boms/7/archive')
  })
})
