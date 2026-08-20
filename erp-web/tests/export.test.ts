import type { AxiosAdapter, AxiosResponse, InternalAxiosRequestConfig } from 'axios'
import { AxiosError } from 'axios'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import ElementPlus, { ElMessage } from 'element-plus'
import BusinessTablePage from '@/components/common/BusinessTablePage.vue'
import SalesReport from '@/views/reports/sales.vue'
import { apiAdapter } from '@/api/adapter'
import { mockService, resetMockData } from '@/mock/service'
import request, { requestBlob } from '@/utils/request'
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

const axiosResponse = (config: InternalAxiosRequestConfig, data: unknown, status: number, headers: Record<string, string> = {}): AxiosResponse => ({
  config,
  data,
  headers,
  status,
  statusText: 'Error',
})

const rejectBlob = (message: string, status = 400): AxiosAdapter => (config) => Promise.reject(new AxiosError(
  `Request failed with status code ${status}`,
  AxiosError.ERR_BAD_RESPONSE,
  config,
  undefined,
  axiosResponse(config, new Blob([JSON.stringify({ message })], { type: 'application/json' }), status, { 'content-type': 'application/json' }),
))

describe('Mock export lifecycle', () => {
  const originalAdapter = request.defaults.adapter

  beforeEach(() => {
    localStorage.clear()
    window.history.replaceState({}, '', '/')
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
    request.defaults.adapter = originalAdapter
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
    expect(formatMocks.downloadCsv).toHaveBeenCalledWith('家具销售分析-mock', report.details.records)
    wrapper.unmount()
  })

  it('shows one message and restores busy after a rejected real business export', async () => {
    request.defaults.adapter = rejectBlob('客户导出失败')
    vi.spyOn(apiAdapter, 'export').mockImplementation(() => requestBlob({ method: 'get', url: '/export/customers' }) as never)
    const message = vi.spyOn(ElMessage, 'error')
    const wrapper = mount(BusinessTablePage, {
      attachTo: document.body,
      props: { config },
      global: { plugins: [createPinia(), ElementPlus] },
    })
    await flushPromises()
    const exportButton = wrapper.findAll('button').find((button) => button.text() === '导出')!

    await exportButton.trigger('click')
    await vi.waitFor(() => expect(exportButton.attributes('disabled')).toBeUndefined())

    expect(message).toHaveBeenCalledTimes(1)
    expect(message).toHaveBeenCalledWith('客户导出失败')
    wrapper.unmount()
  })

  it('shows one timeout message and restores busy after a rejected real report export', async () => {
    request.defaults.adapter = (config) => Promise.reject(new AxiosError(
      'timeout of 15000ms exceeded',
      AxiosError.ECONNABORTED,
      config,
    ))
    vi.spyOn(apiAdapter, 'export').mockImplementation(() => requestBlob({ method: 'get', url: '/reports/sales/export' }) as never)
    const message = vi.spyOn(ElMessage, 'error')
    const wrapper = mount(SalesReport, {
      attachTo: document.body,
      global: { plugins: [ElementPlus], stubs: { EChart: true } },
    })
    await flushPromises()
    const exportButton = wrapper.findAll('button').find((button) => button.text() === '导出')!

    await exportButton.trigger('click')
    await vi.waitFor(() => expect(exportButton.attributes('disabled')).toBeUndefined())

    expect(message).toHaveBeenCalledTimes(1)
    expect(message).toHaveBeenCalledWith('请求超时，请稍后重试')
    wrapper.unmount()
  })

  it('shows one message, redirects and restores busy after a rejected real 401 export', async () => {
    request.defaults.adapter = rejectBlob('登录已过期', 401)
    vi.spyOn(apiAdapter, 'export').mockImplementation(() => requestBlob({ method: 'get', url: '/export/customers' }) as never)
    const message = vi.spyOn(ElMessage, 'error')
    const wrapper = mount(BusinessTablePage, {
      attachTo: document.body,
      props: { config },
      global: { plugins: [createPinia(), ElementPlus] },
    })
    await flushPromises()
    const exportButton = wrapper.findAll('button').find((button) => button.text() === '导出')!

    await exportButton.trigger('click')
    await vi.waitFor(() => expect(exportButton.attributes('disabled')).toBeUndefined())

    expect(message).toHaveBeenCalledTimes(1)
    expect(message).toHaveBeenCalledWith('登录已过期')
    expect(window.location.pathname).toBe('/login')
    wrapper.unmount()
  })

  it('keeps one page-owned message and restores busy for a rejected Mock export', async () => {
    vi.spyOn(apiAdapter, 'export').mockRejectedValue(new Error('Mock 导出失败'))
    const message = vi.spyOn(ElMessage, 'error')
    const wrapper = mount(BusinessTablePage, {
      attachTo: document.body,
      props: { config },
      global: { plugins: [createPinia(), ElementPlus] },
    })
    await flushPromises()
    const exportButton = wrapper.findAll('button').find((button) => button.text() === '导出')!

    await exportButton.trigger('click')
    await vi.waitFor(() => expect(exportButton.attributes('disabled')).toBeUndefined())

    expect(message).toHaveBeenCalledTimes(1)
    expect(message).toHaveBeenCalledWith('Mock 导出失败')
    wrapper.unmount()
  })
})
