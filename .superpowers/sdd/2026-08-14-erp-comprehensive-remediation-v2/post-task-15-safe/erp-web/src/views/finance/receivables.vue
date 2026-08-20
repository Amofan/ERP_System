<script setup lang="ts">
import { onMounted, ref } from 'vue'
import BusinessTablePage from '@/components/common/BusinessTablePage.vue'
import { apiAdapter } from '@/api/adapter'
import { receivableConfig } from '@/views/pageConfigs'

const summary = ref([
  { label: '应收总额', value: 0, format: 'money' }, { label: '本月新增', value: 0, format: 'money' },
  { label: '已回款', value: 0, format: 'money', tone: '#22c55e' }, { label: '逾期金额', value: 0, format: 'money', tone: '#ef4444' },
])
const statisticsError = ref('')
const statisticsLoading = ref(true)
const loadStatistics = async () => {
  statisticsLoading.value = true
  statisticsError.value = ''
  try {
    const data = await apiAdapter.receivableStatistics() as Record<string, number>
    summary.value[0].value = data.total; summary.value[1].value = data.monthAdded; summary.value[2].value = data.received; summary.value[3].value = data.overdue
  } catch (exception) { statisticsError.value = exception instanceof Error ? exception.message : '应收统计加载失败' }
  finally { statisticsLoading.value = false }
}
onMounted(loadStatistics)
</script>
<template><section><div v-if="statisticsLoading" class="statistics-skeleton" role="status" aria-label="应收统计加载中"><div v-for="index in 4" :key="index"><el-skeleton animated><template #template><el-skeleton-item variant="text" style="width: 45%" /><el-skeleton-item variant="h1" style="width: 70%; margin-top: 14px" /></template></el-skeleton></div></div><el-alert v-else-if="statisticsError" class="statistics-error" :title="statisticsError" type="error" show-icon :closable="false"><el-button size="small" :loading="statisticsLoading" :disabled="statisticsLoading" @click="loadStatistics">重新加载</el-button></el-alert><BusinessTablePage :config="receivableConfig" :summary="statisticsLoading || statisticsError ? undefined : summary" /></section></template>
<style scoped>.statistics-error { margin-bottom: 12px; } .statistics-skeleton { min-height: 104px; display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); margin-bottom: 12px; background: #fff; border: 1px solid var(--erp-border); border-radius: 8px; overflow: hidden; } .statistics-skeleton > div { display: flex; align-items: center; padding: 20px 24px; border-right: 1px solid var(--erp-border); } .statistics-skeleton > div:last-child { border-right: 0; } @media (max-width: 900px) { .statistics-skeleton { grid-template-columns: repeat(2, minmax(0, 1fr)); } .statistics-skeleton > div { min-height: 84px; padding: 14px; } }</style>
