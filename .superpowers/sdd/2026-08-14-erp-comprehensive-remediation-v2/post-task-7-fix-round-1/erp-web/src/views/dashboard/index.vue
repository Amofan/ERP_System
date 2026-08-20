<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import * as Icons from '@element-plus/icons-vue'
import type { EChartsOption } from 'echarts'
import { apiAdapter, type DashboardData, type DashboardRange } from '@/api/adapter'
import { formatMoney } from '@/utils/format'
import EChart from '@/components/charts/EChart.vue'
import StatusTag from '@/components/common/StatusTag.vue'

const loading = ref(true)
const error = ref('')
const data = ref<DashboardData | null>(null)
const range = ref<DashboardRange>('6m')
const iconFor = (name: string) => Icons[name as keyof typeof Icons]
const salesOrderAmount = computed(() => data.value?.summary.find((item) => item.key === 'salesOrderAmount')?.value ?? 0)
const momPresentation = (change: number) => {
  const value = Math.abs(change).toFixed(1)
  if (change > 0) return { className: 'up', text: `↑ ${value}%` }
  if (change < 0) return { className: 'down', text: `↓ ${value}%` }
  return { className: 'flat', text: `持平 ${value}%` }
}

const trendOption = computed<EChartsOption>(() => ({
  tooltip: { trigger: 'axis' },
  grid: { left: 12, right: 16, top: 18, bottom: 4, containLabel: true },
  xAxis: { type: 'category', boundaryGap: false, data: data.value?.months, axisLine: { lineStyle: { color: '#e5e7eb' } }, axisLabel: { color: '#98a2b3', fontSize: 10 } },
  yAxis: { type: 'value', axisLabel: { color: '#98a2b3', fontSize: 10, formatter: (value: number) => `${value / 10000}万` }, splitLine: { lineStyle: { color: '#eef1f5', type: 'dashed' } } },
  series: [{ type: 'line', data: data.value?.salesTrend, smooth: true, symbolSize: 6, lineStyle: { width: 3, color: '#1677ff' }, itemStyle: { color: '#1677ff' }, areaStyle: { color: 'rgba(22,119,255,.06)' } }],
}))

const ratioOption = computed<EChartsOption>(() => ({
  tooltip: { trigger: 'item', formatter: '{b}: {c}%' },
  legend: { orient: 'vertical', right: 2, top: 'center', itemWidth: 8, itemHeight: 8, textStyle: { color: '#667085', fontSize: 10 } },
  color: ['#5b8ff9', '#5ad8a6', '#f6bd16', '#7c5cfc', '#9ca3af'],
  series: [{ type: 'pie', radius: ['46%', '68%'], center: ['34%', '52%'], label: { show: false }, data: data.value?.productRatio }],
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
  <section class="dashboard">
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
      <div class="kpi-grid">
        <article v-for="item in data.summary" :key="item.key" class="kpi-card erp-card">
          <span class="kpi-icon" :style="{ color: item.color, background: `${item.color}14` }">
            <el-icon><component :is="iconFor(item.icon)" /></el-icon>
          </span>
          <div>
            <span>{{ item.label }}</span>
            <strong>{{ item.count ? item.value : formatMoney(item.value) }}</strong>
            <small v-if="item.available">较上月 <b :class="momPresentation(item.change!).className">{{ momPresentation(item.change!).text }}</b></small>
            <small v-else>暂无环比</small>
          </div>
        </article>
      </div>
      <div class="chart-grid">
        <article class="panel trend-panel erp-card">
          <header><strong>销售额趋势</strong><el-select :model-value="range" size="small" style="width: 92px" @update:model-value="changeRange"><el-option label="近6个月" value="6m" /><el-option label="近9个月" value="9m" /><el-option label="近12个月" value="12m" /></el-select></header>
          <EChart :option="trendOption" :label="`${range}销售额趋势折线图`" />
        </article>
        <article class="panel ratio-panel erp-card">
          <header><strong>销售额占比 <small>（按产品类别）</small></strong></header>
          <div class="ratio-wrap"><EChart :option="ratioOption" label="各产品类别销售额占比环形图" /><div class="ratio-total"><b>{{ formatMoney(salesOrderAmount) }}</b><span>总销售额</span></div></div>
        </article>
        <article class="panel todo-panel erp-card">
          <header><strong>待办事项</strong><RouterLink class="panel-more" to="/sales/orders">更多</RouterLink></header>
          <ul><li v-for="todo in data.todos" :key="todo.label"><span><i :style="{ background: todo.color }" />{{ todo.label }}</span><b :style="{ color: todo.color, background: `${todo.color}12` }">{{ todo.count }}</b></li></ul>
        </article>
      </div>
      <div class="bottom-grid">
        <article class="panel erp-card">
          <header><strong>最新业务单据</strong><RouterLink class="panel-more" to="/sales/orders">更多</RouterLink></header>
          <el-table :data="data.recentDocuments" size="small">
            <el-table-column prop="orderNo" label="订单编号" min-width="120" />
            <el-table-column prop="customerName" label="客户名称" min-width="150" show-overflow-tooltip />
            <el-table-column label="订单金额" min-width="110"><template #default="{ row }">{{ formatMoney(row.totalAmount) }}</template></el-table-column>
            <el-table-column prop="orderDate" label="订单日期" min-width="100" />
            <el-table-column label="状态" width="82"><template #default="{ row }"><StatusTag :status="row.status" /></template></el-table-column>
          </el-table>
        </article>
        <article class="panel erp-card">
          <header><strong>库存预警</strong><RouterLink class="panel-more" to="/inventory/list">更多</RouterLink></header>
          <el-table :data="data.inventoryAlerts" size="small">
            <el-table-column prop="sku" label="商品编号" min-width="85" />
            <el-table-column prop="productName" label="商品名称" min-width="130" />
            <el-table-column prop="availableQuantity" label="可用库存" width="80" />
            <el-table-column label="状态" width="72"><template #default="{ row }"><StatusTag :status="row.status" /></template></el-table-column>
          </el-table>
        </article>
      </div>
    </template>
  </section>
</template>

<style scoped>
.dashboard { min-height: calc(100vh - 104px); }
.dashboard-skeleton { display: grid; grid-template-columns: repeat(6, minmax(0, 1fr)); gap: 16px; } .skeleton-card { height: 120px; padding: 18px 14px; background: #fff; border: 1px solid var(--erp-border); border-radius: 8px; } .skeleton-card :deep(.el-skeleton__template) { display: flex; gap: 12px; } .skeleton-card :deep(.el-skeleton__template > div) { flex: 1; } .skeleton-chart { grid-column: span 3; height: 284px; padding: 24px; background: #fff; border: 1px solid var(--erp-border); border-radius: 8px; }
.kpi-grid { display: grid; grid-template-columns: repeat(6, minmax(0, 1fr)); gap: 16px; }
.kpi-card { min-height: 120px; display: flex; align-items: flex-start; gap: 12px; padding: 18px 14px; }
.kpi-icon { flex: 0 0 38px; width: 38px; height: 38px; display: grid; place-items: center; border-radius: 50%; font-size: 19px; }
.kpi-card div { min-width: 0; display: flex; flex-direction: column; }
.kpi-card span { color: var(--erp-secondary); font-size: 12px; white-space: nowrap; }
.kpi-card strong { margin: 7px 0 8px; color: #101828; font-size: 18px; font-weight: 650; white-space: nowrap; }
.kpi-card small { color: var(--erp-muted); font-size: 10px; white-space: nowrap; }
.kpi-card small b { margin-left: 5px; } .up { color: #ef4444; } .down { color: #22c55e; } .flat { color: var(--erp-secondary); }
.chart-grid { display: grid; grid-template-columns: minmax(0, 1.55fr) minmax(320px, .95fr) minmax(250px, .75fr); gap: 16px; margin-top: 16px; }
.bottom-grid { display: grid; grid-template-columns: 1.65fr 1fr; gap: 16px; margin-top: 16px; }
.panel { min-width: 0; height: 284px; padding: 0 16px 14px; } .bottom-grid .panel { height: auto; min-height: 304px; }
.panel header { height: 50px; display: flex; align-items: center; justify-content: space-between; } .panel header strong { font-size: 14px; } .panel header small { color: var(--erp-secondary); font-weight: 400; }
.panel-more { color: var(--erp-primary); font-size: 12px; text-decoration: none; } .panel-more:hover { color: #409eff; }
.trend-panel :deep(.echart-root), .ratio-wrap { height: 220px; } .ratio-wrap { position: relative; }
.ratio-total { position: absolute; top: 50%; left: 34%; display: flex; flex-direction: column; align-items: center; transform: translate(-50%, -50%); pointer-events: none; } .ratio-total b { font-size: 12px; } .ratio-total span { margin-top: 3px; color: var(--erp-muted); font-size: 9px; }
.todo-panel ul { margin: 0; padding: 0; list-style: none; } .todo-panel li { height: 42px; display: flex; align-items: center; justify-content: space-between; border-bottom: 1px solid #f1f3f6; font-size: 12px; }
.todo-panel li span { display: flex; align-items: center; gap: 9px; } .todo-panel i { width: 8px; height: 8px; border-radius: 2px; } .todo-panel li b { min-width: 25px; padding: 3px 7px; text-align: center; border-radius: 9px; font-size: 10px; }
@media (max-width: 1300px) { .dashboard-skeleton { grid-template-columns: repeat(3, 1fr); } .kpi-grid { grid-template-columns: repeat(3, 1fr); } .chart-grid { grid-template-columns: 1fr 1fr; } .todo-panel { grid-column: 1 / -1; height: auto; } .todo-panel ul { display: grid; grid-template-columns: repeat(5, 1fr); } .todo-panel li { padding: 0 10px; border-bottom: 0; } }
@media (max-width: 900px) { .dashboard-skeleton { grid-template-columns: 1fr 1fr; gap: 10px; } .skeleton-chart { grid-column: 1 / -1; } .kpi-grid { grid-template-columns: 1fr 1fr; gap: 10px; } .kpi-card { min-height: 110px; padding: 14px 10px; } .kpi-icon { display: none; } .chart-grid, .bottom-grid { grid-template-columns: 1fr; gap: 10px; margin-top: 10px; } .ratio-panel, .trend-panel { height: 285px; overflow: hidden; } .bottom-grid .panel { height: auto; min-height: 285px; } .todo-panel ul { grid-template-columns: 1fr; } .todo-panel li { border-bottom: 1px solid #f1f3f6; } }
</style>
