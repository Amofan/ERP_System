import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import SalesReport from '@/views/reports/sales.vue'
import { apiAdapter } from '@/api/adapter'
import { loadLookup } from '@/api/lookups'

vi.mock('@/api/lookups', () => ({ loadLookup: vi.fn() }))

const report = {
  summary: [], months: [], sales: [], costs: [], categories: [], customerTop: [], details: [],
}

describe('sales report lookup filters', () => {
  beforeEach(() => {
    vi.spyOn(apiAdapter, 'report').mockResolvedValue(report)
    vi.mocked(loadLookup).mockImplementation(async (key) => {
      if (key === 'categories') return [{ value: '电子元器件', label: '电子元器件' }]
      if (key === 'salespersons') return [{ value: 3, label: '张三', code: 'zhangsan' }]
      return [{ value: 7, label: '客户 A', code: 'C0007' }]
    })
  })

  afterEach(() => vi.restoreAllMocks())

  it('sends numeric IDs for selected suggestions and legacy customer text only for free input', async () => {
    const wrapper = mount(SalesReport, {
      global: { plugins: [ElementPlus], stubs: { EChart: true } },
    })
    await flushPromises()
    const autocomplete = wrapper.findComponent({ name: 'ElAutocomplete' })
    const selects = wrapper.findAllComponents({ name: 'ElSelect' })

    autocomplete.vm.$emit('input', '自由客户')
    await wrapper.get('button').trigger('click')
    expect(apiAdapter.report).toHaveBeenLastCalledWith(expect.objectContaining({
      customer: '自由客户', customerId: undefined, category: '', salespersonId: undefined,
    }))

    autocomplete.vm.$emit('select', { value: 7, label: '客户 A' })
    selects[0].vm.$emit('update:modelValue', '电子元器件')
    selects[1].vm.$emit('update:modelValue', 3)
    await wrapper.get('button').trigger('click')
    expect(apiAdapter.report).toHaveBeenLastCalledWith(expect.objectContaining({
      customer: '', customerId: 7, category: '电子元器件', salespersonId: 3,
    }))
    wrapper.unmount()
  })
})
