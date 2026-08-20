import { describe, expect, it, vi } from 'vitest'
import { useLookupOptions } from '@/composables/useLookupOptions'
import { loadLookup } from '@/api/lookups'

vi.mock('@/api/lookups', () => ({ loadLookup: vi.fn() }))

describe('useLookupOptions', () => {
  it('shares a lookup Promise within one open session and refetches after reset', async () => {
    const lookup = vi.mocked(loadLookup)
    lookup.mockResolvedValue([{ value: 1, label: '客户 A' }])
    const options = useLookupOptions()

    const first = options.load('customers')
    const second = options.load('customers')
    expect(second).toBe(first)
    await first
    await options.load('customers')
    expect(lookup).toHaveBeenCalledTimes(1)

    options.reset()
    await options.load('customers')
    expect(lookup).toHaveBeenCalledTimes(2)
  })
})
