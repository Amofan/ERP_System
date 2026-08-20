import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import SalesReport from '@/views/reports/sales.vue'
import { apiAdapter } from '@/api/adapter'
import { loadLookup } from '@/api/lookups'

vi.mock('@/api/lookups', () => ({ loadLookup: vi.fn() }))

const report = {
  summary: { salesAmount: 100, costAmount: 60, grossProfit: 40, grossMargin: 40, orderCount: 1, averageOrderValue: 100 },
  trend: [{ month: '2024-06', orderCount: 1, salesAmount: 100, costAmount: 60 }],
  category: [{ name: '电子产品', value: 100 }],
  customerTop: [{ name: '客户 A', value: 100 }],
  details: { total: 11, page: 1, pageSize: 10, records: [{ month: '2024-06', orderCount: 1, salesAmount: 100, costAmount: 60, grossProfit: 40, grossMargin: 40 }] },
}

describe('sales report lookup filters', () => {
  beforeEach(() => {
    vi.spyOn(apiAdapter, 'report').mockResolvedValue(report)
    vi.mocked(loadLookup).mockImplementation(async (key) => {
      if (key === 'categories') return [{ value: '电子产品', label: '电子产品' }]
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
      customer: '自由客户', category: '', page: 1, pageSize: 10,
    }))

    autocomplete.vm.$emit('select', { value: 7, label: '客户 A' })
    selects[0].vm.$emit('update:modelValue', '电子产品')
    selects[1].vm.$emit('update:modelValue', 3)
    await wrapper.get('button').trigger('click')
    expect(apiAdapter.report).toHaveBeenLastCalledWith(expect.objectContaining({
      customer: '', customerId: 7, category: '电子产品', salespersonId: 3,
    }))
    wrapper.unmount()
  })

  it('resets to page one for filters and page size, uses page two, and renders the shared empty state', async () => {
    const wrapper = mount(SalesReport, {
      global: { plugins: [ElementPlus], stubs: { EChart: true } },
    })
    await flushPromises()
    const pagination = wrapper.findComponent({ name: 'ElPagination' })
    expect(pagination.exists()).toBe(true)

    pagination.vm.$emit('current-change', 2)
    await flushPromises()
    expect(apiAdapter.report).toHaveBeenLastCalledWith(expect.objectContaining({ page: 2, pageSize: 10 }))

    const autocomplete = wrapper.findComponent({ name: 'ElAutocomplete' })
    autocomplete.vm.$emit('input', '北京')
    await wrapper.get('button').trigger('click')
    expect(apiAdapter.report).toHaveBeenLastCalledWith(expect.objectContaining({ customer: '北京', page: 1, pageSize: 10 }))

    pagination.vm.$emit('size-change', 20)
    await flushPromises()
    expect(apiAdapter.report).toHaveBeenLastCalledWith(expect.objectContaining({ page: 1, pageSize: 20 }))

    vi.spyOn(apiAdapter, 'report').mockResolvedValue({ ...report, details: { total: 0, page: 1, pageSize: 20, records: [] } })
    await wrapper.get('button').trigger('click')
    await flushPromises()
    expect(wrapper.findComponent({ name: 'EmptyState' }).exists()).toBe(true)
    wrapper.unmount()
  })
})
