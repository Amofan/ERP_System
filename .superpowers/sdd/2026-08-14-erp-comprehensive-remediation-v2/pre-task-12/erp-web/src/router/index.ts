import { createRouter, createWebHistory } from 'vue-router'
import { pinia } from '@/stores'
import { useAuthStore } from '@/stores/auth'
import DefaultLayout from '@/layouts/DefaultLayout.vue'

const routes = [
  { path: '/login', name: 'login', component: () => import('@/views/auth/LoginView.vue'), meta: { title: '登录' } },
  {
    path: '/',
    component: DefaultLayout,
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', component: () => import('@/views/dashboard/index.vue'), meta: { title: '工作台', group: '首页' } },
      { path: 'sales/orders', component: () => import('@/views/sales/orders.vue'), meta: { title: '销售订单', group: '销售管理', permission: 'sales:order:list' } },
      { path: 'purchase/orders', component: () => import('@/views/purchase/orders.vue'), meta: { title: '采购订单', group: '采购管理', permission: 'purchase:order:list' } },
      { path: 'inventory/list', component: () => import('@/views/inventory/list.vue'), meta: { title: '库存列表', group: '库存管理', permission: 'inventory:item:list' } },
      { path: 'production/orders', component: () => import('@/views/production/orders.vue'), meta: { title: '生产订单', group: '生产管理', permission: 'production:order:list' } },
      { path: 'finance/receivables', component: () => import('@/views/finance/receivables.vue'), meta: { title: '应收账款', group: '财务管理', permission: 'finance:receivable:list' } },
      { path: 'reports/sales', component: () => import('@/views/reports/sales.vue'), meta: { title: '销售报表', group: '报表中心', permission: 'reports:sales:view' } },
      { path: 'customers', component: () => import('@/views/customers/index.vue'), meta: { title: '客户列表', group: '客户管理', permission: 'customer:list' } },
      { path: 'suppliers', component: () => import('@/views/suppliers/index.vue'), meta: { title: '供应商列表', group: '供应商管理', permission: 'supplier:list' } },
      { path: 'system/users', component: () => import('@/views/system/users.vue'), meta: { title: '用户管理', group: '系统管理', permission: 'system:user:list' } },
    ],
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
