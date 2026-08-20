import { mockService } from '@/mock/service'
import type { LookupKey, OptionItem } from '@/types/common'
import request from '@/utils/request'

export type { LookupKey }

const isMock = import.meta.env.VITE_USE_MOCK !== 'false'

export async function loadLookup(key: LookupKey, keyword?: string): Promise<OptionItem[]> {
  if (isMock) return mockService.lookup(key, keyword)
  return request.get(`/lookups/${key}`, { params: keyword?.trim() ? { keyword: keyword.trim() } : undefined }) as Promise<OptionItem[]>
}
