import { createRouter, createWebHistory } from 'vue-router'
import type { RouteRecordRaw, RouteRecordSingleView } from 'vue-router'
import { pinia } from '@/stores'
import { useAuthStore } from '@/stores/auth'

export interface NavigationPage {
  path: string
  title: string
  group: string
  permission?: string
  component: NonNullable<RouteRecordSingleView['component']>
}

export const navigationPages: NavigationPage[] = [
  { path: '/dashboard', title: '工作台', group: '首页', component: () => import('@/views/dashboard/index.vue') },
  { path: '/sales/orders', title: '销售订单', group: '销售管理', permission: 'sales:order:list', component: () => import('@/views/sales/orders.vue') },
  { path: '/purchase/orders', title: '采购订单', group: '采购管理', permission: 'purchase:order:list', component: () => import('@/views/purchase/orders.vue') },
  { path: '/inventory/list', title: '库存列表', group: '库存管理', permission: 'inventory:item:list', component: () => import('@/views/inventory/list.vue') },
  { path: '/production/orders', title: '生产订单', group: '生产管理', permission: 'production:order:list', component: () => import('@/views/production/orders.vue') },
  { path: '/finance/receivables', title: '应收账款', group: '财务管理', permission: 'finance:receivable:list', component: () => import('@/views/finance/receivables.vue') },
  { path: '/reports/sales', title: '销售报表', group: '报表中心', permission: 'reports:sales:view', component: () => import('@/views/reports/sales.vue') },
  { path: '/customers', title: '客户列表', group: '客户管理', permission: 'customer:list', component: () => import('@/views/customers/index.vue') },
  { path: '/suppliers', title: '供应商列表', group: '供应商管理', permission: 'supplier:list', component: () => import('@/views/suppliers/index.vue') },
  { path: '/system/users', title: '用户管理', group: '系统管理', permission: 'system:user:list', component: () => import('@/views/system/users.vue') },
]

const routes: RouteRecordRaw[] = [
  { path: '/login', name: 'login', component: () => import('@/views/auth/LoginView.vue'), meta: { title: '登录' } },
  {
    path: '/',
    component: () => import('@/layouts/DefaultLayout.vue'),
    redirect: '/dashboard',
    children: navigationPages.map((page): RouteRecordSingleView => ({
      path: page.path.slice(1),
      component: page.component,
      meta: { title: page.title, group: page.group, permission: page.permission },
    })),
  },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' },
]

const router = createRouter({ history: createWebHistory(), routes })

router.beforeEach((to) => {
  const auth = useAuthStore(pinia)
  if (to.path !== '/login' && !auth.isAuthenticated) return '/login'
  if (to.path === '/login' && auth.isAuthenticated) return '/dashboard'
  if (to.meta.permission && !auth.hasPermission(String(to.meta.permission))) return '/dashboard'
  document.title = `${String(to.meta.title ?? 'ERP')} - ERP 管理系统`
  return true
})

export default router
