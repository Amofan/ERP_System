import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import SalesReport from '@/views/reports/sales.vue'
import { apiAdapter } from '@/api/adapter'
import { loadLookup } from '@/api/lookups'

const formatMocks = vi.hoisted(() => ({ downloadBlob: vi.fn(), downloadCsv: vi.fn() }))

vi.mock('@/api/lookups', () => ({ loadLookup: vi.fn() }))
vi.mock('@/utils/format', () => ({
  downloadBlob: formatMocks.downloadBlob,
  downloadCsv: formatMocks.downloadCsv,
  formatMoney: (value: number) => String(value),
}))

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

  it('exports every filtered Mock detail group while the visible page is page two', async () => {
    const allDetails = Array.from({ length: 15 }, (_, index) => ({
      month: `2024-${String(15 - index).padStart(2, '0')}`,
      orderCount: 1,
      salesAmount: index + 1,
      costAmount: index + 1,
      grossProfit: 0,
      grossMargin: 0,
    }))
    vi.spyOn(apiAdapter, 'export').mockResolvedValue(allDetails)
    const wrapper = mount(SalesReport, {
      global: { plugins: [ElementPlus], stubs: { EChart: true } },
    })
    await flushPromises()
    const pagination = wrapper.findComponent({ name: 'ElPagination' })
    pagination.vm.$emit('current-change', 2)
    await flushPromises()

    await wrapper.findAll('button').find((button) => button.text() === '导出')!.trigger('click')
    await flushPromises()

    expect(pagination.props('currentPage')).toBe(2)
    expect(apiAdapter.export).toHaveBeenCalledWith('reports', expect.objectContaining({ page: 2, pageSize: 10 }))
    expect(formatMocks.downloadCsv).toHaveBeenCalledWith('销售分析-mock', allDetails)
    wrapper.unmount()
  })

  it('renders adapter-returned KPI, trend, and category values for a default Mock-shaped response', async () => {
    const adapterReport = {
      ...report,
      summary: { salesAmount: 987654, costAmount: 123456, grossProfit: 864198, grossMargin: 87.5, orderCount: 42, averageOrderValue: 23515.57 },
      trend: [{ month: '2099-01', orderCount: 42, salesAmount: 987654, costAmount: 123456 }],
      category: [{ name: '适配器分类', value: 73.25 }],
    }
    vi.spyOn(apiAdapter, 'report').mockResolvedValue(adapterReport)

    const wrapper = mount(SalesReport, {
      global: { plugins: [ElementPlus], stubs: { EChart: true } },
    })
    await flushPromises()

    expect(wrapper.find('.report-kpis').text()).toContain('987,654')
    expect(wrapper.find('.report-kpis').text()).toContain('123,456')
    const charts = wrapper.findAllComponents({ name: 'EChart' })
    const trend = charts[0].props('option') as { xAxis: { data: string[] }; series: { data: number[] }[] }
    const categories = charts[1].props('option') as {
      legend?: unknown
      series: { center: string[]; data: { name: string; value: number }[] }[]
    }
    expect(trend.xAxis.data).toEqual(['2099-01'])
    expect(trend.series.map((series) => series.data)).toEqual([[987654], [123456]])
    expect(categories.series[0].data).toEqual([{ name: '适配器分类', value: 73.25 }])
    expect(categories.legend).toBeUndefined()
    expect(categories.series[0].center).toEqual(['50%', '50%'])
    wrapper.unmount()
  })
})
