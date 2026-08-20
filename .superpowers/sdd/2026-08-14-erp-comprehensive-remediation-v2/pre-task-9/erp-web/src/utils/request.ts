import axios from 'axios'
import type { AxiosError, AxiosResponse } from 'axios'
import { ElMessage } from 'element-plus'
import type { ApiResult } from '@/types/common'

const service = axios.create({ baseURL: '/api', timeout: 15000 })

service.interceptors.request.use((config) => {
  const token = localStorage.getItem('erp_token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

service.interceptors.response.use(
  ((response: AxiosResponse) => {
    const result = response.data as ApiResult<unknown>
    if (result.code !== 200) return Promise.reject(new Error(result.message || '请求失败'))
    return result.data
  }) as never,
  ((error: AxiosError<{ message?: string }>) => {
    const message = error.response?.data?.message || error.message || '网络请求失败'
    ElMessage.error(message)
    if (error.response?.status === 401) {
      localStorage.removeItem('erp_token')
      window.location.href = '/login'
    }
    return Promise.reject(new Error(message))
  }) as never,
)

export default service
