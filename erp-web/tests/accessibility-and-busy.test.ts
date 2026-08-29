import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import ElementPlus, { ElMessageBox } from 'element-plus'
import AppHeader from '@/components/layout/AppHeader.vue'
import BusinessTablePage from '@/components/common/BusinessTablePage.vue'
import ReceivablesView from '@/views/finance/receivables.vue'
import { apiAdapter } from '@/api/adapter'
import { useAppStore } from '@/stores/app'
import { useAuthStore } from '@/stores/auth'
import type { BusinessPageConfig, BusinessRecord, PageResult } from '@/types/common'

const emptyPage = (): PageResult<BusinessRecord> => ({ total: 0, page: 1, pageSize: 10, records: [] })

const actionConfig: BusinessPageConfig = {
  module: 'sales',
  title: '销售订单',
  searchFields: [],
  columns: [{ key: 'orderNo', label: '订单编号' }],
  formFields: [],
  canCreate: true,
  canDelete: true,
  canExport: true,
  rowActions: [{ key: 'approve', label: '审核' }],
}

const deferred = <T,>() => {
  let resolve!: (value: T) => void
  let reject!: (reason?: unknown) => void
  const promise = new Promise<T>((done, fail) => { resolve = done; reject = fail })
  return { promise, resolve, reject }
}

describe('accessible Header behavior', () => {
  beforeEach(() => {
    localStorage.clear()
    vi.stubGlobal('ResizeObserver', class {
      observe() {}
      unobserve() {}
      disconnect() {}
    })
  })

  afterEach(() => {
    vi.restoreAllMocks()
    vi.unstubAllGlobals()
    document.body.replaceChildren()
  })

  it('gives Header controls stable Chinese names and routes a matching page search', async () => {
    const pinia = createPinia()
    setActivePinia(pinia)
    const auth = useAuthStore(pinia)
    auth.token = 'test-token'
    auth.user = { id: 1, username: 'admin', realName: '张管理员', roles: ['SUPER_ADMIN'], permissions: [] }
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/dashboard', component: { template: '<div />' }, meta: { title: '工作台', group: '首页' } },
        { path: '/sales/orders', component: { template: '<div />' }, meta: { title: '销售订单', group: '销售管理' } },
      ],
    })
    await router.push('/dashboard')
    await router.isReady()
    const wrapper = mount(AppHeader, {
      attachTo: document.body,
      global: { plugins: [pinia, router, ElementPlus] },
    })

    const namedButtons = ['切换侧栏', '搜索页面', '切换全屏', '打开应用菜单', '查看通知', '打开用户菜单']
    namedButtons.forEach((name) => expect(wrapper.find(`button[aria-label="${name}"]`).exists(), name).toBe(true))
    const sidebarButton = wrapper.get('button[aria-label="切换侧栏"]')
    const sidebarElement = sidebarButton.element as HTMLButtonElement
    sidebarElement.focus()
    expect(document.activeElement).toBe(sidebarButton.element)
    sidebarElement.click()
    expect(useAppStore(pinia).collapsed).toBe(true)

    const input = wrapper.get('input[aria-label="全局页面搜索"]')
    await input.setValue('销售订单')
    await flushPromises()
    expect(wrapper.text()).toContain('/sales/orders')
    await wrapper.get('button[data-route="/sales/orders"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/sales/orders')

    await input.setValue('不存在的页面')
    await flushPromises()
    expect(wrapper.text()).toContain('暂无匹配页面')
    wrapper.unmount()
  })

  it('keeps an empty page search open on repeated icon clicks and closes it after an outside click', async () => {
    const pinia = createPinia()
    setActivePinia(pinia)
    const auth = useAuthStore(pinia)
    auth.token = 'test-token'
    auth.user = { id: 1, username: 'admin', realName: '张管理员', roles: ['SUPER_ADMIN'], permissions: [] }
    const router = createRouter({ history: createMemoryHistory(), routes: [{ path: '/dashboard', component: { template: '<div />' }, meta: { title: '工作台', group: '首页' } }] })
    await router.push('/dashboard')
    await router.isReady()
    const wrapper = mount(AppHeader, { attachTo: document.body, global: { plugins: [pinia, router, ElementPlus] } })

    const searchButton = wrapper.get('button[aria-label="搜索页面"]')
    await searchButton.trigger('click')
    await flushPromises()
    expect(wrapper.text()).toContain('暂无匹配页面')

    await searchButton.trigger('click')
    await flushPromises()
    expect(wrapper.text()).toContain('暂无匹配页面')

    document.body.dispatchEvent(new MouseEvent('pointerdown', { bubbles: true }))
    await flushPromises()
    expect(wrapper.text()).not.toContain('暂无匹配页面')
    expect(wrapper.get('input[aria-label="全局页面搜索"]').attributes('aria-expanded')).toBe('false')
    wrapper.unmount()
  })

  it('shows a real profile summary and an explicit empty notification list', async () => {
    const pinia = createPinia()
    setActivePinia(pinia)
    const auth = useAuthStore(pinia)
    auth.token = 'test-token'
    auth.user = { id: 1, username: 'admin', realName: '张管理员', roles: ['SUPER_ADMIN'], permissions: [] }
    const router = createRouter({ history: createMemoryHistory(), routes: [{ path: '/', component: { template: '<div />' } }, { path: '/login', component: { template: '<div />' } }] })
    await router.push('/')
    await router.isReady()
    const wrapper = mount(AppHeader, { attachTo: document.body, global: { plugins: [pinia, router, ElementPlus] } })

    await wrapper.get('button[aria-label="查看通知"]').trigger('click')
    await flushPromises()
    expect(document.body.textContent).toContain('暂无通知')
    expect(document.body.textContent).not.toContain('12 条未读')

    ;(wrapper.vm as unknown as { handleCommand: (command: string) => void }).handleCommand('profile')
    await flushPromises()
    expect(document.body.textContent).toContain('个人信息摘要')
    expect(document.body.textContent).toContain('admin')
    wrapper.unmount()
  })
})

describe('request-level busy guards', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.stubGlobal('matchMedia', vi.fn().mockReturnValue({ matches: false, addEventListener: vi.fn(), removeEventListener: vi.fn() }))
    vi.stubGlobal('ResizeObserver', class {
      observe() {}
      unobserve() {}
      disconnect() {}
    })
    vi.spyOn(apiAdapter, 'list').mockResolvedValue(emptyPage())
  })

  afterEach(() => {
    vi.restoreAllMocks()
    vi.unstubAllGlobals()
    document.body.replaceChildren()
  })

  const mountPage = async () => {
    const wrapper = mount(BusinessTablePage, {
      attachTo: document.body,
      props: { config: actionConfig },
      global: { plugins: [createPinia(), ElementPlus] },
    })
    await flushPromises()
    return wrapper
  }

  it('allows only one pending save request', async () => {
    const request = deferred<BusinessRecord>()
    const create = vi.spyOn(apiAdapter, 'create').mockReturnValue(request.promise)
    const wrapper = await mountPage()
    const page = wrapper.vm as unknown as { save: (payload: Record<string, unknown>) => Promise<void> }

    const first = page.save({ orderNo: 'SO-1' })
    const second = page.save({ orderNo: 'SO-1' })
    expect(create).toHaveBeenCalledTimes(1)

    request.resolve({ id: 1, orderNo: 'SO-1' })
    await Promise.all([first, second])
    wrapper.unmount()
  })

  it.each([
    ['delete', { key: 'delete', label: '删除' }],
    ['approve', { key: 'approve', label: '审核' }],
  ])('allows only one pending %s action per record', async (_name, rowAction) => {
    vi.spyOn(ElMessageBox, 'confirm').mockImplementation(() => Promise.resolve('confirm') as ReturnType<typeof ElMessageBox.confirm>)
    const request = deferred<void | BusinessRecord>()
    const remove = vi.spyOn(apiAdapter, 'remove').mockReturnValue(request.promise as Promise<void>)
    const action = vi.spyOn(apiAdapter, 'action').mockReturnValue(request.promise as Promise<BusinessRecord>)
    const wrapper = await mountPage()
    const row = { id: 7, orderNo: 'SO-7' }
    const page = wrapper.vm as unknown as { handleAction: (record: BusinessRecord, action: { key: string; label: string }) => Promise<void> }

    const first = page.handleAction(row, rowAction)
    await flushPromises()
    const second = page.handleAction(row, rowAction)
    expect(rowAction.key === 'delete' ? remove : action).toHaveBeenCalledTimes(1)

    request.resolve(rowAction.key === 'delete' ? undefined : row)
    await Promise.all([first, second])
    wrapper.unmount()
  })

  it('allows only one pending export and one pending receivable payment', async () => {
    const exportRequest = deferred<BusinessRecord[]>()
    const exportRows = vi.spyOn(apiAdapter, 'export').mockReturnValue(exportRequest.promise)
    const wrapper = await mountPage()
    const page = wrapper.vm as unknown as { exportRows: () => Promise<void> }

    const firstExport = page.exportRows()
    const secondExport = page.exportRows()
    expect(exportRows).toHaveBeenCalledTimes(1)
    exportRequest.resolve([])
    await Promise.all([firstExport, secondExport])
    wrapper.unmount()

    const receivable = { id: 9, billNo: 'AR-9', outstandingAmount: 10, status: 'UNPAID' }
    vi.mocked(apiAdapter.list).mockResolvedValue({ total: 1, page: 1, pageSize: 10, records: [receivable] })
    const paymentRequest = deferred<BusinessRecord>()
    const payment = vi.spyOn(apiAdapter, 'action').mockReturnValue(paymentRequest.promise)
    const paymentConfig = { ...actionConfig, module: 'receivables', canCreate: false, canDelete: false, canExport: false, rowActions: [{ key: 'receive', label: '登记收款' }] }
    const paymentWrapper = mount(BusinessTablePage, { attachTo: document.body, props: { config: paymentConfig }, global: { plugins: [createPinia(), ElementPlus] } })
    await flushPromises()
    const paymentPage = paymentWrapper.vm as unknown as {
      actionDialog: { value: number }
      handleAction: (record: BusinessRecord, action: { key: string; label: string }) => Promise<void>
      submitAction: () => Promise<void>
    }
    await paymentPage.handleAction(receivable, { key: 'receive', label: '登记收款' })
    paymentPage.actionDialog.value = 1
    const firstPayment = paymentPage.submitAction()
    const secondPayment = paymentPage.submitAction()
    expect(payment).toHaveBeenCalledTimes(1)
    paymentRequest.resolve({ ...receivable, outstandingAmount: 9 })
    await Promise.all([firstPayment, secondPayment])
    paymentWrapper.unmount()
  })
})

describe('receivable statistic states', () => {
  beforeEach(() => {
    vi.stubGlobal('matchMedia', vi.fn().mockReturnValue({ matches: false, addEventListener: vi.fn(), removeEventListener: vi.fn() }))
    vi.stubGlobal('ResizeObserver', class {
      observe() {}
      unobserve() {}
      disconnect() {}
    })
    vi.spyOn(apiAdapter, 'list').mockResolvedValue(emptyPage())
  })

  afterEach(() => {
    vi.restoreAllMocks()
    vi.unstubAllGlobals()
    document.body.replaceChildren()
  })

  it('uses a fixed-height skeleton and recovers from a retriable statistics error', async () => {
    const first = deferred<{ total: number; monthAdded: number; received: number; overdue: number }>()
    const statistics = vi.spyOn(apiAdapter, 'receivableStatistics')
      .mockReturnValueOnce(first.promise)
      .mockResolvedValueOnce({ total: 100, monthAdded: 20, received: 50, overdue: 10 })
    const wrapper = mount(ReceivablesView, { attachTo: document.body, global: { plugins: [createPinia(), ElementPlus] } })

    expect(wrapper.find('[aria-label="应收统计加载中"]').exists()).toBe(true)
    first.reject(new Error('统计服务不可用'))
    await flushPromises()
    expect(wrapper.text()).toContain('统计服务不可用')
    await wrapper.findAll('button').find((button) => button.text() === '重新加载')!.trigger('click')
    await flushPromises()
    expect(statistics).toHaveBeenCalledTimes(2)
    expect(wrapper.text()).toContain('100.00')
    wrapper.unmount()
  })
})
