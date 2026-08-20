<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowLeft, Box, DataAnalysis, Goods, HomeFilled, Menu as MenuIcon,
  Money, Operation, Setting, ShoppingCart, Tickets, User, Van, List, Connection,
} from '@element-plus/icons-vue'
import { useAppStore } from '@/stores/app'
import { useAuthStore } from '@/stores/auth'
import { navigationPages } from '@/router'

const appStore = useAppStore()
const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const isMobile = ref(false)
const menuIcons = {
  '/dashboard': HomeFilled, '/sales/orders': ShoppingCart, '/purchase/orders': Goods, '/inventory/list': Box, '/production/orders': Operation,
  '/catalog/items': List, '/production/boms': Connection,
  '/finance/receivables': Money, '/reports/sales': DataAnalysis, '/customers': User, '/suppliers': Van, '/system/users': Setting,
}
const menus = navigationPages.map((page) => ({ ...page, label: page.title, icon: menuIcons[page.path as keyof typeof menuIcons] }))
const visibleMenus = computed(() => menus.filter((item) => !item.permission || auth.hasPermission(item.permission)))
const width = computed(() => appStore.sidebarWidth)
const navigate = (path: string) => { router.push(path); appStore.mobileSidebarOpen = false }
const syncViewport = () => { isMobile.value = window.matchMedia('(max-width: 900px)').matches }
onMounted(() => { syncViewport(); window.addEventListener('resize', syncViewport) })
onBeforeUnmount(() => window.removeEventListener('resize', syncViewport))
</script>

<template>
  <div v-if="appStore.mobileSidebarOpen" class="sidebar-mask" @click="appStore.mobileSidebarOpen = false" />
  <aside class="app-sidebar" :class="{ collapsed: appStore.collapsed, mobileOpen: appStore.mobileSidebarOpen }" :aria-hidden="isMobile && !appStore.mobileSidebarOpen ? 'true' : undefined" :inert="isMobile && !appStore.mobileSidebarOpen">
    <div class="brand">
      <span class="brand-mark"><Tickets /></span>
      <strong v-show="!appStore.collapsed">东兴家具 ERP</strong>
    </div>
    <nav class="menu-list" aria-label="主要导航">
      <button
        v-for="item in visibleMenus"
        :key="item.path"
        type="button"
        class="menu-item"
        :class="{ active: route.path === item.path }"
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
.app-sidebar { position: fixed; inset: 0 auto 0 0; z-index: 40; width: v-bind(width); color: rgb(255 255 255 / 65%); background: var(--erp-sidebar); transition: width .2s ease, transform .2s ease; overflow: hidden; }
.brand { height: var(--erp-header-height); display: flex; align-items: center; gap: 10px; padding: 0 16px; white-space: nowrap; background: var(--erp-sidebar); border-bottom: 1px solid rgb(255 255 255 / 12%); }
.brand strong { color: #fff; font-size: 16px; letter-spacing: 0; }
.brand-mark { flex: 0 0 32px; width: 32px; height: 32px; display: grid; place-items: center; color: #fff; background: var(--erp-primary); border-radius: 6px; }
.brand-mark :deep(svg) { width: 18px; }
.menu-list { height: calc(100% - var(--erp-header-height) - 64px); padding: 8px; overflow-y: auto; }
.menu-item, .collapse-control { width: 100%; height: 48px; display: flex; align-items: center; gap: 12px; border: 0; color: inherit; background: transparent; cursor: pointer; white-space: nowrap; border-radius: 6px; }
.menu-item { position: relative; margin: 2px 0; padding: 0 14px; text-align: left; }
.menu-item:hover { color: #fff; background: rgb(255 255 255 / 6%); }
.menu-item.active { color: #fff; background: var(--erp-primary); }
.menu-item:focus-visible, .collapse-control:focus-visible { outline: 2px solid #fff; outline-offset: -2px; }
.menu-item .el-icon { flex: 0 0 18px; font-size: 17px; }
.menu-item .chevron { margin-left: auto; font-size: 11px; transform: rotate(180deg); opacity: .65; }
.collapse-control { position: absolute; bottom: 0; padding: 0 20px; border-top: 1px solid rgb(255 255 255 / 12%); border-radius: 0; background: var(--erp-sidebar-deep); }
.collapsed .brand { padding: 0 16px; }
.collapsed .menu-item { padding: 0 15px; justify-content: center; }
.collapsed .collapse-control { padding: 0; justify-content: center; }
.sidebar-mask { display: none; }
@media (min-width: 901px) {
  .app-sidebar { width: var(--erp-sidebar-width); }
  .app-sidebar.collapsed { width: var(--erp-sidebar-collapsed); }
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
