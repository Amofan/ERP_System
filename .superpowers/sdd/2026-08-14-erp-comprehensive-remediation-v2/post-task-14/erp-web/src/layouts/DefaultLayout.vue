<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { useAppStore } from '@/stores/app'
import AppHeader from '@/components/layout/AppHeader.vue'
import AppSidebar from '@/components/layout/AppSidebar.vue'

const appStore = useAppStore()
const route = useRoute()
const sidebarWidth = computed(() => appStore.sidebarWidth)
const prototypePage = computed(() => ({
  '/dashboard': 'dashboard',
  '/sales/orders': 'sales-orders',
  '/purchase/orders': 'purchase-orders',
  '/inventory/list': 'inventory-list',
  '/production/orders': 'production-orders',
  '/finance/receivables': 'finance-receivables',
  '/reports/sales': 'reports-sales',
  '/customers': 'customers',
  '/suppliers': 'suppliers',
  '/system/users': 'system-users',
}[route.path] ?? 'default'))
</script>

<template>
  <div class="app-shell" data-testid="app-shell" :data-prototype-page="prototypePage" :class="{ 'is-collapsed': appStore.collapsed }">
    <AppSidebar />
    <div class="app-main">
      <AppHeader />
      <main class="app-content">
        <RouterView v-slot="{ Component }">
          <Transition name="page-fade" mode="out-in">
            <component :is="Component" />
          </Transition>
        </RouterView>
      </main>
    </div>
  </div>
</template>

<style scoped>
.app-shell { min-height: 100vh; background: var(--erp-page-bg); }
.app-shell[data-prototype-page='sales-orders'] { --erp-sidebar-width: 16.5vw; --erp-header-height: 7.1875vw; }
.app-shell[data-prototype-page='production-orders'] { --erp-sidebar-width: 15.6875vw; --erp-business-form-offset-y: .75vw; }
.app-shell[data-prototype-page='finance-receivables'] {
  --erp-sidebar-width: 15.125vw;
  --erp-sidebar-menu-height: 4.125vw;
  --erp-business-form-offset-y: 1vw;
  --erp-business-summary-display: none;
  --erp-business-table-head-height: 56px;
  --erp-business-table-row-height: 65px;
}
.app-shell[data-prototype-page='reports-sales'] {
  --erp-sidebar-width: 18.625vw;
  --erp-header-height: 6.875vw;
  --erp-sidebar-menu-height: 4.375vw;
  --erp-sidebar-menu-padding-top: .25vw;
}
.app-shell[data-prototype-page='customers'] {
  --erp-sidebar-width: 18.375vw;
  --erp-header-height: 6.875vw;
  --erp-sidebar-menu-height: 4.625vw;
  --erp-sidebar-menu-padding-top: .875vw;
  --erp-sidebar-menu-padding-right: 1.125vw;
  --erp-business-search-padding: 15px 4px 4px;
  --erp-business-form-offset-y: .75vw;
  --erp-business-form-margin-bottom: 34px;
  --erp-business-control-height: 53px;
  --erp-business-button-padding: 21px;
  --erp-business-table-head-height: 80px;
  --erp-business-table-row-height: 80px;
}
.app-shell[data-prototype-page='suppliers'] {
  --erp-sidebar-width: 17.5vw;
  --erp-header-height: 7.1875vw;
  --erp-sidebar-menu-height: 4.8125vw;
  --erp-sidebar-menu-padding-top: .9375vw;
  --erp-sidebar-menu-padding-right: 1vw;
  --erp-business-search-padding: 16px 4px 4px;
  --erp-business-form-offset-x: .6875vw;
  --erp-business-form-offset-y: .75vw;
  --erp-business-form-margin-right: 3.125vw;
  --erp-business-form-margin-bottom: 36px;
  --erp-business-control-height: 55px;
  --erp-business-button-padding: 22px;
  --erp-business-table-padding: 12px 3px 0;
  --erp-business-table-head-height: 86px;
  --erp-business-table-row-height: 83px;
}
.app-shell[data-prototype-page='system-users'] {
  --erp-sidebar-width: 15.3125vw;
  --erp-header-height: 6.25vw;
  --erp-sidebar-menu-height: 4.375vw;
  --erp-sidebar-menu-padding-top: .5vw;
}
.app-shell[data-prototype-page='inventory-list'] {
  --erp-sidebar-width: 16.5vw;
  --erp-business-form-margin-right: 2.9375vw;
  --erp-business-form-offset-y: .875vw;
  --erp-business-filter-label-width: 6.25vw;
  --erp-business-text-filter-width: 11.875vw;
  --erp-business-select-filter-width: 10vw;
  --erp-business-third-filter-margin-right: .8125vw;
  --erp-business-table-head-height: 64px;
  --erp-business-table-row-height: 63px;
}
.app-shell[data-prototype-page='purchase-orders'] {
  --erp-sidebar-width: 0px;
  --erp-header-height: 9.0625vw;
  --erp-business-search-padding: 25px 6px 6px;
  --erp-business-form-margin-right: 33px;
  --erp-business-form-margin-bottom: 39px;
  --erp-business-control-height: 69px;
  --erp-business-button-padding: 33px;
  --erp-business-label-font-size: 18px;
  --erp-business-button-font-size: 21px;
  --erp-business-table-padding: 19px 4px 0;
  --erp-business-table-head-height: 83px;
  --erp-business-table-row-height: 94px;
  --erp-business-pagination-height: 91px;
  --erp-business-table-head-font-size: 19px;
  --erp-business-table-row-font-size: 19px;
  --erp-business-pagination-font-size: 17px;
}
.app-main { min-width: 0; min-height: 100vh; margin-left: v-bind(sidebarWidth); transition: margin-left 0.2s ease; }
.app-content { min-height: calc(100vh - var(--erp-header-height)); padding: 16px; }
.page-fade-enter-active, .page-fade-leave-active { transition: opacity 0.14s ease, transform 0.14s ease; }
.page-fade-enter-from, .page-fade-leave-to { opacity: 0; transform: translateY(2px); }
@media (max-width: 900px) {
  .app-main { margin-left: 0; }
  .app-content { padding: 12px; }
}
@media (min-width: 901px) {
  .app-shell[data-prototype-page='suppliers'] { filter: blur(.47px); }
  .app-main { margin-left: var(--erp-sidebar-width); }
  .app-shell.is-collapsed .app-main { margin-left: var(--erp-sidebar-collapsed); }
  .app-shell[data-prototype-page='sales-orders'] .app-content { padding: 12px 32px; }
  .app-shell[data-prototype-page='inventory-list'] .app-content { padding: 12px 28px; }
  .app-shell[data-prototype-page='production-orders'] .app-content { padding: 12px 32px; }
  .app-shell[data-prototype-page='finance-receivables'] .app-content { padding: .4375vw 2vw; }
  .app-shell[data-prototype-page='purchase-orders'] .app-content { padding: .75vw 0 0; }
  .app-shell[data-prototype-page='reports-sales'] .app-content { padding: 0; }
}
@media (min-width: 1800px) {
  .app-shell[data-prototype-page='suppliers'] { filter: blur(.56px); }
  .app-shell[data-prototype-page='customers'] {
    --erp-business-form-margin-bottom: 44px;
    --erp-business-control-height-wide: 64px;
    --erp-business-button-padding-wide: 25px;
    --erp-business-table-head-height-wide: 94px;
    --erp-business-table-row-height-wide: 96px;
  }
  .app-shell[data-prototype-page='suppliers'] {
    --erp-business-form-margin-bottom: 46px;
    --erp-business-control-height-wide: 66px;
    --erp-business-button-padding-wide: 26px;
    --erp-business-table-head-height-wide: 105px;
    --erp-business-table-row-height-wide: 100px;
  }
  .app-shell[data-prototype-page='inventory-list'] {
    --erp-business-table-head-height-wide: 77px;
    --erp-business-table-row-height-wide: 76px;
  }
  .app-shell[data-prototype-page='finance-receivables'] {
    --erp-business-table-head-height-wide: 67px;
    --erp-business-table-row-height-wide: 78px;
  }
  .app-shell[data-prototype-page='purchase-orders'] {
    --erp-business-search-padding: 30px 7px 7px;
    --erp-business-form-margin-right: 40px;
    --erp-business-form-margin-bottom: 47px;
    --erp-business-control-height-wide: 83px;
    --erp-business-button-padding-wide: 40px;
    --erp-business-label-font-size-wide: 22px;
    --erp-business-button-font-size-wide: 25px;
    --erp-business-table-padding: 23px 5px 0;
    --erp-business-table-head-height-wide: 100px;
    --erp-business-table-row-height-wide: 113px;
    --erp-business-pagination-height-wide: 109px;
    --erp-business-table-head-font-size-wide: 23px;
    --erp-business-table-row-font-size-wide: 23px;
    --erp-business-pagination-font-size-wide: 20px;
  }
}
</style>
