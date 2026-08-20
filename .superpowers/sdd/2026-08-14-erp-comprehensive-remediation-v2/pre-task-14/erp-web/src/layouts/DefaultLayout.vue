<script setup lang="ts">
import { computed } from 'vue'
import { useAppStore } from '@/stores/app'
import AppHeader from '@/components/layout/AppHeader.vue'
import AppSidebar from '@/components/layout/AppSidebar.vue'

const appStore = useAppStore()
const sidebarWidth = computed(() => appStore.sidebarWidth)
</script>

<template>
  <div class="app-shell" :class="{ 'is-collapsed': appStore.collapsed }">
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
.app-main { min-width: 0; min-height: 100vh; margin-left: v-bind(sidebarWidth); transition: margin-left 0.2s ease; }
.app-content { min-height: calc(100vh - var(--erp-header-height)); padding: 20px; }
.page-fade-enter-active, .page-fade-leave-active { transition: opacity 0.14s ease, transform 0.14s ease; }
.page-fade-enter-from, .page-fade-leave-to { opacity: 0; transform: translateY(2px); }
@media (max-width: 900px) {
  .app-main { margin-left: 0; }
  .app-content { padding: 12px; }
}
</style>
