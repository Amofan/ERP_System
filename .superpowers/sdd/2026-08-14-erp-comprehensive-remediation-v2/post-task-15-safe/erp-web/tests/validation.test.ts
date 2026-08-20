import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ElementPlus from 'element-plus'
import BusinessTablePage from '@/components/common/BusinessTablePage.vue'
import RecordDrawer from '@/components/common/RecordDrawer.vue'
import { validateFormValues } from '@/utils/validation'
import { apiAdapter } from '@/api/adapter'
import type { BusinessPageConfig, FieldConfig, PageResult } from '@/types/common'

const fields: FieldConfig[] = [
  { key: 'quantity', label: '数量', type: 'number', validation: [{ kind: 'positive', min: 1, precision: 0, message: '数量必须为正整数' }] },
  { key: 'amount', label: '金额', type: 'number', validation: [{ kind: 'positive', min: 0.01, precision: 2, message: '金额至少为 0.01，且最多两位小数' }] },
  { key: 'discount', label: '折扣', type: 'number', validation: [{ kind: 'positive', min: 0.01, precision: 2, message: '折扣最多两位小数' }, { kind: 'range', min: 0.01, max: 100, message: '折扣必须在 0.01 到 100 之间' }] },
  { key: 'orderDate', label: '订单日期', type: 'date', required: true },
  { key: 'deliveryDate', label: '交货日期', type: 'date', required: true, validation: [{ kind: 'dateAfterOrEqual', otherKey: 'orderDate', message: '交货日期不得早于订单日期' }] },
  { key: 'phone', label: '联系电话', validation: [{ kind: 'phone', message: '请输入正确的联系电话' }] },
  { key: 'status', label: '状态', type: 'select', options: [{ label: '正常', value: 'ACTIVE' }, { label: '停用', value: 'DISABLED' }], required: true },
]

const errorFor = (values: Record<string, unknown>, key: string) => validateFormValues(fields, values)[key]

describe('form validation', () => {
  it('rejects zero quantity, negative money and values with more than two decimal places', () => {
    expect(errorFor({ quantity: 0 }, 'quantity')).toBe('数量必须为正整数')
    expect(errorFor({ amount: -1 }, 'amount')).toBe('金额至少为 0.01，且最多两位小数')
    expect(errorFor({ amount: 1.001 }, 'amount')).toBe('金额至少为 0.01，且最多两位小数')
  })

  it('rejects discounts outside the inclusive browser range', () => {
    expect(errorFor({ discount: 0 }, 'discount')).toBe('折扣最多两位小数')
    expect(errorFor({ discount: 101 }, 'discount')).toBe('折扣必须在 0.01 到 100 之间')
    expect(errorFor({ discount: 99.999 }, 'discount')).toBe('折扣最多两位小数')
  })

  it('rejects reverse dates, invalid phones and statuses outside the allow-list', () => {
    expect(errorFor({ orderDate: '2024-06-10', deliveryDate: '2024-06-09' }, 'deliveryDate')).toBe('交货日期不得早于订单日期')
    expect(errorFor({ phone: '123456' }, 'phone')).toBe('请输入正确的联系电话')
    expect(errorFor({ phone: '010-12345678' }, 'phone')).toBeUndefined()
    expect(errorFor({ status: 'PENDING' }, 'status')).toBe('状态不在允许范围内')
  })
})

const page = (): PageResult<{ id: number; amount: number }> => ({ total: 0, page: 1, pageSize: 10, records: [] })
const invalidCreateConfig: BusinessPageConfig = {
  module: 'customers',
  title: '校验测试',
  searchFields: [],
  columns: [{ key: 'amount', label: '金额' }],
  formFields: [{ key: 'amount', label: '金额', required: true, validation: [{ kind: 'positive', min: 0.01, precision: 2, message: '金额至少为 0.01，且最多两位小数' }] }],
  canCreate: true,
  canExport: false,
  canEdit: false,
  canDelete: false,
}

describe('RecordDrawer submission boundary', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.stubGlobal('matchMedia', vi.fn().mockReturnValue({ matches: false, addEventListener: vi.fn(), removeEventListener: vi.fn() }))
    vi.stubGlobal('ResizeObserver', class { observe() {} unobserve() {} disconnect() {} })
  })

  afterEach(() => {
    vi.restoreAllMocks()
    vi.unstubAllGlobals()
    document.body.replaceChildren()
  })

  it('does not call the adapter when the drawer form is invalid', async () => {
    vi.spyOn(apiAdapter, 'list').mockResolvedValue(page() as never)
    const create = vi.spyOn(apiAdapter, 'create').mockResolvedValue({ id: 1 } as never)
    const wrapper = mount(BusinessTablePage, {
      attachTo: document.body,
      props: { config: invalidCreateConfig },
      global: { plugins: [createPinia(), ElementPlus] },
    })
    await flushPromises()

    await wrapper.findAll('button').find((button) => button.text().includes('新增'))!.trigger('click')
    await flushPromises()
    await wrapper.find('.el-drawer .el-input input').setValue('-1')
    await wrapper.findAll('button').find((button) => button.text() === '保存')!.trigger('click')
    await flushPromises()

    expect(create).not.toHaveBeenCalled()
    wrapper.unmount()
  })

  it('shows a cross-field date error and does not emit an invalid record', async () => {
    const wrapper = mount(RecordDrawer, {
      attachTo: document.body,
      props: {
        modelValue: true,
        title: '日期校验',
        mode: 'edit',
        fields: fields.filter((field) => ['orderDate', 'deliveryDate'].includes(field.key)),
        record: { id: 1, orderDate: '2024-06-10', deliveryDate: '2024-06-09' },
      },
      global: { plugins: [ElementPlus] },
    })
    await flushPromises()

    await wrapper.findAll('button').find((button) => button.text() === '保存')!.trigger('click')
    await flushPromises()
    await wrapper.vm.$nextTick()

    expect(wrapper.emitted('submit')).toBeUndefined()
    await vi.waitFor(() => expect(document.body.textContent).toContain('交货日期不得早于订单日期'))
    wrapper.unmount()
  })
})
