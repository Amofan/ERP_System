import { describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import ElementPlus from 'element-plus'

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
})
