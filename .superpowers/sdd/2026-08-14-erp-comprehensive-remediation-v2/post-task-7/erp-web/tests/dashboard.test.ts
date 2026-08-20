import { afterEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import Dashboard from '@/views/dashboard/index.vue'
import { apiAdapter } from '@/api/adapter'
import { mockService, resetMockData } from '@/mock/service'

const dashboardData = {
  summary: [
    { key: 'salesOrderAmount', label: '销售订单金额', value: 12345, change: 12.5, available: true, icon: 'ShoppingCart', color: '#4c8dff' },
    { key: 'inventoryValue', label: '库存总价值', value: 23456, change: null, available: false, icon: 'Box', color: '#7c5cfc' },
  ],
  months: ['2024-02', '2024-03', '2024-04', '2024-05', '2024-06', '2024-07'],
  salesTrend: [0, 0, 0, 0, 100, 150],
  productRatio: [{ name: '电子产品', value: 100 }],
  todos: [],
  recentDocuments: [],
  inventoryAlerts: [],
}

const mountDashboard = () => mount(Dashboard, {
  global: { plugins: [ElementPlus], stubs: { EChart: true, RouterLink: true } },
})

describe('dashboard', () => {
  afterEach(() => vi.restoreAllMocks())

  it('keeps Mock trend lengths aligned with every allowed dashboard range', async () => {
    resetMockData()
    const [sixMonths, nineMonths, twelveMonths] = await Promise.all([
      mockService.dashboard('6m'),
      mockService.dashboard('9m'),
      mockService.dashboard('12m'),
    ])

    expect(sixMonths.months).toHaveLength(6)
    expect(nineMonths.months).toHaveLength(9)
    expect(twelveMonths.months).toHaveLength(12)
    expect(sixMonths.salesTrend).toHaveLength(6)
    expect(nineMonths.salesTrend).toHaveLength(9)
    expect(twelveMonths.salesTrend).toHaveLength(12)
  })

  it('defaults to 6m, displays unavailable changes, sends selected range, and formats the summary sales total in the chart center', async () => {
    const dashboard = vi.spyOn(apiAdapter, 'dashboard').mockResolvedValue(dashboardData)
    const wrapper = mountDashboard()
    await flushPromises()

    expect(dashboard).toHaveBeenCalledWith('6m')
    expect(wrapper.text()).toContain('暂无环比')
    expect(wrapper.find('.ratio-total').text()).toContain('12,345.00')
    expect(wrapper.find('.ratio-total').text()).not.toContain('1,234,567')

    wrapper.findComponent({ name: 'ElSelect' }).vm.$emit('update:modelValue', '12m')
    await flushPromises()
    expect(dashboard).toHaveBeenLastCalledWith('12m')
    wrapper.unmount()
  })

  it('keeps a visible loading state before data resolves and shows a retryable error when loading fails', async () => {
    let rejectDashboard: (error: Error) => void = () => undefined
    vi.spyOn(apiAdapter, 'dashboard').mockReturnValue(new Promise((_, reject) => { rejectDashboard = reject }))
    const wrapper = mountDashboard()

    expect(wrapper.find('[aria-label="工作台加载中"]').exists()).toBe(true)
    rejectDashboard(new Error('dashboard unavailable'))
    await flushPromises()
    expect(wrapper.text()).toContain('dashboard unavailable')
    expect(wrapper.text()).toContain('重新加载')
    wrapper.unmount()
  })
})
