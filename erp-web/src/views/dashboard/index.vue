<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import * as Icons from '@element-plus/icons-vue'
import type { EChartsOption } from 'echarts'
import { apiAdapter, type DashboardData, type DashboardRange } from '@/api/adapter'
import { formatMoney, formatNumber } from '@/utils/format'
import EChart from '@/components/charts/EChart.vue'
import StatusTag from '@/components/common/StatusTag.vue'

const loading = ref(true)
const error = ref('')
const data = ref<DashboardData | null>(null)
const range = ref<DashboardRange>('6m')
const iconFor = (name: string) => Icons[name as keyof typeof Icons]
const salesOrderAmount = computed(() => data.value?.summary.find((item) => item.key === 'salesOrderAmount')?.value ?? 0)
const productRatioTotal = computed(() => data.value?.productRatio.reduce((total, item) => total + Math.max(0, Number(item.value) || 0), 0) ?? 0)
const dashboardKpis = computed(() => {
  if (!data.value) return []
  const summary = data.value.summary
  const item = (key: string) => summary.find((entry) => entry.key === key)
  const todoCount = (keyword: string) => data.value?.todos.find((todo) => todo.label.includes(keyword))?.count ?? 0
  return [
    { ...(item('salesOrderAmount') ?? summary[0]), key: 'monthlySalesOrders', label: '本月销售订单额', count: false },
    { ...(item('productionOrderCount') ?? summary[0]), key: 'pendingProduction', label: '待生产任务', value: todoCount('待生产任务'), count: true, available: false },
    { ...(item('inventoryValue') ?? summary[0]), key: 'inventoryWarnings', label: '库存预警', value: data.value.inventoryAlerts.length, count: true, available: false },
    { ...(item('receivableAmount') ?? summary[0]), key: 'pendingReceivables', label: '待回款金额', count: false },
  ]
})
const formatKpiMoney = (value: number) => `¥${formatNumber(value)}`
const formatProductRatioLegend = (name: string) => {
  const value = Math.max(0, Number(data.value?.productRatio.find((item) => item.name === name)?.value) || 0)
  const percentage = productRatioTotal.value > 0 ? (value / productRatioTotal.value) * 100 : 0
  return `${name}  ${percentage.toFixed(1)}%`
}
const todoIconFor = (label: string) => iconFor(label.includes('销售') ? 'Tickets' : label.includes('采购') ? 'ShoppingCart' : label.includes('库存') ? 'Warning' : label.includes('生产') ? 'SetUp' : 'Wallet')
const momPresentation = (change: number) => {
  const value = Math.abs(change).toFixed(1)
  if (change > 0) return { className: 'up', text: `↑ ${value}%` }
  if (change < 0) return { className: 'down', text: `↓ ${value}%` }
  return { className: 'flat', text: `持平 ${value}%` }
}

const trendOption = computed<EChartsOption>(() => ({
  tooltip: { trigger: 'axis' },
  grid: { left: 82, right: 48, top: 42, bottom: 24, containLabel: true },
  xAxis: { type: 'category', boundaryGap: false, data: data.value?.months, axisLine: { lineStyle: { color: '#e5e7eb' } }, axisLabel: { color: '#98a2b3', fontSize: 10 } },
  yAxis: { type: 'value', max: 1_400_000, interval: 200_000, axisLabel: { color: '#98a2b3', fontSize: 10, formatter: (value: number) => `${value / 10000}万` }, splitLine: { lineStyle: { color: '#eef1f5', type: 'dashed' } } },
  series: [{ type: 'line', data: data.value?.salesTrend, smooth: true, symbolSize: 6, lineStyle: { width: 3, color: '#1677ff' }, itemStyle: { color: '#1677ff' }, areaStyle: { color: 'rgba(22,119,255,.06)' } }],
}))

const ratioOption = computed<EChartsOption>(() => ({
  tooltip: { trigger: 'item', formatter: '{b}: {d}%' },
  legend: { orient: 'vertical', right: 2, top: 'center', itemWidth: 8, itemHeight: 8, formatter: formatProductRatioLegend, textStyle: { color: '#667085', fontSize: 10 } },
  color: ['#5b8ff9', '#5ad8a6', '#f6bd16', '#7c5cfc', '#9ca3af'],
  series: [{ type: 'pie', radius: ['46%', '68%'], center: ['32%', '51%'], label: { show: false }, data: data.value?.productRatio }],
}))

const load = async () => {
  loading.value = true
  error.value = ''
  try { data.value = await apiAdapter.dashboard(range.value) }
  catch (exception) { error.value = exception instanceof Error ? exception.message : '加载失败' }
  finally { loading.value = false }
}
const changeRange = async (value: DashboardRange) => {
  range.value = value
  if (!data.value) {
    await load()
    return
  }
  loading.value = true
  error.value = ''
  try {
    const trend = await apiAdapter.dashboardTrend(value)
    data.value = { ...data.value, months: trend.map((point) => point.month), salesTrend: trend.map((point) => point.value) }
  } catch (exception) {
    error.value = exception instanceof Error ? exception.message : '加载失败'
  } finally {
    loading.value = false
  }
}
onMounted(load)
</script>

<template>
  <section class="dashboard dashboard-page">
    <div v-if="loading" class="dashboard-skeleton" aria-label="工作台加载中">
      <el-skeleton v-for="index in 6" :key="index" animated class="skeleton-card">
        <template #template><el-skeleton-item variant="circle" style="width:38px;height:38px" /><div><el-skeleton-item variant="text" style="width:72px" /><el-skeleton-item variant="h1" style="width:110px;margin-top:12px" /><el-skeleton-item variant="text" style="width:82px;margin-top:10px" /></div></template>
      </el-skeleton>
      <el-skeleton animated class="skeleton-chart" :rows="8" />
      <el-skeleton animated class="skeleton-chart" :rows="8" />
    </div>
    <el-alert v-if="error" :title="error" type="error" show-icon :closable="false">
      <el-button size="small" @click="load">重新加载</el-button>
    </el-alert>
    <template v-else-if="data">
      <header class="dashboard-heading"><div><span>ERP MANAGEMENT</span><h1>ERP经营看板</h1></div><p>今日经营概览</p></header>
      <div class="kpi-grid">
        <article v-for="item in dashboardKpis" :key="item.key" class="kpi-card erp-card">
          <span class="kpi-icon" :style="{ background: item.color }">
            <el-icon><component :is="iconFor(item.icon)" /></el-icon>
          </span>
          <div>
            <span>{{ item.label }}</span>
            <strong>{{ item.count ? item.value : formatKpiMoney(item.value) }}</strong>
            <small v-if="item.available">较上月 <b :class="momPresentation(item.change!).className">{{ momPresentation(item.change!).text }}</b></small>
            <small v-else>暂无环比</small>
          </div>
        </article>
      </div>
      <div class="chart-grid">
        <article class="panel trend-panel erp-card">
          <header><strong>销售趋势</strong><el-select :model-value="range" size="small" style="width: 92px" @update:model-value="changeRange"><el-option label="近6个月" value="6m" /><el-option label="近9个月" value="9m" /><el-option label="近12个月" value="12m" /></el-select></header>
          <EChart :option="trendOption" :label="`${range}销售额趋势折线图`" />
        </article>
        <article class="panel ratio-panel erp-card">
          <header><strong>产品品类占比</strong></header>
          <div class="ratio-wrap"><EChart :option="ratioOption" label="各产品品类销售额占比环形图" /><div class="ratio-total"><b><span aria-hidden="true">{{ formatKpiMoney(salesOrderAmount) }}</span><span class="sr-only">{{ formatMoney(salesOrderAmount) }}</span></b><span>订单总额</span></div></div>
        </article>
        <article class="panel todo-panel erp-card">
          <header><strong>待办事项</strong><RouterLink class="panel-more" to="/sales/orders">更多</RouterLink></header>
          <ul><li v-for="todo in data.todos" :key="todo.label"><span><i class="todo-icon" :style="{ color: todo.color, background: `${todo.color}18` }"><el-icon><component :is="todoIconFor(todo.label)" /></el-icon></i>{{ todo.label }}</span><b :style="{ color: todo.color, background: `${todo.color}12` }">{{ todo.count }}</b></li></ul>
        </article>
      </div>
      <div class="bottom-grid">
        <article class="panel erp-card">
          <header><strong>最新业务单据</strong><RouterLink class="panel-more" to="/sales/orders">更多</RouterLink></header>
          <nav class="document-tabs" aria-label="业务单据分类"><span class="active">销售订单</span><span>采购订单</span><span>生产任务</span><span>成品入库</span></nav>
          <el-table :data="data.recentDocuments" size="small">
            <el-table-column prop="orderNo" label="订单编号" min-width="120" />
            <el-table-column prop="customerName" label="客户/经销商" min-width="150" show-overflow-tooltip />
            <el-table-column label="订单金额" min-width="110"><template #default="{ row }">{{ formatMoney(row.totalAmount) }}</template></el-table-column>
            <el-table-column prop="orderDate" label="订单日期" min-width="100" />
            <el-table-column label="交付状态" width="90"><template #default="{ row }"><StatusTag :status="row.status" module="sales" /></template></el-table-column>
          </el-table>
        </article>
        <article class="panel erp-card">
          <header><strong>库存预警</strong><RouterLink class="panel-more" to="/inventory/list">更多</RouterLink></header>
          <el-table :data="data.inventoryAlerts" size="small">
            <el-table-column prop="sku" label="物料/成品编码" min-width="110" />
            <el-table-column prop="productName" label="物料/成品名称" min-width="140" />
            <el-table-column prop="availableQuantity" label="可用库存" width="80" />
            <el-table-column label="状态" width="72"><template #default="{ row }"><StatusTag :status="row.status" /></template></el-table-column>
          </el-table>
        </article>
      </div>
    </template>
  </section>
</template>

<style scoped>
.dashboard { min-height: calc(100vh - var(--erp-header-height)); }
.dashboard-heading { min-height: 58px; display: flex; align-items: flex-start; justify-content: space-between; padding: 0 2px 14px; }
.dashboard-heading span { color: #8a6b52; font-size: 10px; font-weight: 700; letter-spacing: 0; }
.dashboard-heading h1 { margin: 3px 0 0; color: var(--erp-text); font-size: 22px; line-height: 28px; }
.dashboard-heading p { margin: 20px 0 0; color: var(--erp-muted); font-size: 12px; }
.dashboard-skeleton, .kpi-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: var(--erp-space-4); }
.skeleton-card { min-height: 132px; padding: 20px; background: var(--erp-surface); border: 1px solid var(--erp-border); border-radius: var(--erp-radius); }
.skeleton-card :deep(.el-skeleton__template) { display: flex; gap: 12px; }
.skeleton-card :deep(.el-skeleton__template > div) { flex: 1; }
.skeleton-chart { grid-column: span 3; min-height: 360px; padding: 24px; background: var(--erp-surface); border: 1px solid var(--erp-border); border-radius: var(--erp-radius); }
.kpi-card { min-height: 132px; display: flex; flex-direction: column; align-items: flex-start; gap: 10px; padding: 18px 20px; }
.kpi-icon { flex: 0 0 32px; width: 32px; height: 32px; display: grid; place-items: center; color: #fff; border-radius: 6px; font-size: 18px; }
.kpi-card div { min-width: 0; display: flex; flex-direction: column; }
.kpi-card span { color: var(--erp-secondary); font-size: 13px; white-space: nowrap; }
.kpi-card strong { margin: 8px 0; color: var(--erp-text); font-size: 24px; font-weight: 650; white-space: nowrap; }
.kpi-card small { color: var(--erp-muted); font-size: 12px; white-space: nowrap; }
.kpi-card small b { margin-left: 5px; }
.up { color: var(--erp-danger); }
.down { color: var(--erp-success); }
.flat { color: var(--erp-secondary); }
.chart-grid { display: grid; grid-template-columns: minmax(0, 1.35fr) minmax(340px, .92fr) minmax(260px, .72fr); gap: var(--erp-space-4); margin-top: var(--erp-space-4); }
.bottom-grid { display: grid; grid-template-columns: minmax(0, 1.35fr) minmax(0, 1fr); gap: var(--erp-space-4); margin-top: var(--erp-space-4); }
.panel { min-width: 0; height: 360px; padding: 0 20px 16px; }
.bottom-grid .panel { height: auto; min-height: 320px; }
.panel header { height: 56px; display: flex; align-items: center; justify-content: space-between; }
.panel header strong { font-size: 15px; }
.panel header small { color: var(--erp-secondary); font-weight: 400; }
.panel-more { color: var(--erp-primary); font-size: 13px; text-decoration: none; }
.panel-more:hover { color: var(--erp-primary-hover); }
.trend-panel :deep(.echart-root), .ratio-wrap { height: calc(360px - 72px); }
.ratio-wrap { position: relative; }
.ratio-total { position: absolute; top: 50%; left: 34%; display: flex; flex-direction: column; align-items: center; transform: translate(-50%, -50%); pointer-events: none; }
.ratio-total b { font-size: 13px; }
.ratio-total > span { margin-top: 3px; color: var(--erp-muted); font-size: 11px; }
.sr-only { position: absolute; width: 1px; height: 1px; padding: 0; margin: -1px; overflow: hidden; clip: rect(0,0,0,0); white-space: nowrap; border: 0; }
.todo-panel ul { margin: 0; padding: 0; list-style: none; }
.todo-panel li { height: 56px; display: flex; align-items: center; justify-content: space-between; border-bottom: 1px solid var(--erp-border); font-size: 13px; }
.todo-panel li span { display: flex; align-items: center; gap: 9px; }
.todo-panel .todo-icon { width: 24px; height: 24px; display: grid; place-items: center; border-radius: 4px; }
.todo-icon .el-icon { font-size: 14px; }
.todo-panel li b { min-width: 28px; padding: 3px 7px; text-align: center; border-radius: 10px; font-size: 11px; }
.document-tabs { height: 48px; display: flex; align-items: flex-end; gap: 28px; padding: 0 4px; border-bottom: 1px solid var(--erp-border); color: var(--erp-secondary); font-size: 13px; }
.document-tabs span { height: 36px; display: flex; align-items: center; border-bottom: 2px solid transparent; }
.document-tabs .active { color: var(--erp-primary); border-bottom-color: var(--erp-primary); font-weight: 600; }
@media (max-width: 1400px) {
  .dashboard-skeleton, .kpi-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .chart-grid { grid-template-columns: minmax(0, 1.2fr) minmax(300px, 1fr); }
  .todo-panel { grid-column: 1 / -1; height: auto; }
  .todo-panel ul { display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); }
  .todo-panel li { padding: 0 10px; border-bottom: 0; }
}
@media (max-width: 900px) {
  .dashboard-heading { min-height: 52px; padding-bottom: 10px; }
  .dashboard-heading h1 { font-size: 18px; line-height: 24px; }
  .dashboard-heading p { display: none; }
  .dashboard-skeleton, .kpi-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; }
  .skeleton-card { min-height: 108px; padding: 14px; }
  .skeleton-chart { grid-column: 1 / -1; min-height: 280px; }
  .kpi-card { min-height: 108px; padding: 14px; }
  .kpi-icon { display: none; }
  .kpi-card strong { margin: 7px 0; font-size: 19px; }
  .chart-grid, .bottom-grid { grid-template-columns: 1fr; gap: 10px; margin-top: 10px; }
  .panel { height: 300px; padding: 0 14px 12px; overflow: hidden; }
  .bottom-grid .panel { min-height: 280px; }
  .trend-panel :deep(.echart-root), .ratio-wrap { height: 232px; }
  .todo-panel ul { grid-template-columns: 1fr; }
  .todo-panel li { height: 44px; padding: 0; border-bottom: 1px solid var(--erp-border); }
  .document-tabs { gap: 20px; overflow-x: auto; white-space: nowrap; }
}
</style>
