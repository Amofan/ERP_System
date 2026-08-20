import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

export const useAppStore = defineStore('app', () => {
  const collapsed = ref(false)
  const mobileSidebarOpen = ref(false)
  const sidebarWidth = computed(() => collapsed.value ? '64px' : '208px')
  const toggleSidebar = () => {
    if (window.innerWidth <= 900) mobileSidebarOpen.value = !mobileSidebarOpen.value
    else collapsed.value = !collapsed.value
  }
  return { collapsed, mobileSidebarOpen, sidebarWidth, toggleSidebar }
})
