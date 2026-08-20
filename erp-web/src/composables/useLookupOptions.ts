import { reactive } from 'vue'
import { loadLookup } from '@/api/lookups'
import type { LookupKey, OptionItem } from '@/types/common'

export interface LookupState {
  loading: boolean
  error: string
  options: OptionItem[]
}

const emptyState = (): LookupState => ({ loading: false, error: '', options: [] })

export const useLookupOptions = () => {
  const states = reactive<Partial<Record<LookupKey, LookupState>>>({})
  const pending = new Map<LookupKey, Promise<OptionItem[]>>()

  const stateFor = (key: LookupKey) => {
    if (!states[key]) states[key] = emptyState()
    return states[key]
  }
  const load = (key: LookupKey) => {
    const current = pending.get(key)
    if (current) return current

    const state = stateFor(key)
    state.loading = true
    state.error = ''
    const request = loadLookup(key)
      .then((options) => {
        state.options = options
        return options
      })
      .catch((error: unknown) => {
        state.options = []
        state.error = error instanceof Error ? error.message : '名称加载失败'
        return []
      })
      .finally(() => { state.loading = false })
    pending.set(key, request)
    return request
  }

  const retry = (key: LookupKey) => {
    pending.delete(key)
    return load(key)
  }

  const reset = () => {
    pending.clear()
    Object.keys(states).forEach((key) => delete states[key as LookupKey])
  }

  return { stateFor, load, retry, reset }
}
