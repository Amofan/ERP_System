import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import RecordDrawer from '@/components/common/RecordDrawer.vue'
import { salesConfig } from '@/views/pageConfigs'
import { loadLookup } from '@/api/lookups'

vi.mock('@/api/lookups', () => ({ loadLookup: vi.fn() }))

const lookup = vi.mocked(loadLookup)

const mountDrawer = () => mount(RecordDrawer, {
  attachTo: document.body,
  props: {
    modelValue: true,
    title: '销售订单',
    mode: 'create',
    fields: salesConfig.formFields,
    orderItems: true,
    module: 'sales',
  },
  global: { plugins: [ElementPlus] },
})

describe('RecordDrawer lookup loading', () => {
  beforeEach(() => {
    lookup.mockReset()
    lookup.mockImplementation(async (key) => key === 'finished-products'
      ? [{ value: 9, label: '动态商品', code: 'P0009', unitCost: 120, availableQuantity: 8, category: '电子元器件', disabled: false }]
      : [{ value: 7, label: '动态客户', code: 'C0007', disabled: false }])
  })

  afterEach(() => {
    vi.restoreAllMocks()
    document.body.replaceChildren()
  })

  it('loads customers and finished products each time a new sales drawer opens', async () => {
    const wrapper = mountDrawer()
    await flushPromises()

    expect(lookup).toHaveBeenCalledWith('customers')
    expect(lookup).toHaveBeenCalledWith('finished-products')
    const selects = wrapper.findAll('.el-select')
    await selects[0].trigger('click')
    await flushPromises()
    expect(document.body.textContent).toContain('动态客户')
    await selects[1].trigger('click')
    await flushPromises()
    expect(document.body.textContent).toContain('动态商品')
    await wrapper.setProps({ modelValue: false })
    await wrapper.setProps({ modelValue: true })
    await flushPromises()
    expect(lookup).toHaveBeenCalledTimes(4)
    wrapper.unmount()
  })

  it('limits sales order items to sellable finished products', async () => {
    lookup.mockImplementation(async (key) => {
      if (key === 'customers') return [{ value: 7, label: '动态客户', code: 'C0007', disabled: false }]
      if (key === 'finished-products') return [{ value: 9, label: '成品控制柜', code: 'FG-0009', itemType: 'FINISHED_GOOD', disabled: false }]
      if (key === 'products') return [{ value: 10, label: '原材料电阻', code: 'RM-0010', itemType: 'RAW_MATERIAL', disabled: false }]
      return []
    })
    const wrapper = mountDrawer()
    await flushPromises()

    expect(lookup).toHaveBeenCalledWith('customers')
    expect(lookup).toHaveBeenCalledWith('finished-products')
    expect(lookup).not.toHaveBeenCalledWith('products')
    expect(wrapper.text()).toContain('仅显示可销售的成品')
    const productSelect = wrapper.findAll('.el-select')[1]
    await productSelect.trigger('click')
    await flushPromises()
    expect(document.body.textContent).toContain('成品控制柜')
    expect(document.body.textContent).not.toContain('原材料电阻')
    wrapper.unmount()
  })

  it('shows a field-level retry after lookup failure and never emits an empty required ID', async () => {
    let customerAttempts = 0
    lookup.mockImplementation(async (key) => {
      if (key === 'customers' && customerAttempts++ === 0) throw new Error('lookup unavailable')
      return key === 'finished-products'
        ? [{ value: 9, label: '动态商品', code: 'P0009', unitCost: 120, availableQuantity: 8, category: '电子元器件', disabled: false }]
        : [{ value: 7, label: '动态客户', code: 'C0007', disabled: false }]
    })
    const wrapper = mountDrawer()
    await flushPromises()

    expect(wrapper.text()).toContain('名称加载失败')
    const retry = wrapper.findAll('button').find((button) => button.text() === '重试')
    expect(retry).toBeTruthy()
    await retry?.trigger('click')
    await flushPromises()
    expect(lookup).toHaveBeenCalledWith('customers')
    expect(wrapper.text()).not.toContain('名称加载失败')
    const save = wrapper.findAll('button').find((button) => button.text() === '保存')
    await save?.trigger('click')
    await flushPromises()
    expect(wrapper.emitted('submit')).toBeUndefined()
    await vi.waitFor(() => expect(document.body.textContent).toContain('请填写客户'))
    wrapper.unmount()
  })

  it('never exposes a raw lookup ID in view mode when its name cannot load', async () => {
    lookup.mockRejectedValue(new Error('lookup unavailable'))
    const wrapper = mount(RecordDrawer, {
      attachTo: document.body,
      props: {
        modelValue: true,
        title: '销售订单',
        mode: 'view',
        fields: salesConfig.formFields,
        module: 'sales',
        record: { id: 1, customerId: 42 },
      },
      global: { plugins: [ElementPlus] },
    })
    await flushPromises()

    expect(wrapper.text()).toContain('名称加载失败')
    expect(wrapper.text()).not.toContain('42')
    wrapper.unmount()
  })

  it('shows a read-only product profile in sales order details without adding submit fields', async () => {
    lookup.mockResolvedValue([])
    const wrapper = mount(RecordDrawer, {
      attachTo: document.body,
      props: {
        modelValue: true,
        title: '销售订单',
        mode: 'view',
        fields: salesConfig.formFields,
        module: 'sales',
        orderItems: true,
        record: { id: 1, deliveryDate: '2024-06-10', items: [{ productName: '标准控制柜', modelCode: 'CAB-01', seriesName: '标准系列', material: '冷轧钢板', color: '工业灰', specification: '800x600x1800mm', imageUrl: '/product-placeholder.svg' }] },
      },
      global: { plugins: [ElementPlus] },
    })
    await flushPromises()

    expect(wrapper.text()).toContain('产品属性')
    expect(wrapper.text()).toContain('标准控制柜')
    expect(wrapper.text()).toContain('标准系列')
    expect(wrapper.text()).toContain('冷轧钢板')
    expect(wrapper.text()).toContain('交付信息')
    expect(wrapper.text()).toContain('展示信息，不参与提交')
    wrapper.unmount()
  })

  it('shows 未维护 instead of deriving missing product attributes', async () => {
    lookup.mockResolvedValue([])
    const wrapper = mount(RecordDrawer, {
      attachTo: document.body,
      props: { modelValue: true, title: '销售订单', mode: 'view', fields: salesConfig.formFields, module: 'sales', orderItems: true, record: { id: 99, items: [{ itemId: 1, productName: '仅名称产品', quantity: 1, unitPrice: 100, discount: 100 }] } },
      global: { plugins: [ElementPlus] },
    })
    await flushPromises()
    expect(wrapper.text()).toContain('仅名称产品')
    expect(wrapper.text()).toContain('未维护')
    wrapper.unmount()
  })

  it('keeps an inactive referenced customer visible as a disabled local option while editing', async () => {
    lookup.mockResolvedValue([])
    const wrapper = mount(RecordDrawer, {
      attachTo: document.body,
      props: {
        modelValue: true,
        title: '销售订单',
        mode: 'edit',
        fields: salesConfig.formFields,
        record: { id: 1, customerId: 42, customerName: '已停用客户' },
      },
      global: { plugins: [ElementPlus] },
    })
    await flushPromises()

    await wrapper.find('.el-select').trigger('click')
    await flushPromises()
    const disabledOption = [...document.querySelectorAll('.el-select-dropdown__item')]
      .find((option) => option.classList.contains('is-disabled') && option.textContent?.includes('已停用客户'))
    expect(disabledOption).toBeTruthy()
    wrapper.unmount()
  })

  it('does not derive a sales price from product unit cost', async () => {
    const createWrapper = mountDrawer()
    await flushPromises()
    const createProduct = createWrapper.findAllComponents({ name: 'ElSelect' })[1]
    createProduct.vm.$emit('change', 9)
    await flushPromises()
    expect((createWrapper.findAll('.item-row .el-input-number input')[1].element as HTMLInputElement).value).toBe('')
    createWrapper.unmount()

    const editWrapper = mount(RecordDrawer, {
      attachTo: document.body,
      props: {
        modelValue: true,
        title: '销售订单',
        mode: 'edit',
        fields: salesConfig.formFields,
        orderItems: true,
        record: { id: 1, customerId: 7, customerName: '动态客户', items: [{ itemId: 8, productName: '原商品', quantity: 1, unitPrice: 555, discount: 100 }] },
      },
      global: { plugins: [ElementPlus] },
    })
    await flushPromises()
    const editProduct = editWrapper.findAllComponents({ name: 'ElSelect' })[1]
    editProduct.vm.$emit('change', 9)
    await flushPromises()
    expect(Number((editWrapper.findAll('.item-row .el-input-number input')[1].element as HTMLInputElement).value)).toBe(555)
    editWrapper.unmount()
  })
})
