import { afterEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import Dashboard from '@/views/dashboard/index.vue'
import { apiAdapter } from '@/api/adapter'
import { mockService, resetMockData } from '@/mock/service'

const dashboardData = {
  summary: [
    { key: 'salesOrderAmount', label: '销售订单金额', value: 12345, change: 50, available: true, icon: 'ShoppingCart', color: '#4c8dff' },
    { key: 'purchaseOrderAmount', label: '采购订单金额', value: 23456, change: -50, available: true, icon: 'ShoppingBag', color: '#21b890' },
    { key: 'productionOrderCount', label: '生产订单数', value: 3, change: 0, available: true, icon: 'SetUp', color: '#6f9dfb', count: true },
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
  afterEach(() => {
    vi.restoreAllMocks()
    delete (apiAdapter as { dashboardTrend?: unknown }).dashboardTrend
  })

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
    await expect(mockService.dashboard('7m' as never)).rejects.toThrow('range')
  })

  it('loads the full dashboard on mount, fetches only the selected trend, formats changes, and uses the summary sales total in the chart center', async () => {
    const dashboard = vi.spyOn(apiAdapter, 'dashboard').mockResolvedValue(dashboardData)
    const dashboardTrend = vi.fn().mockResolvedValue([
      { month: '2024-07', value: 200 },
      { month: '2024-08', value: 300 },
    ])
    Object.defineProperty(apiAdapter, 'dashboardTrend', { configurable: true, value: dashboardTrend })
    const wrapper = mountDashboard()
    await flushPromises()

    expect(dashboard).toHaveBeenCalledWith('6m')
    expect(wrapper.text()).toContain('ERP经营看板')
    expect(wrapper.text()).toContain('本月销售订单额')
    expect(wrapper.text()).toContain('待生产任务')
    expect(wrapper.text()).toContain('库存预警')
    expect(wrapper.text()).toContain('待回款金额')
    expect(wrapper.text()).toContain('暂无环比')
    expect(wrapper.text()).toContain('↑ 50.0%')
    expect(wrapper.findAll('.kpi-card')[0].find('b').classes()).toContain('up')
    expect(wrapper.findAll('.kpi-card')).toHaveLength(4)
    expect(wrapper.find('.ratio-total').text()).toContain('12,345.00')
    expect(wrapper.find('.ratio-total').text()).not.toContain('1,234,567')

    wrapper.findComponent({ name: 'ElSelect' }).vm.$emit('update:modelValue', '12m')
    await flushPromises()
    expect(dashboard).toHaveBeenCalledTimes(1)
    expect(dashboardTrend).toHaveBeenLastCalledWith('12m')
    wrapper.unmount()
  })

  it('derives product-category legend percentages from sales amounts instead of rendering the amounts as percentages', async () => {
    vi.spyOn(apiAdapter, 'dashboard').mockResolvedValue({
      ...dashboardData,
      productRatio: [
        { name: '机械设备', value: 63890 },
        { name: '电子产品', value: 63278 },
        { name: '原材料', value: 2345 },
        { name: '办公用品', value: 9856 },
      ],
    })
    const wrapper = mountDashboard()
    await flushPromises()

    const charts = wrapper.findAllComponents({ name: 'EChart' })
    const ratio = charts[1].props('option') as {
      tooltip: { formatter: string }
      legend: { formatter: (name: string) => string }
    }

    expect(ratio.legend.formatter('机械设备')).toBe('机械设备  45.8%')
    expect(ratio.legend.formatter('电子产品')).toBe('电子产品  45.4%')
    expect(ratio.legend.formatter('原材料')).toBe('原材料  1.7%')
    expect(ratio.legend.formatter('办公用品')).toBe('办公用品  7.1%')
    expect(ratio.tooltip.formatter).toBe('{b}: {d}%')
    wrapper.unmount()
  })

  it('requests a fresh complete dashboard after the page unmounts and remounts', async () => {
    const dashboard = vi.spyOn(apiAdapter, 'dashboard').mockResolvedValue(dashboardData)
    const first = mountDashboard()
    await flushPromises()
    first.unmount()

    const second = mountDashboard()
    await flushPromises()

    expect(dashboard).toHaveBeenCalledTimes(2)
    expect(dashboard).toHaveBeenNthCalledWith(1, '6m')
    expect(dashboard).toHaveBeenNthCalledWith(2, '6m')
    second.unmount()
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
