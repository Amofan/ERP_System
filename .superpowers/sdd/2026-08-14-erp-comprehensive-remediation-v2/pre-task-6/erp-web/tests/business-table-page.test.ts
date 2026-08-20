import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ElementPlus from 'element-plus'
import BusinessTablePage from '@/components/common/BusinessTablePage.vue'
import { apiAdapter } from '@/api/adapter'
import type { BusinessPageConfig, PageResult } from '@/types/common'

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
})
