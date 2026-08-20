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
    let originalError!: AxiosError
    const adapter: AxiosAdapter = (config) => {
      originalError = new AxiosError(
        'Request failed with status code 400',
        AxiosError.ERR_BAD_RESPONSE,
        config,
        undefined,
        response(
          config,
          new Blob([JSON.stringify({ message: '导出条件无效' })], { type: 'application/json' }),
          400,
          { 'content-type': 'application/json;charset=UTF-8' },
        ),
      )
      return Promise.reject(originalError)
    }
    request.defaults.adapter = adapter

    const caught = await requestBlob({ method: 'get', url: '/export/customers' }).catch((error: unknown) => error)
    expect(caught).toBe(originalError)
    expect(caught).toMatchObject({ message: '导出条件无效', code: AxiosError.ERR_BAD_RESPONSE })
    expect((caught as AxiosError).response?.status).toBe(400)
  })

  it('normalizes timeout failures', async () => {
    let originalError!: AxiosError
    request.defaults.adapter = (config) => {
      originalError = new AxiosError('timeout of 15000ms exceeded', AxiosError.ECONNABORTED, config)
      return Promise.reject(originalError)
    }

    const caught = await requestBlob({ method: 'get', url: '/export/customers' }).catch((error: unknown) => error)
    expect(caught).toBe(originalError)
    expect(caught).toMatchObject({ message: '请求超时，请稍后重试', code: AxiosError.ECONNABORTED })
  })

  it('preserves a normal network Axios error while normalizing its user-facing message', async () => {
    const cause = new TypeError('socket closed')
    let originalError!: AxiosError
    request.defaults.adapter = (config) => {
      originalError = new AxiosError('Network Error', AxiosError.ERR_NETWORK, config, undefined, undefined)
      originalError.cause = cause
      return Promise.reject(originalError)
    }

    const caught = await requestBlob({ method: 'get', url: '/export/customers' }).catch((error: unknown) => error)
    expect(caught).toBe(originalError)
    expect(caught).toMatchObject({ message: 'Network Error', code: AxiosError.ERR_NETWORK, cause })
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

    const caught = await requestBlob({ method: 'get', url: '/export/customers' }).catch((error: unknown) => error)
    expect(caught).toBeInstanceOf(AxiosError)
    expect(caught).toMatchObject({ message: '登录已过期', code: AxiosError.ERR_BAD_RESPONSE })
    expect((caught as AxiosError).response?.status).toBe(401)
    expect(auth.isAuthenticated).toBe(false)
    expect(auth.user).toBeNull()
    expect(localStorage.getItem('erp_token')).toBeNull()
    expect(localStorage.getItem('erp_user')).toBeNull()
    expect(localStorage.getItem('erp_must_change_password')).toBeNull()
    expect(window.location.pathname).toBe('/login')
  })
})
