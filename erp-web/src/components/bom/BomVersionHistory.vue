<script setup lang="ts">
import type { FurnitureBom } from '@/types/catalog'
defineProps<{ versions: FurnitureBom[]; currentId?: number }>()
</script>
<template>
  <div class="version-history"><h3>版本历史</h3><el-timeline><el-timeline-item v-for="version in versions" :key="version.id" :type="version.id === currentId ? 'primary' : undefined" :timestamp="version.updatedAt"><strong>{{ version.versionNo }}</strong><span>{{ version.status }}</span></el-timeline-item></el-timeline></div>
</template>
<style scoped>
.version-history { padding-top: 18px; border-top: 1px solid var(--erp-border); }.version-history h3 { margin: 0 0 14px; font-size: 14px; }.version-history strong { margin-right: 10px; }.version-history span { color: var(--erp-secondary); font-size: 12px; }
</style>
