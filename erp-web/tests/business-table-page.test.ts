import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ElementPlus from 'element-plus'
import BusinessTablePage from '@/components/common/BusinessTablePage.vue'
import { apiAdapter } from '@/api/adapter'
import { inventoryConfig, productionConfig, purchaseConfig, receivableConfig, salesConfig } from '@/views/pageConfigs'
import { useAuthStore } from '@/stores/auth'
import { stateMatrix } from '@/utils/stateMatrix'
import type { BusinessPageConfig, BusinessRecord, PageResult } from '@/types/common'

const config: BusinessPageConfig = {
  module: 'customers',
  title: '客户列表',
  searchFields: [],
  columns: [{ key: 'customerName', label: '客户名称', minWidth: 160 }],
  formFields: [],
  canCreate: false,
  canExport: false,
  canEdit: false,
  canDelete: false,
}

const page = (records: { id: number; customerName: string }[] = []): PageResult<{ id: number; customerName: string }> => ({
  total: records.length,
  page: 1,
  pageSize: 10,
  records,
})

function mountPage() {
  return mount(BusinessTablePage, {
    attachTo: document.body,
    props: { config },
    global: { plugins: [createPinia(), ElementPlus] },
  })
}

describe('BusinessTablePage data states', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.stubGlobal('matchMedia', vi.fn().mockReturnValue({ matches: false, addEventListener: vi.fn(), removeEventListener: vi.fn() }))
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

  it('shows the Element Plus loading mask while the initial request is pending', async () => {
    let resolve!: (result: PageResult<{ id: number; customerName: string }>) => void
    vi.spyOn(apiAdapter, 'list').mockReturnValueOnce(new Promise((done) => { resolve = done }) as never)

    const wrapper = mountPage()
    await flushPromises()

    expect(wrapper.find('.el-loading-mask').exists()).toBe(true)

    resolve(page([{ id: 1, customerName: '北京科技有限公司' }]))
    await flushPromises()
    expect(wrapper.text()).toContain('北京科技有限公司')
    wrapper.unmount()
  })

  it('shows the shared empty state when the request succeeds without records', async () => {
    vi.spyOn(apiAdapter, 'list').mockResolvedValueOnce(page() as never)

    const wrapper = mountPage()
    await flushPromises()

    expect(wrapper.text()).toContain('暂无符合条件的数据')
    wrapper.unmount()
  })

  it('shows a reload action after a request failure and recovers after retrying', async () => {
    const list = vi.spyOn(apiAdapter, 'list')
      .mockRejectedValueOnce(new Error('客户列表加载失败'))
      .mockResolvedValueOnce(page([{ id: 2, customerName: '上海贸易有限公司' }]) as never)

    const wrapper = mountPage()
    await flushPromises()

    expect(wrapper.text()).toContain('客户列表加载失败')
    await wrapper.get('button').trigger('click')
    await flushPromises()

    expect(list).toHaveBeenCalledTimes(2)
    expect(wrapper.text()).toContain('上海贸易有限公司')
    expect(wrapper.text()).not.toContain('客户列表加载失败')
    wrapper.unmount()
  })

  it.each(['PENDING_REVIEW', 'APPROVED', 'PENDING_SHIP', 'SHIPPED', 'COMPLETED', 'CANCELLED'])('shows sales edit and delete controls only for %s', async (status) => {
    const pinia = createPinia()
    const auth = useAuthStore(pinia)
    auth.user = { id: 1, username: 'admin', realName: '张管理员', roles: ['SUPER_ADMIN'], permissions: [] }
    vi.spyOn(apiAdapter, 'list').mockResolvedValueOnce({ total: 1, page: 1, pageSize: 10, records: [{ id: 1, status, orderNo: 'SO-1' }] } as unknown as PageResult<BusinessRecord>)

    const wrapper = mount(BusinessTablePage, {
      attachTo: document.body,
      props: { config: salesConfig },
      global: { plugins: [pinia, ElementPlus] },
    })
    await flushPromises()

    const labels = wrapper.findAll('.action-link').map((link) => link.text())
    expect(labels.includes('编辑')).toBe(stateMatrix.sales.editable.includes(status))
    expect(labels.includes('删除')).toBe(stateMatrix.sales.deletable.includes(status))
    expect(wrapper.find('.el-dropdown').exists()).toBe(stateMatrix.sales.actions.some((action) => action.from.includes(status)))
    expect((wrapper.vm as unknown as { visibleActions: (row: BusinessRecord) => { key: string }[] }).visibleActions({ id: 1, status }).map((action) => action.key))
      .toEqual(stateMatrix.sales.actions.filter((action) => action.from.includes(status)).map((action) => action.key))
    wrapper.unmount()
  })

  it.each(['PENDING_REVIEW', 'APPROVED', 'PENDING_RECEIVE', 'RECEIVED', 'COMPLETED', 'CANCELLED'])('shows purchase edit and delete controls only for %s', async (status) => {
    const pinia = createPinia()
    const auth = useAuthStore(pinia)
    auth.user = { id: 1, username: 'admin', realName: '张管理员', roles: ['SUPER_ADMIN'], permissions: [] }
    vi.spyOn(apiAdapter, 'list').mockResolvedValueOnce({ total: 1, page: 1, pageSize: 10, records: [{ id: 1, status, orderNo: 'PO-1' }] } as unknown as PageResult<BusinessRecord>)

    const wrapper = mount(BusinessTablePage, {
      attachTo: document.body,
      props: { config: purchaseConfig },
      global: { plugins: [pinia, ElementPlus] },
    })
    await flushPromises()

    const labels = wrapper.findAll('.action-link').map((link) => link.text())
    expect(labels.includes('编辑')).toBe(stateMatrix.purchase.editable.includes(status))
    expect(labels.includes('删除')).toBe(stateMatrix.purchase.deletable.includes(status))
    expect(wrapper.find('.el-dropdown').exists()).toBe(stateMatrix.purchase.actions.some((action) => action.from.includes(status)))
    expect((wrapper.vm as unknown as { visibleActions: (row: BusinessRecord) => { key: string }[] }).visibleActions({ id: 1, status }).map((action) => action.key))
      .toEqual(stateMatrix.purchase.actions.filter((action) => action.from.includes(status)).map((action) => action.key))
    wrapper.unmount()
  })

  it.each(['PENDING', 'RELEASED', 'IN_PROGRESS', 'PAUSED', 'COMPLETED', 'CANCELLED'])('shows production edit and delete controls only for %s', async (status) => {
    const pinia = createPinia()
    const auth = useAuthStore(pinia)
    auth.user = { id: 1, username: 'admin', realName: '张管理员', roles: ['SUPER_ADMIN'], permissions: [] }
    vi.spyOn(apiAdapter, 'list').mockResolvedValueOnce({ total: 1, page: 1, pageSize: 10, records: [{ id: 1, status, orderNo: 'MO-1' }] } as unknown as PageResult<BusinessRecord>)

    const wrapper = mount(BusinessTablePage, {
      attachTo: document.body,
      props: { config: productionConfig },
      global: { plugins: [pinia, ElementPlus] },
    })
    await flushPromises()

    const labels = wrapper.findAll('.action-link').map((link) => link.text())
    expect(labels.includes('编辑')).toBe(stateMatrix.production.editable.includes(status))
    expect(labels.includes('删除')).toBe(stateMatrix.production.deletable.includes(status))
    expect(wrapper.find('.el-dropdown').exists()).toBe(stateMatrix.production.actions.some((action) => action.from.includes(status)))
    expect((wrapper.vm as unknown as { visibleActions: (row: BusinessRecord) => { key: string }[] }).visibleActions({ id: 1, status }).map((action) => action.key))
      .toEqual(stateMatrix.production.actions.filter((action) => action.from.includes(status)).map((action) => action.key))
    wrapper.unmount()
  })

  it('sends the released production filter and renders matching records', async () => {
    const list = vi.spyOn(apiAdapter, 'list').mockResolvedValue({
      total: 1,
      page: 1,
      pageSize: 10,
      records: [{ id: 1, orderNo: 'MO-RELEASED', productName: '已下达产品', status: 'RELEASED' }],
    } as unknown as PageResult<BusinessRecord>)
    const wrapper = mount(BusinessTablePage, {
      attachTo: document.body,
      props: { config: productionConfig },
      global: { plugins: [createPinia(), ElementPlus] },
    })
    await flushPromises()

    wrapper.findComponent({ name: 'ElSelect' }).vm.$emit('update:modelValue', 'RELEASED')
    await wrapper.vm.$nextTick()
    await wrapper.findAll('button').find((button) => button.text() === '查询')!.trigger('click')
    await flushPromises()

    expect(list).toHaveBeenLastCalledWith('production', expect.objectContaining({ status: 'RELEASED' }))
    expect(wrapper.text()).toContain('待生产')
    wrapper.unmount()
  })

  it('blocks stock-out above available quantity before calling the adapter', async () => {
    const pinia = createPinia()
    const auth = useAuthStore(pinia)
    auth.user = { id: 1, username: 'admin', realName: '张管理员', roles: ['SUPER_ADMIN'], permissions: [] }
    const item: BusinessRecord = { id: 1, sku: 'P001', productName: '测试商品', availableQuantity: 40, status: 'NORMAL' }
    vi.spyOn(apiAdapter, 'list').mockResolvedValueOnce({
      total: 1,
      page: 1,
      pageSize: 10,
      records: [item],
    } as unknown as PageResult<BusinessRecord>)
    const action = vi.spyOn(apiAdapter, 'action').mockResolvedValue({ id: 1 } as never)

    const wrapper = mount(BusinessTablePage, {
      attachTo: document.body,
      props: { config: inventoryConfig },
      global: { plugins: [pinia, ElementPlus] },
    })
    await flushPromises()

    await (wrapper.vm as unknown as { handleAction: (row: BusinessRecord, action: { key: string; label: string }) => Promise<void> })
      .handleAction(item, { key: 'stock-out', label: '出库' })
    await flushPromises()
    const quantity = wrapper.findAllComponents({ name: 'ElInputNumber' }).at(-1)!
    expect(quantity.props('max')).toBe(40)
    const pageVm = wrapper.vm as unknown as { actionDialog: { value: number }; submitAction: () => Promise<void> }
    pageVm.actionDialog.value = 41
    await pageVm.submitAction()
    await flushPromises()

    expect(action).not.toHaveBeenCalled()
    wrapper.unmount()
  })

  it('enforces receivable amount bounds and ignores duplicate submissions while pending', async () => {
    const pinia = createPinia()
    const auth = useAuthStore(pinia)
    auth.user = { id: 1, username: 'admin', realName: '张管理员', roles: ['SUPER_ADMIN'], permissions: [] }
    const receivable: BusinessRecord = { id: 1, billNo: 'AR-1', outstandingAmount: 5, status: 'UNPAID' }
    vi.spyOn(apiAdapter, 'list').mockResolvedValue({ total: 1, page: 1, pageSize: 10, records: [receivable] } as unknown as PageResult<BusinessRecord>)
    let resolveAction!: (value: BusinessRecord) => void
    const action = vi.spyOn(apiAdapter, 'action').mockImplementation(() => new Promise<BusinessRecord>((resolve) => { resolveAction = resolve }) as never)

    const wrapper = mount(BusinessTablePage, {
      attachTo: document.body,
      props: { config: receivableConfig },
      global: { plugins: [pinia, ElementPlus] },
    })
    await flushPromises()

    const pageVm = wrapper.vm as unknown as {
      actionDialog: { value: number }
      handleAction: (row: BusinessRecord, action: { key: string; label: string }) => Promise<void>
      submitAction: () => Promise<void>
    }
    await pageVm.handleAction(receivable, { key: 'receive', label: '登记收款' })
    await flushPromises()
    const amount = wrapper.findAllComponents({ name: 'ElInputNumber' }).at(-1)!
    expect(amount.props()).toMatchObject({ min: 0.01, max: 5, precision: 2, step: 0.01 })

    pageVm.actionDialog.value = 5.01
    await pageVm.submitAction()
    expect(action).not.toHaveBeenCalled()

    pageVm.actionDialog.value = 0.01
    const pending = pageVm.submitAction()
    await wrapper.vm.$nextTick()
    expect(action).toHaveBeenCalledTimes(1)
    expect(action).toHaveBeenCalledWith('receivables', 1, 'receive', { amount: 0.01 })
    const confirm = wrapper.findAll('button').find((button) => button.text() === '确认')!
    expect(confirm.attributes('disabled')).toBeDefined()
    await pageVm.submitAction()
    expect(action).toHaveBeenCalledTimes(1)

    resolveAction({ ...receivable, receivedAmount: 0.01, outstandingAmount: 4.99, status: 'PARTIAL' })
    await pending
    await flushPromises()
    wrapper.unmount()
  })
})
