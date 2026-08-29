import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import ElementPlus, { ElMessage } from 'element-plus'
import { bomApi } from '@/api/bom'
import { loadLookup } from '@/api/lookups'

vi.mock('@/api/bom', () => ({ bomApi: { list: vi.fn(), get: vi.fn(), update: vi.fn(), create: vi.fn(), activate: vi.fn(), archive: vi.fn() } }))
vi.mock('@/api/lookups', () => ({ loadLookup: vi.fn() }))
vi.mock('@/stores/auth', () => ({ useAuthStore: () => ({ hasPermission: () => true }) }))

const draftBom = {
  id: 7,
  finishedItemId: 1,
  finishedItemName: '标准控制柜',
  versionNo: 'V1',
  status: 'DRAFT' as const,
  effectiveDate: '2026-08-18',
  remark: '初始备注',
  rowVersion: 0,
  itemCount: 1,
  items: [{ materialItemId: 4, materialName: '冷轧钢板', quantity: 2.5, lossRate: 0, unit: '张', sequenceNo: 1 }],
}

describe('BOM page', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    vi.mocked(bomApi.list).mockResolvedValue({ total: 1, page: 1, pageSize: 100, records: [draftBom] })
    vi.mocked(bomApi.get).mockResolvedValue(draftBom)
    vi.mocked(bomApi.update).mockRejectedValue(new Error('BOM 已被其他用户修改，请刷新后重试'))
    vi.mocked(loadLookup).mockResolvedValue([{ value: '1', label: '标准控制柜', code: 'FG-1', unit: '台' }])
    vi.spyOn(ElMessage, 'error').mockImplementation(vi.fn() as never)
  })

  it('keeps local BOM edits open after a stale update conflict', async () => {
    const BomPage = (await import('@/views/bom/index.vue')).default
    const wrapper = mount(BomPage, { attachTo: document.body, global: { plugins: [ElementPlus] } })
    await flushPromises()

    const edit = wrapper.findAll('button').find((button) => button.text().trim() === '编辑')
    expect(edit).toBeTruthy()
    await edit?.trigger('click')
    await flushPromises()

    const version = wrapper.get('input[aria-label="BOM 版本号"]')
    const remark = wrapper.get('textarea[aria-label="BOM 备注"]')
    const quantity = wrapper.get('input[aria-label="BOM 用量"]')
    await version.setValue('V1-LOCAL')
    await remark.setValue('保留的备注')
    await quantity.setValue('4.25')
    const listCallsBeforeSave = vi.mocked(bomApi.list).mock.calls.length

    await wrapper.findAll('button').find((button) => button.text().trim() === '保存草稿')?.trigger('click')
    await flushPromises()

    expect(bomApi.update).toHaveBeenCalledWith(7, expect.objectContaining({ versionNo: 'V1-LOCAL', remark: '保留的备注' }))
    expect(wrapper.find('.el-drawer').isVisible()).toBe(true)
    expect((version.element as HTMLInputElement).value).toBe('V1-LOCAL')
    expect((remark.element as HTMLTextAreaElement).value).toBe('保留的备注')
    expect(Number((quantity.element as HTMLInputElement).value)).toBe(4.25)
    expect(bomApi.list).toHaveBeenCalledTimes(listCallsBeforeSave)
    wrapper.unmount()
  })
})
