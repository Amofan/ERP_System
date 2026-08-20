import type { AxiosAdapter, AxiosRequestConfig, AxiosResponse, InternalAxiosRequestConfig } from 'axios'
import { AxiosError, AxiosHeaders } from 'axios'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { setActivePinia } from 'pinia'
import request, { requestBlob } from '@/utils/request'
import { pinia } from '@/stores'
import { useAuthStore } from '@/stores/auth'

const response = (config: InternalAxiosRequestConfig, data: unknown, status = 200, headers: Record<string, string> = {}): AxiosResponse => ({
  config,
  data,
  headers,
  status,
  statusText: status === 200 ? 'OK' : 'Error',
})

const rejectResponse = (config: InternalAxiosRequestConfig, data: unknown, status: number, headers: Record<string, string> = {}) =>
  Promise.reject(new AxiosError(
    `Request failed with status code ${status}`,
    AxiosError.ERR_BAD_RESPONSE,
    config,
    undefined,
    response(config, data, status, headers),
  ))

describe('requestBlob', () => {
  const originalAdapter = request.defaults.adapter

  beforeEach(() => {
    localStorage.clear()
    window.history.replaceState({}, '', '/')
    setActivePinia(pinia)
  })

  afterEach(() => {
    request.defaults.adapter = originalAdapter
    vi.restoreAllMocks()
  })

  it('reuses the shared base URL, timeout and bearer token while returning a Blob', async () => {
    localStorage.setItem('erp_token', 'shared-token')
    const blob = new Blob(['workbook'], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
    const adapter = vi.fn<AxiosAdapter>(async (config) => response(config, blob))
    request.defaults.adapter = adapter

    await expect(requestBlob({ method: 'get', url: '/export/customers' })).resolves.toBe(blob)
    expect(adapter).toHaveBeenCalledTimes(1)
    const config = adapter.mock.calls[0][0]
    expect(config.baseURL).toBe('/api')
    expect(config.timeout).toBe(15000)
    expect(config.responseType).toBe('blob')
    expect(AxiosHeaders.from(config.headers).get('Authorization')).toBe('Bearer shared-token')
  })

  it('extracts the backend message from a JSON error Blob', async () => {
    const adapter: AxiosAdapter = (config) => rejectResponse(
      config,
      new Blob([JSON.stringify({ message: '导出条件无效' })], { type: 'application/json' }),
      400,
      { 'content-type': 'application/json;charset=UTF-8' },
    )
    request.defaults.adapter = adapter

    await expect(requestBlob({ method: 'get', url: '/export/customers' })).rejects.toThrow('导出条件无效')
  })

  it('normalizes timeout failures', async () => {
    request.defaults.adapter = (config) => Promise.reject(new AxiosError(
      'timeout of 15000ms exceeded',
      AxiosError.ECONNABORTED,
      config,
    ))

    await expect(requestBlob({ method: 'get', url: '/export/customers' })).rejects.toThrow('请求超时，请稍后重试')
  })

  it('clears the auth store and redirects to login after a 401 Blob response', async () => {
    const auth = useAuthStore(pinia)
    auth.token = 'expired-token'
    auth.user = { id: 1, username: 'admin', realName: '管理员', roles: ['SUPER_ADMIN'], permissions: [] }
    localStorage.setItem('erp_token', auth.token)
    localStorage.setItem('erp_user', JSON.stringify(auth.user))
    localStorage.setItem('erp_must_change_password', 'true')
    request.defaults.adapter = ((config: AxiosRequestConfig) => rejectResponse(
      config as InternalAxiosRequestConfig,
      new Blob([JSON.stringify({ message: '登录已过期' })], { type: 'application/json' }),
      401,
      { 'content-type': 'application/json' },
    )) as AxiosAdapter

    await expect(requestBlob({ method: 'get', url: '/export/customers' })).rejects.toThrow('登录已过期')
    expect(auth.isAuthenticated).toBe(false)
    expect(auth.user).toBeNull()
    expect(localStorage.getItem('erp_token')).toBeNull()
    expect(localStorage.getItem('erp_user')).toBeNull()
    expect(localStorage.getItem('erp_must_change_password')).toBeNull()
    expect(window.location.pathname).toBe('/login')
  })
})
