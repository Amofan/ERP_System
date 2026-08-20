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
const loadStatistics = async () => {
  statisticsError.value = ''
  try {
    const data = await apiAdapter.receivableStatistics() as Record<string, number>
    summary.value[0].value = data.total; summary.value[1].value = data.monthAdded; summary.value[2].value = data.received; summary.value[3].value = data.overdue
  } catch (exception) { statisticsError.value = exception instanceof Error ? exception.message : '应收统计加载失败' }
}
onMounted(loadStatistics)
</script>
<template><section><el-alert v-if="statisticsError" class="statistics-error" :title="statisticsError" type="error" show-icon :closable="false"><el-button size="small" @click="loadStatistics">重新加载</el-button></el-alert><BusinessTablePage :config="receivableConfig" :summary="summary" /></section></template>
<style scoped>.statistics-error { margin-bottom: 12px; }</style>
