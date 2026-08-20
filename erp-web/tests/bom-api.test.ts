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
    await expect(bomApi.update(created.id, { ...updated, remark: '不能修改' })).rejects.toThrow('拒绝编辑')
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
