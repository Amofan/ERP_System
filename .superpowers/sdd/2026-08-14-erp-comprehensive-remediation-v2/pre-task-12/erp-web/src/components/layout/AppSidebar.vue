<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowLeft, Box, DataAnalysis, Goods, HomeFilled, Menu as MenuIcon,
  Money, Operation, Setting, ShoppingCart, Tickets, User, Van,
} from '@element-plus/icons-vue'
import { useAppStore } from '@/stores/app'
import { useAuthStore } from '@/stores/auth'

const appStore = useAppStore()
const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const menus = [
  { label: '首页', path: '/dashboard', icon: HomeFilled },
  { label: '销售管理', path: '/sales/orders', icon: ShoppingCart, permission: 'sales:order:list' },
  { label: '采购管理', path: '/purchase/orders', icon: Goods, permission: 'purchase:order:list' },
  { label: '库存管理', path: '/inventory/list', icon: Box, permission: 'inventory:item:list' },
  { label: '生产管理', path: '/production/orders', icon: Operation, permission: 'production:order:list' },
  { label: '财务管理', path: '/finance/receivables', icon: Money, permission: 'finance:receivable:list' },
  { label: '报表中心', path: '/reports/sales', icon: DataAnalysis, permission: 'reports:sales:view' },
  { label: '客户管理', path: '/customers', icon: User, permission: 'customer:list' },
  { label: '供应商管理', path: '/suppliers', icon: Van, permission: 'supplier:list' },
  { label: '系统管理', path: '/system/users', icon: Setting, permission: 'system:user:list' },
]
const visibleMenus = computed(() => menus.filter((item) => !item.permission || auth.hasPermission(item.permission)))
const width = computed(() => appStore.sidebarWidth)
const navigate = (path: string) => { router.push(path); appStore.mobileSidebarOpen = false }
</script>

<template>
  <div v-if="appStore.mobileSidebarOpen" class="sidebar-mask" @click="appStore.mobileSidebarOpen = false" />
  <aside class="app-sidebar" :class="{ collapsed: appStore.collapsed, mobileOpen: appStore.mobileSidebarOpen }">
    <div class="brand">
      <span class="brand-mark"><Tickets /></span>
      <strong v-show="!appStore.collapsed">ERP 管理系统</strong>
    </div>
    <nav class="menu-list" aria-label="主要导航">
      <button
        v-for="item in visibleMenus"
        :key="item.path"
        type="button"
        class="menu-item"
        :class="{ active: route.path === item.path }"
        :title="appStore.collapsed ? item.label : undefined"
        @click="navigate(item.path)"
      >
        <el-icon><component :is="item.icon" /></el-icon>
        <span v-show="!appStore.collapsed">{{ item.label }}</span>
        <el-icon v-show="!appStore.collapsed && item.path !== '/dashboard'" class="chevron"><ArrowLeft /></el-icon>
      </button>
    </nav>
    <button type="button" class="collapse-control" @click="appStore.toggleSidebar">
      <el-icon><MenuIcon /></el-icon>
      <span v-show="!appStore.collapsed">收起菜单</span>
    </button>
  </aside>
</template>

<style scoped>
.app-sidebar { position: fixed; inset: 0 auto 0 0; z-index: 40; width: v-bind(width); color: #dce6ef; background: var(--erp-sidebar); transition: width .2s ease, transform .2s ease; overflow: hidden; }
.brand { height: var(--erp-header-height); display: flex; align-items: center; gap: 10px; padding: 0 16px; white-space: nowrap; background: #14293a; border-bottom: 1px solid rgb(255 255 255 / 6%); }
.brand strong { color: #fff; font-size: 16px; letter-spacing: 0; }
.brand-mark { flex: 0 0 32px; width: 32px; height: 32px; display: grid; place-items: center; color: #fff; background: var(--erp-primary); border-radius: 50%; }
.brand-mark :deep(svg) { width: 18px; }
.menu-list { padding: 10px 8px 64px; }
.menu-item, .collapse-control { width: 100%; height: 44px; display: flex; align-items: center; gap: 12px; border: 0; color: #d4dee8; background: transparent; cursor: pointer; white-space: nowrap; border-radius: 5px; }
.menu-item { position: relative; margin: 2px 0; padding: 0 13px; text-align: left; }
.menu-item:hover { color: #fff; background: rgb(255 255 255 / 6%); }
.menu-item.active { color: #fff; background: var(--erp-primary); box-shadow: 0 4px 12px rgb(22 119 255 / 22%); }
.menu-item .el-icon { flex: 0 0 18px; font-size: 17px; }
.menu-item .chevron { margin-left: auto; font-size: 11px; transform: rotate(180deg); opacity: .65; }
.collapse-control { position: absolute; bottom: 0; padding: 0 21px; border-top: 1px solid rgb(255 255 255 / 8%); border-radius: 0; background: var(--erp-sidebar-deep); }
.collapsed .brand { padding: 0 16px; }
.collapsed .menu-item { padding: 0 15px; justify-content: center; }
.collapsed .collapse-control { padding: 0; justify-content: center; }
.sidebar-mask { display: none; }
@media (max-width: 900px) {
  .app-sidebar { width: 208px; transform: translateX(-100%); }
  .app-sidebar.mobileOpen { transform: translateX(0); }
  .app-sidebar.collapsed .brand { padding: 0 16px; }
  .app-sidebar.collapsed .brand strong, .app-sidebar.collapsed .menu-item span, .app-sidebar.collapsed .collapse-control span { display: block !important; }
  .app-sidebar.collapsed .menu-item { padding: 0 13px; justify-content: flex-start; }
  .sidebar-mask { display: block; position: fixed; inset: 0; z-index: 39; background: rgb(16 24 40 / 45%); }
}
</style>
