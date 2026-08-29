import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import { catalogApi } from '@/api/catalog'

vi.mock('@/api/catalog', () => ({ catalogApi: { list: vi.fn(), create: vi.fn(), update: vi.fn() } }))
const hasPermission = vi.fn(() => true)
vi.mock('@/stores/auth', () => ({ useAuthStore: () => ({ hasPermission }) }))

describe('catalog page', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    hasPermission.mockReturnValue(true)
    vi.mocked(catalogApi.list).mockResolvedValue({
      total: 1, page: 1, pageSize: 10,
      records: [{ id: 1, sku: 'FG-1', productName: '标准控制柜', itemType: 'FINISHED_GOOD', category: '工业控制设备', modelCode: 'CAB-01', seriesName: '标准系列', specification: '800x600x1800mm', unit: '台', unitCost: 1000, quantity: 5, availableQuantity: 4, warningThreshold: 1, status: 'NORMAL', rowVersion: 0 }],
    })
  })

  it('passes every catalog filter and resets paging before querying', async () => {
    const CatalogPage = (await import('@/views/catalog/index.vue')).default
    const wrapper = mount(CatalogPage, { attachTo: document.body, global: { plugins: [ElementPlus] } })
    await flushPromises()

    const selects = wrapper.findAllComponents({ name: 'ElSelect' })
    selects[0].vm.$emit('update:modelValue', 'FINISHED_GOOD')
    selects[1].vm.$emit('update:modelValue', 'DISABLED')
    const inputs = wrapper.findAllComponents({ name: 'ElInput' })
    inputs[0].vm.$emit('update:modelValue', 'FG-CABINET')
    inputs[1].vm.$emit('update:modelValue', '控制柜')
    inputs[2].vm.$emit('update:modelValue', '标准系列')
    await wrapper.findAll('button').find((button) => button.text().trim() === '查询')?.trigger('click')
    await flushPromises()

    expect(catalogApi.list).toHaveBeenLastCalledWith(expect.objectContaining({
      page: 1,
      itemType: 'FINISHED_GOOD',
      sku: 'FG-CABINET',
      productName: '控制柜',
      seriesName: '标准系列',
      status: 'DISABLED',
    }))
    wrapper.unmount()
  })

  it('hides create and edit commands when permissions are absent', async () => {
    hasPermission.mockReturnValue(false)
    const CatalogPage = (await import('@/views/catalog/index.vue')).default
    const wrapper = mount(CatalogPage, { attachTo: document.body, global: { plugins: [ElementPlus] } })
    await flushPromises()
    expect(wrapper.findAll('button').some((button) => button.text().trim() === '新增产品/物料')).toBe(false)
    expect(wrapper.findAll('button').some((button) => button.text().trim() === '编辑')).toBe(false)
    expect(wrapper.findAll('button').some((button) => button.text().trim() === '查看')).toBe(true)
    wrapper.unmount()
  })

  it('renders a dense catalog table with readonly stock and a create command', async () => {
    const CatalogPage = (await import('@/views/catalog/index.vue')).default
    const wrapper = mount(CatalogPage, { attachTo: document.body, global: { plugins: [ElementPlus] } })
    await flushPromises()
    expect(wrapper.text()).toContain('产品与物料')
    expect(wrapper.text()).toContain('标准控制柜')
    expect(wrapper.text()).toContain('可用库存')
    expect(wrapper.text()).toContain('新增产品/物料')
    wrapper.unmount()
  })

  it('opens the selected catalog item in the read-only detail drawer', async () => {
    const CatalogPage = (await import('@/views/catalog/index.vue')).default
    const wrapper = mount(CatalogPage, { attachTo: document.body, global: { plugins: [ElementPlus] } })
    await flushPromises()

    const view = wrapper.findAll('button').find((button) => button.text().trim() === '查看')
    expect(view).toBeTruthy()
    await view?.trigger('click')
    await flushPromises()

    expect(document.body.textContent).toContain('产品与物料详情')
    expect(document.body.textContent).toContain('库存变化需通过入库或出库操作完成。')
    wrapper.unmount()
  })
})
