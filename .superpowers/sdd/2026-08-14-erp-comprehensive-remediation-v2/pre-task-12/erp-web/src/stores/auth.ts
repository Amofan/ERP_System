import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import request from '@/utils/request'
import { apiAdapter } from '@/api/adapter'

interface UserInfo {
  id: number
  username: string
  realName: string
  roles: string[]
  permissions: string[]
}

const allPermissions = [
  'sales:order:list', 'sales:order:create', 'sales:order:update', 'sales:order:delete', 'sales:order:approve', 'sales:order:ship',
  'purchase:order:list', 'purchase:order:create', 'purchase:order:update', 'purchase:order:delete', 'purchase:order:approve', 'purchase:order:receive',
  'inventory:item:list', 'inventory:stock:in', 'inventory:stock:out',
  'production:order:list', 'production:order:create', 'production:order:update', 'production:order:delete',
  'finance:receivable:list', 'finance:receivable:receive', 'reports:sales:view',
  'customer:list', 'customer:create', 'customer:update', 'customer:delete',
  'supplier:list', 'supplier:create', 'supplier:update', 'supplier:delete',
  'system:user:list', 'system:user:create', 'system:user:update', 'system:user:delete', 'system:user:reset-password',
]

const storedUser = () => {
  try { return JSON.parse(localStorage.getItem('erp_user') ?? 'null') as UserInfo | null }
  catch { return null }
}
const storedMustChangePassword = () => localStorage.getItem('erp_must_change_password') === 'true'

export const useAuthStore = defineStore('auth', () => {
  const savedUser = storedUser()
  const token = ref(savedUser ? localStorage.getItem('erp_token') ?? '' : '')
  const user = ref<UserInfo | null>(token.value ? savedUser : null)
  const mustChangePassword = ref(Boolean(token.value) && storedMustChangePassword())
  const isAuthenticated = computed(() => Boolean(token.value))

  async function login(username: string, password: string) {
    if (apiAdapter.isMock) {
      await new Promise((resolve) => setTimeout(resolve, 420))
      if (username !== 'admin' || password !== '123456') throw new Error('用户名或密码错误')
      token.value = 'mock-jwt-token'
      user.value = { id: 1, username, realName: '张管理员', roles: ['SUPER_ADMIN'], permissions: allPermissions }
      mustChangePassword.value = false
    } else {
      const result = await request.post('/auth/login', { username, password }) as unknown as { token: string; mustChangePassword: boolean; user: UserInfo }
      token.value = result.token
      user.value = result.user
      mustChangePassword.value = result.mustChangePassword
    }
    localStorage.setItem('erp_token', token.value)
    localStorage.setItem('erp_user', JSON.stringify(user.value))
    localStorage.setItem('erp_must_change_password', String(mustChangePassword.value))
  }

  function logout() {
    token.value = ''
    user.value = null
    mustChangePassword.value = false
    localStorage.removeItem('erp_token')
    localStorage.removeItem('erp_user')
    localStorage.removeItem('erp_must_change_password')
  }

  async function changePassword(oldPassword: string, newPassword: string) {
    if (apiAdapter.isMock) {
      await new Promise((resolve) => setTimeout(resolve, 300))
      if (oldPassword !== '123456') throw new Error('原密码不正确')
      if (newPassword === oldPassword) throw new Error('新密码不能与原密码相同')
      return
    }
    await request.post('/auth/change-password', { oldPassword, newPassword })
  }

  const hasPermission = (permission: string) =>
    user.value?.roles.includes('SUPER_ADMIN') || Boolean(user.value?.permissions.includes(permission))

  return { token, user, mustChangePassword, isAuthenticated, login, logout, changePassword, hasPermission }
})
