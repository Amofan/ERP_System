import axios from 'axios'
import type { AxiosError, AxiosRequestConfig, AxiosResponse } from 'axios'
import { ElMessage } from 'element-plus'
import type { ApiResult } from '@/types/common'
import { pinia } from '@/stores'
import { useAuthStore } from '@/stores/auth'

const service = axios.create({ baseURL: '/api', timeout: 15000 })
const notifiedRequestErrors = new WeakSet<object>()

export const wasRequestErrorNotified = (error: unknown) =>
  typeof error === 'object' && error !== null && notifiedRequestErrors.has(error)

service.interceptors.request.use((config) => {
  const token = localStorage.getItem('erp_token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

const blobText = (blob: Blob) => {
  if (typeof blob.text === 'function') return blob.text()
  return new Promise<string>((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => resolve(String(reader.result ?? ''))
    reader.onerror = () => reject(reader.error)
    reader.readAsText(blob)
  })
}

const jsonMessage = (value: unknown) => {
  if (!value || typeof value !== 'object') return ''
  return typeof (value as { message?: unknown }).message === 'string'
    ? (value as { message: string }).message
    : ''
}

const errorMessage = async (error: AxiosError<{ message?: string } | Blob>) => {
  if (error.code === 'ECONNABORTED') return '请求超时，请稍后重试'
  const data = error.response?.data
  if (data instanceof Blob) {
    const contentType = String(error.response?.headers?.['content-type'] ?? data.type).toLowerCase()
    if (contentType.includes('json')) {
      try { return jsonMessage(JSON.parse(await blobText(data))) || error.message || '网络请求失败' }
      catch { return error.message || '网络请求失败' }
    }
  }
  return jsonMessage(data) || error.message || '网络请求失败'
}

const clearAuthentication = () => {
  try { useAuthStore(pinia).logout() }
  catch {
    localStorage.removeItem('erp_token')
    localStorage.removeItem('erp_user')
    localStorage.removeItem('erp_must_change_password')
  }
}

const redirectToLogin = () => {
  if (window.location.pathname === '/login') return
  window.history.replaceState(window.history.state, '', '/login')
  window.dispatchEvent(new PopStateEvent('popstate'))
}

service.interceptors.response.use(
  ((response: AxiosResponse) => {
    if (response.config.responseType === 'blob') return response.data
    const result = response.data as ApiResult<unknown>
    if (result.code !== 200) return Promise.reject(new Error(result.message || '请求失败'))
    return result.data
  }) as never,
  (async (error: AxiosError<{ message?: string } | Blob>) => {
    const message = await errorMessage(error)
    error.message = message
    notifiedRequestErrors.add(error)
    ElMessage.error(message)
    if (error.response?.status === 401) {
      clearAuthentication()
      redirectToLogin()
    }
    return Promise.reject(error)
  }) as never,
)

export async function requestBlob(config: AxiosRequestConfig): Promise<Blob> {
  return service.request<Blob, Blob>({ ...config, responseType: 'blob' })
}

export default service
