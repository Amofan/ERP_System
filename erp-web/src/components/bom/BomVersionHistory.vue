<script setup lang="ts">
import type { ProductBom } from '@/types/catalog'
defineProps<{ versions: ProductBom[]; currentId?: number; loading?: boolean; error?: string }>()
defineEmits<{ retry: [] }>()
</script>
<template>
  <div class="version-history">
    <h3>版本历史</h3>
    <div v-if="loading" class="history-state">版本历史加载中...</div>
    <el-alert v-else-if="error" :title="error" type="error" :closable="false"><el-button size="small" @click="$emit('retry')">重试</el-button></el-alert>
    <el-timeline v-else-if="versions.length"><el-timeline-item v-for="version in versions" :key="version.id" :type="version.id === currentId ? 'primary' : undefined" :timestamp="version.updatedAt"><strong>{{ version.versionNo }}</strong><span>{{ version.status }}</span></el-timeline-item></el-timeline>
    <el-empty v-else :image-size="48" description="暂无版本历史" />
  </div>
</template>
<style scoped>
.version-history { padding-top: 18px; border-top: 1px solid var(--erp-border); }.version-history h3 { margin: 0 0 14px; font-size: 14px; }.version-history strong { margin-right: 10px; }.version-history span, .history-state { color: var(--erp-secondary); font-size: 12px; }
</style>
