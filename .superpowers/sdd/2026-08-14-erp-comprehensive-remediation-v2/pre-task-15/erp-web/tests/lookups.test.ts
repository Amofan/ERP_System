import { describe, expect, it } from 'vitest'
import { mockService, resetMockData } from '@/mock/service'
import { purchaseConfig, salesConfig, userConfig } from '@/views/pageConfigs'

const formField = (fields: typeof salesConfig.formFields, key: string) => {
  const field = fields.find((item) => item.key === key)
  if (!field) throw new Error(`Missing field: ${key}`)
  return field
}

describe('lookup-driven form configuration', () => {
  it('declares sales customers, purchase suppliers, and user role/department as lookups', () => {
    expect(formField(salesConfig.formFields, 'customerId')).toMatchObject({ lookup: 'customers' })
    expect(formField(salesConfig.formFields, 'customerId').options).toBeUndefined()
    expect(formField(purchaseConfig.formFields, 'supplierId')).toMatchObject({ lookup: 'suppliers' })
    expect(formField(purchaseConfig.formFields, 'supplierId').options).toBeUndefined()
    expect(formField(userConfig.formFields, 'roleId')).toMatchObject({ lookup: 'roles' })
    expect(formField(userConfig.formFields, 'roleId').options).toBeUndefined()
    expect(formField(userConfig.formFields, 'departmentId')).toMatchObject({ lookup: 'departments' })
    expect(formField(userConfig.formFields, 'departmentId').options).toBeUndefined()
  })

  it('derives mock role lookup values from seed data and includes REPORT_VIEWER', async () => {
    resetMockData()
    const lookup = mockService as unknown as { lookup: (key: 'roles') => Promise<{ value: number; label: string; code?: string; disabled?: boolean }[]> }

    await expect(lookup.lookup('roles')).resolves.toContainEqual(expect.objectContaining({
      value: expect.any(Number),
      code: 'REPORT_VIEWER',
      disabled: false,
    }))
  })
})
