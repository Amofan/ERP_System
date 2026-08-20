import { beforeEach, describe, expect, it } from 'vitest'
import { salesConfig, purchaseConfig, productionConfig } from '@/views/pageConfigs'
import { stateMatrix } from '@/utils/stateMatrix'
import { mockService, resetMockData } from '@/mock/service'
import type { BusinessPageConfig, BusinessRecord } from '@/types/common'

const row = (status: string): BusinessRecord => ({ id: 1, status })
const allows = (rule: BusinessPageConfig['canEdit'] | BusinessPageConfig['canDelete'], value: BusinessRecord) =>
  typeof rule === 'function' ? rule(value) : rule !== false
const actionKeys = (config: BusinessPageConfig, status: string) =>
  (config.rowActions ?? []).filter((action) => !action.visible || action.visible(row(status))).map((action) => action.key)

describe('frozen state matrix', () => {
  beforeEach(() => resetMockData())

  it.each([
    ['sales', salesConfig, ['PENDING_REVIEW', 'APPROVED', 'PENDING_SHIP', 'SHIPPED', 'COMPLETED', 'CANCELLED']],
    ['purchase', purchaseConfig, ['PENDING_REVIEW', 'APPROVED', 'PENDING_RECEIVE', 'RECEIVED', 'COMPLETED', 'CANCELLED']],
    ['production', productionConfig, ['PENDING', 'RELEASED', 'IN_PROGRESS', 'PAUSED', 'COMPLETED', 'CANCELLED']],
  ] as const)('%s page config consumes the one state matrix for every state', (module, config, statuses) => {
    statuses.forEach((status) => {
      expect(allows(config.canEdit, row(status))).toBe(stateMatrix[module].editable.includes(status))
      expect(allows(config.canDelete, row(status))).toBe(stateMatrix[module].deletable.includes(status))
      expect(actionKeys(config, status)).toEqual(stateMatrix[module].actions.filter((action) => action.from.includes(status)).map((action) => action.key))
    })
  })

  it('uses the released production filter value to return released Mock records', async () => {
    const released = productionConfig.searchFields.find((field) => field.key === 'status')!.options!.find((option) => option.value === 'RELEASED')
    expect(released).toMatchObject({ label: '已下达', value: 'RELEASED' })

    const result = await mockService.list('production', { page: 1, pageSize: 100, status: String(released!.value) })
    expect(result.total).toBeGreaterThan(0)
    expect(result.records.every((record) => record.status === 'RELEASED')).toBe(true)
  })
})
