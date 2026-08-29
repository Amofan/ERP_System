import { describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import type { ProductBomItem } from '@/types/catalog'

vi.mock('@/api/lookups', () => ({ loadLookup: vi.fn().mockResolvedValue([]) }))

const baseBomRecord = {
  id: 1, finishedItemId: 1, versionNo: 'V1', status: 'DRAFT' as const, rowVersion: 0, itemCount: 1,
  items: [{ materialItemId: 4, materialName: '冷轧钢板', quantity: 1, lossRate: 0, unit: '张', sequenceNo: 1 }],
}
const invalidItems: [string, ProductBomItem][] = [
  ['quantity=0', { ...baseBomRecord.items[0], quantity: 0 }],
  ['quantity=NaN', { ...baseBomRecord.items[0], quantity: Number.NaN }],
  ['quantity=Infinity', { ...baseBomRecord.items[0], quantity: Number.POSITIVE_INFINITY }],
  ['quantity=1.00001', { ...baseBomRecord.items[0], quantity: 1.00001 }],
  ['lossRate=-0.0001', { ...baseBomRecord.items[0], lossRate: -0.0001 }],
  ['lossRate=100.00001', { ...baseBomRecord.items[0], lossRate: 100.00001 }],
  ['lossRate=NaN', { ...baseBomRecord.items[0], lossRate: Number.NaN }],
  ['lossRate=Infinity', { ...baseBomRecord.items[0], lossRate: Number.POSITIVE_INFINITY }],
  ['lossRate=1.00001', { ...baseBomRecord.items[0], lossRate: 1.00001 }],
  ['sequenceNo=-1', { ...baseBomRecord.items[0], sequenceNo: -1 }],
  ['sequenceNo=NaN', { ...baseBomRecord.items[0], sequenceNo: Number.NaN }],
  ['sequenceNo=1.5', { ...baseBomRecord.items[0], sequenceNo: 1.5 }],
  ['sequenceNo=Infinity', { ...baseBomRecord.items[0], sequenceNo: Number.POSITIVE_INFINITY }],
]

describe('BOM editor', () => {
  it('adds material rows and keeps active versions read only', async () => {
    const BomEditorDrawer = (await import('@/components/bom/BomEditorDrawer.vue')).default
    const wrapper = mount(BomEditorDrawer, {
      attachTo: document.body,
      props: {
        modelValue: true,
        mode: 'view',
        record: { id: 1, finishedItemId: 1, versionNo: 'V1', status: 'ACTIVE', rowVersion: 1, itemCount: 1, items: [{ materialItemId: 4, materialName: '白蜡木板', quantity: 2.5, lossRate: 3, unit: '张', sequenceNo: 1 }] },
      },
      global: { plugins: [ElementPlus] },
    })
    await flushPromises()
    expect(wrapper.text()).toContain('白蜡木板')
    expect(wrapper.text()).toContain('启用版本只读')
    expect(wrapper.findAll('button').some((button) => button.text().includes('添加物料'))).toBe(false)
    wrapper.unmount()
  })

  it('moves and removes material rows while keeping sequence numbers continuous', async () => {
    const BomMaterialTable = (await import('@/components/bom/BomMaterialTable.vue')).default
    const wrapper = mount(BomMaterialTable, {
      props: {
        modelValue: [
          { materialItemId: 4, materialName: '冷轧钢板', quantity: 2.5, lossRate: 3, unit: '张', sequenceNo: 1 },
          { materialItemId: 5, materialName: '三相电机', quantity: 1, lossRate: 0, unit: '台', sequenceNo: 2 },
        ],
      },
      global: { plugins: [ElementPlus] },
    })
    await wrapper.find('button[aria-label="下移第 1 行物料"]').trigger('click')
    const moved = wrapper.emitted('update:modelValue')?.at(-1)?.[0] as ProductBomItem[]
    expect(moved.map((item) => [item.materialItemId, item.sequenceNo])).toEqual([[5, 1], [4, 2]])

    await wrapper.setProps({ modelValue: moved })
    await wrapper.findAll('button[aria-label="删除物料"]')[0].trigger('click')
    const removed = wrapper.emitted('update:modelValue')?.at(-1)?.[0] as ProductBomItem[]
    expect(removed).toEqual([expect.objectContaining({ materialItemId: 4, sequenceNo: 1 })])
  })

  it.each(invalidItems)('does not submit invalid BOM line value %s and keeps the drawer open', async (_, item) => {
    const BomEditorDrawer = (await import('@/components/bom/BomEditorDrawer.vue')).default
    const wrapper = mount(BomEditorDrawer, {
      attachTo: document.body,
      props: { modelValue: true, mode: 'edit', record: { ...baseBomRecord, items: [item] } },
      global: { plugins: [ElementPlus] },
    })
    await flushPromises()
    await wrapper.get('button[type="button"].el-button--primary').trigger('click')
    expect(wrapper.emitted('submit')).toBeUndefined()
    expect(wrapper.find('.el-drawer').isVisible()).toBe(true)
    wrapper.unmount()
  })

  it('renders history loading, empty and retryable error states', async () => {
    const BomVersionHistory = (await import('@/components/bom/BomVersionHistory.vue')).default
    const wrapper = mount(BomVersionHistory, { props: { versions: [], loading: true }, global: { plugins: [ElementPlus] } })
    expect(wrapper.text()).toContain('版本历史加载中')
    await wrapper.setProps({ loading: false })
    expect(wrapper.text()).toContain('暂无版本历史')
    await wrapper.setProps({ error: '版本历史加载失败' })
    expect(wrapper.text()).toContain('版本历史加载失败')
    await wrapper.find('button').trigger('click')
    expect(wrapper.emitted('retry')).toHaveLength(1)
  })
})
