import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import BusinessTablePage from '@/components/common/BusinessTablePage.vue'
import SalesReport from '@/views/reports/sales.vue'
import { apiAdapter } from '@/api/adapter'
import { mockService, resetMockData } from '@/mock/service'
import type { BusinessPageConfig, BusinessRecord, PageResult } from '@/types/common'

const formatMocks = vi.hoisted(() => ({ downloadBlob: vi.fn(), downloadCsv: vi.fn() }))

vi.mock('@/api/lookups', () => ({ loadLookup: vi.fn().mockResolvedValue([]) }))
vi.mock('@/utils/format', () => ({
  downloadBlob: formatMocks.downloadBlob,
  downloadCsv: formatMocks.downloadCsv,
  formatMoney: (value: number) => String(value),
  formatNumber: (value: number) => String(value),
}))

const config: BusinessPageConfig = {
  module: 'customers',
  title: '客户列表',
  searchFields: [{ key: 'customerName', label: '客户名称' }],
  columns: [{ key: 'customerName', label: '客户名称' }],
  formFields: [],
  canCreate: false,
  canEdit: false,
  canDelete: false,
}

const rows = Array.from({ length: 205 }, (_, index): BusinessRecord => ({
  id: index + 1,
  customerName: `匹配客户 ${String(index + 1).padStart(3, '0')}`,
  status: 'ACTIVE',
}))

const report = {
  summary: { salesAmount: 100, costAmount: 60, grossProfit: 40, grossMargin: 40, orderCount: 1, averageOrderValue: 100 },
  trend: [{ month: '2024-06', orderCount: 1, salesAmount: 100, costAmount: 60 }],
  category: [{ name: '电子产品', value: 100 }],
  customerTop: [{ name: '客户 A', value: 100 }],
  details: { total: 1, page: 1, pageSize: 10, records: [{ month: '2024-06', orderCount: 1, salesAmount: 100, costAmount: 60, grossProfit: 40, grossMargin: 40 }] },
}

describe('Mock export lifecycle', () => {
  beforeEach(() => {
    vi.stubGlobal('matchMedia', vi.fn().mockReturnValue({ matches: false, addEventListener: vi.fn(), removeEventListener: vi.fn() }))
    vi.stubGlobal('ResizeObserver', class {
      observe() {}
      unobserve() {}
      disconnect() {}
    })
    vi.spyOn(apiAdapter, 'list').mockImplementation(async (_module, query) => {
      const filtered = rows.filter((row) => !query.customerName || String(row.customerName).includes(String(query.customerName)))
      const start = (query.page - 1) * query.pageSize
      return { total: filtered.length, page: query.page, pageSize: query.pageSize, records: filtered.slice(start, start + query.pageSize) } as PageResult<BusinessRecord>
    })
    vi.spyOn(apiAdapter, 'report').mockResolvedValue(report)
  })

  afterEach(() => {
    resetMockData()
    vi.useRealTimers()
    vi.restoreAllMocks()
    vi.unstubAllGlobals()
    formatMocks.downloadBlob.mockReset()
    formatMocks.downloadCsv.mockReset()
    document.body.replaceChildren()
  })

  it('exports all 205 matching Mock service rows without applying the page size', async () => {
    vi.useFakeTimers()
    const creates = Array.from({ length: 205 }, (_, index) => mockService.create('customers', {
      customerName: `Task 9 export match ${String(index + 1).padStart(3, '0')}`,
      status: 'ACTIVE',
    }))
    await vi.runAllTimersAsync()
    await Promise.all(creates)

    const pending = mockService.export('customers', {
      page: 1,
      pageSize: 10,
      customerName: 'Task 9 export match',
    })
    await vi.runAllTimersAsync()
    const exported = await pending
    const customerRows = exported as BusinessRecord[]

    expect(customerRows).toHaveLength(205)
    expect(customerRows.every((row) => String(row.customerName).includes('Task 9 export match'))).toBe(true)
  })

  it('exports all 205 filtered business rows instead of the visible page and keeps the filter', async () => {
    vi.spyOn(apiAdapter, 'export').mockImplementation(async (_module, query = {}) => rows.filter((row) =>
      !('customerName' in query) || !query.customerName || String(row.customerName).includes(String(query.customerName)),
    ))
    const wrapper = mount(BusinessTablePage, {
      attachTo: document.body,
      props: { config },
      global: { plugins: [createPinia(), ElementPlus] },
    })
    await flushPromises()
    const input = wrapper.findComponent({ name: 'ElInput' })
    input.vm.$emit('update:modelValue', '匹配客户')
    await wrapper.vm.$nextTick()
    await wrapper.findAll('button').find((button) => button.text() === '查询')!.trigger('click')
    await flushPromises()
    expect(wrapper.findAll('.el-table__body tr')).toHaveLength(10)

    await wrapper.findAll('button').find((button) => button.text() === '导出')!.trigger('click')
    await flushPromises()

    expect(apiAdapter.export).toHaveBeenCalledWith('customers', expect.objectContaining({ customerName: '匹配客户', page: 1, pageSize: 10 }))
    expect(formatMocks.downloadCsv).toHaveBeenCalledWith('客户列表-mock', rows)
    wrapper.unmount()
  })

  it('blocks duplicate business exports and restores the button after completion', async () => {
    let resolveExport!: (records: BusinessRecord[]) => void
    const exportRequest = vi.spyOn(apiAdapter, 'export').mockImplementation(() => new Promise((resolve) => { resolveExport = resolve }) as never)
    const wrapper = mount(BusinessTablePage, {
      attachTo: document.body,
      props: { config },
      global: { plugins: [createPinia(), ElementPlus] },
    })
    await flushPromises()
    const exportButton = wrapper.findAll('button').find((button) => button.text() === '导出')!

    await exportButton.trigger('click')
    await exportButton.trigger('click')
    expect(exportRequest).toHaveBeenCalledTimes(1)
    expect(exportButton.attributes('disabled')).toBeDefined()
    expect(exportButton.find('.is-loading').exists() || exportButton.classes().includes('is-loading')).toBe(true)

    resolveExport(rows)
    await flushPromises()
    expect(exportButton.attributes('disabled')).toBeUndefined()
    wrapper.unmount()
  })

  it('blocks duplicate report exports and restores the button after completion', async () => {
    let resolveExport!: (records: typeof report.details.records) => void
    const exportRequest = vi.spyOn(apiAdapter, 'export').mockImplementation(() => new Promise((resolve) => { resolveExport = resolve }) as never)
    const wrapper = mount(SalesReport, {
      attachTo: document.body,
      global: { plugins: [ElementPlus], stubs: { EChart: true } },
    })
    await flushPromises()
    const exportButton = wrapper.findAll('button').find((button) => button.text() === '导出')!

    await exportButton.trigger('click')
    await exportButton.trigger('click')
    expect(exportRequest).toHaveBeenCalledTimes(1)
    expect(exportButton.attributes('disabled')).toBeDefined()

    resolveExport(report.details.records)
    await flushPromises()
    expect(exportButton.attributes('disabled')).toBeUndefined()
    expect(formatMocks.downloadCsv).toHaveBeenCalledWith('销售报表-mock', report.details.records)
    wrapper.unmount()
  })
})
