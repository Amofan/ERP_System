<script setup lang="ts">
import { Search } from '@element-plus/icons-vue'
defineProps<{ message?: string }>()
</script>
<template><div class="empty-state"><el-icon><Search /></el-icon><strong>{{ message ?? '暂无符合条件的数据' }}</strong><span>调整查询条件后重试</span></div></template>
<style scoped>
.empty-state { min-height: 260px; display: flex; flex-direction: column; align-items: center; justify-content: center; color: var(--erp-muted); }
.el-icon { margin-bottom: 12px; font-size: 36px; } strong { color: var(--erp-secondary); font-size: 14px; } span { margin-top: 4px; font-size: 12px; }
</style>
