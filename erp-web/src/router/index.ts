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
  { path: '/dashboard', title: '经营看板', group: '东兴家具', component: () => import('@/views/dashboard/index.vue') },
  { path: '/sales/orders', title: '家具销售订单', group: '销售与交付', permission: 'sales:order:list', component: () => import('@/views/sales/orders.vue') },
  { path: '/purchase/orders', title: '原材料采购单', group: '采购与供应', permission: 'purchase:order:list', component: () => import('@/views/purchase/orders.vue') },
  { path: '/inventory/list', title: '成品与物料库存', group: '仓储管理', permission: 'inventory:item:list', component: () => import('@/views/inventory/list.vue') },
  { path: '/catalog/items', title: '家具产品与物料', group: '仓储管理', permission: 'inventory:item:list', component: () => import('@/views/catalog/index.vue') },
  { path: '/production/orders', title: '家具生产任务', group: '生产管理', permission: 'production:order:list', component: () => import('@/views/production/orders.vue') },
  { path: '/production/boms', title: '家具 BOM 管理', group: '生产管理', permission: 'bom:list', component: () => import('@/views/bom/index.vue') },
  { path: '/finance/receivables', title: '客户回款管理', group: '财务管理', permission: 'finance:receivable:list', component: () => import('@/views/finance/receivables.vue') },
  { path: '/reports/sales', title: '家具销售分析', group: '经营分析', permission: 'reports:sales:view', component: () => import('@/views/reports/sales.vue') },
  { path: '/customers', title: '经销商与定制客户', group: '客户关系', permission: 'customer:list', component: () => import('@/views/customers/index.vue') },
  { path: '/suppliers', title: '原料与配件供应商', group: '供应商协同', permission: 'supplier:list', component: () => import('@/views/suppliers/index.vue') },
  { path: '/system/users', title: '企业组织与权限', group: '系统管理', permission: 'system:user:list', component: () => import('@/views/system/users.vue') },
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
  document.title = `${String(to.meta.title ?? '经营看板')} - 东兴家具 ERP`
  return true
})

export default router
