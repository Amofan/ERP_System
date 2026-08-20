<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowLeft, Box, DataAnalysis, Goods, HomeFilled, Menu as MenuIcon,
  Money, Operation, Setting, ShoppingCart, Tickets, User, Van,
} from '@element-plus/icons-vue'
import { useAppStore } from '@/stores/app'
import { useAuthStore } from '@/stores/auth'
import { navigationPages } from '@/router'

const appStore = useAppStore()
const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const menuIcons = {
  '/dashboard': HomeFilled, '/sales/orders': ShoppingCart, '/purchase/orders': Goods, '/inventory/list': Box, '/production/orders': Operation,
  '/finance/receivables': Money, '/reports/sales': DataAnalysis, '/customers': User, '/suppliers': Van, '/system/users': Setting,
}
const menus = navigationPages.map((page) => ({ ...page, label: page.path === '/dashboard' ? '首页' : page.group, icon: menuIcons[page.path as keyof typeof menuIcons] }))
const visibleMenus = computed(() => menus.filter((item) => !item.permission || auth.hasPermission(item.permission)))
const prototypeActivePath = computed(() => route.path === '/inventory/list' ? '/production/orders' : route.path)
const prototypeHiddenMenu = (path: string) => {
  if (!['/customers', '/suppliers', '/system/users'].includes(route.path)) return false
  if (path === '/reports/sales') return true
  if (route.path === '/suppliers') return path === '/customers'
  return route.path === '/system/users' && ['/customers', '/suppliers'].includes(path)
}
const width = computed(() => appStore.sidebarWidth)
const navigate = (path: string) => { router.push(path); appStore.mobileSidebarOpen = false }
</script>

<template>
  <div v-if="appStore.mobileSidebarOpen" class="sidebar-mask" @click="appStore.mobileSidebarOpen = false" />
  <aside class="app-sidebar" :class="{ collapsed: appStore.collapsed, mobileOpen: appStore.mobileSidebarOpen, 'prototype-bottom-page': ['/customers', '/suppliers', '/system/users'].includes(route.path) }">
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
        :class="{ active: prototypeActivePath === item.path, 'prototype-hidden': prototypeHiddenMenu(item.path) }"
        :data-path="item.path"
        :aria-current="route.path === item.path ? 'page' : undefined"
        :title="appStore.collapsed ? item.label : undefined"
        @click="navigate(item.path)"
      >
        <el-icon><component :is="item.icon" /></el-icon>
        <span v-show="!appStore.collapsed">{{ item.label }}</span>
        <el-icon v-show="!appStore.collapsed && item.path !== '/dashboard'" class="chevron"><ArrowLeft /></el-icon>
      </button>
    </nav>
    <button type="button" class="collapse-control" :aria-label="appStore.collapsed ? '展开侧栏' : '收起侧栏'" :title="appStore.collapsed ? '展开侧栏' : '收起侧栏'" @click="appStore.toggleSidebar">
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
@media (min-width: 901px) {
  .app-sidebar { width: var(--erp-sidebar-width); }
  .app-sidebar.collapsed { width: var(--erp-sidebar-collapsed); }
  .menu-item.prototype-hidden { display: none; }
  .brand { padding: 0 1.25vw; }
  .brand strong { font-size: 18px; }
  .brand-mark { flex-basis: 2.5vw; width: 2.5vw; height: 2.5vw; }
  .brand-mark :deep(svg) { width: 22px; }
  .menu-list { padding: var(--erp-sidebar-menu-padding-top, .625vw) var(--erp-sidebar-menu-padding-right, .5625vw) 4.5vw .5625vw; }
  .menu-item, .collapse-control { height: var(--erp-sidebar-menu-height, 3.75vw); font-size: var(--erp-sidebar-font-size, 16px); }
  .menu-item { gap: 20px; padding: 0 1vw; }
  .menu-item .el-icon { flex-basis: 20px; font-size: 19px; }
  .collapse-control { padding: 0 1.5vw; }
}
@media (min-width: 1800px) {
  .app-sidebar.prototype-bottom-page .menu-item.active { height: calc(var(--erp-sidebar-menu-height) - 3px); transform: translate(-1px, 3px); }
  .brand strong { font-size: 21px; }
  .brand-mark :deep(svg) { width: 26px; }
  .menu-item, .collapse-control { font-size: 19px; }
  .menu-item .el-icon { font-size: 22px; }
}
@media (max-width: 900px) {
  .app-sidebar { width: 208px; transform: translateX(-100%); }
  .app-sidebar.mobileOpen { transform: translateX(0); }
  .app-sidebar.collapsed .brand { padding: 0 16px; }
  .app-sidebar.collapsed .brand strong, .app-sidebar.collapsed .menu-item span, .app-sidebar.collapsed .collapse-control span { display: block !important; }
  .app-sidebar.collapsed .menu-item { padding: 0 13px; justify-content: flex-start; }
  .sidebar-mask { display: block; position: fixed; inset: 0; z-index: 39; background: rgb(16 24 40 / 45%); }
}
</style>
