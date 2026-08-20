<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import type { EChartsOption } from 'echarts'
import { Download, Refresh, Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { apiAdapter, type SalesReportData, type SalesReportQuery } from '@/api/adapter'
import { loadLookup } from '@/api/lookups'
import EmptyState from '@/components/common/EmptyState.vue'
import type { OptionItem } from '@/types/common'
import { downloadBlob, downloadCsv, formatMoney } from '@/utils/format'
import { wasRequestErrorNotified } from '@/utils/request'
import EChart from '@/components/charts/EChart.vue'

const query = reactive<SalesReportQuery>({ page: 1, pageSize: 10, customer: '', category: '' })
const dateRange = ref<string[]>([])
const customerText = ref('')
const customerOptions = ref<OptionItem[]>([])
const categoryOptions = ref<OptionItem[]>([])
const salespersonOptions = ref<OptionItem[]>([])
const lookupLoading = reactive({ customers: false, categories: false, salespersons: false })
const lookupError = reactive({ customers: '', categories: '', salespersons: '' })
const loading = ref(true)
const exporting = ref(false)
const error = ref('')
const data = ref<SalesReportData | null>(null)

const reportQuery = (): SalesReportQuery => ({
  ...query,
  startDate: dateRange.value[0],
  endDate: dateRange.value[1],
})

const load = async (resetPage = false) => {
  if (resetPage) query.page = 1
  loading.value = true
  error.value = ''
  try { data.value = await apiAdapter.report(reportQuery()) }
  catch (exception) {
    data.value = null
    error.value = exception instanceof Error ? exception.message : '报表加载失败'
  } finally { loading.value = false }
}

const loadFilterLookup = async (key: 'categories' | 'salespersons') => {
  lookupLoading[key] = true
  lookupError[key] = ''
  try {
    const options = await loadLookup(key)
    if (key === 'categories') categoryOptions.value = options
    else salespersonOptions.value = options
  } catch (exception) {
    lookupError[key] = exception instanceof Error ? exception.message : '名称加载失败'
  } finally { lookupLoading[key] = false }
}

const loadCustomers = async (keyword: string, callback: (options: OptionItem[]) => void) => {
  lookupLoading.customers = true
  lookupError.customers = ''
  try {
    customerOptions.value = await loadLookup('customers', keyword)
    callback(customerOptions.value)
  } catch (exception) {
    lookupError.customers = exception instanceof Error ? exception.message : '名称加载失败'
    callback([])
  } finally { lookupLoading.customers = false }
}

const retryCustomers = () => { void loadCustomers(customerText.value, (options) => { customerOptions.value = options }) }
const onCustomerInput = (value: string) => {
  query.customer = value
  query.customerId = undefined
}
const selectCustomer = (option: OptionItem) => {
  customerText.value = option.label
  query.customer = ''
  query.customerId = Number(option.value)
}
const reset = () => {
  Object.assign(query, { page: 1, pageSize: 10, customer: '', customerId: undefined, category: '', salespersonId: undefined })
  dateRange.value = []
  customerText.value = ''
  void load()
}
const changePage = (page: number) => {
  query.page = page
  void load()
}
const changePageSize = (pageSize: number) => {
  query.pageSize = pageSize
  void load(true)
}
const exportReport = async () => {
  if (exporting.value) return
  exporting.value = true
  try {
    const result = await apiAdapter.export('reports', reportQuery())
    if (apiAdapter.isMock) downloadCsv('家具销售分析-mock', result as Record<string, unknown>[])
    else downloadBlob('家具销售分析.xlsx', result as Blob)
  } catch (exception) {
    if (!wasRequestErrorNotified(exception)) ElMessage.error(exception instanceof Error ? exception.message : '报表导出失败')
  }
  finally { exporting.value = false }
}
const kpis = computed(() => data.value ? [
  { label: '家具订单额', value: data.value.summary.salesAmount, format: 'money' },
  { label: '家具销售成本', value: data.value.summary.costAmount, format: 'money' },
  { label: '毛利额', value: data.value.summary.grossProfit, format: 'money' },
  { label: '毛利率', value: data.value.summary.grossMargin, format: 'percent' },
] : [])
const hasActiveFilters = computed(() => Boolean(
  dateRange.value.length || customerText.value || query.customerId || query.category || query.salespersonId,
))
const useMockVisualStyle = computed(() => apiAdapter.isMock && !hasActiveFilters.value)
const reportTrend = computed(() => data.value?.trend ?? [])
const reportCategories = computed(() => data.value?.category ?? [])
const reportCategoryTotal = computed(() => reportCategories.value.reduce((total, item) => total + Number(item.value), 0))
const reportCategoryShare = (name: string) => {
  const value = Number(reportCategories.value.find((item) => item.name === name)?.value ?? 0)
  return reportCategoryTotal.value ? value * 100 / reportCategoryTotal.value : 0
}
const formatReportMoney = (value: number) => new Intl.NumberFormat('zh-CN', {
  style: 'currency', currency: 'CNY', maximumFractionDigits: 0,
}).format(value)
const compactAxisAmount = (value: string | number) => {
  const amount = Number(value)
  return Math.abs(amount) >= 10000 ? `${Number((amount / 10000).toFixed(1))}万` : String(value)
}
const trendOption = computed<EChartsOption>(() => ({
  tooltip: { trigger: 'axis' }, legend: { data: ['销售额', '成本'], top: 0, right: useMockVisualStyle.value ? 40 : 8, textStyle: { fontSize: useMockVisualStyle.value ? 14 : 10 } },
  grid: { top: 40, left: useMockVisualStyle.value ? 40 : 12, right: 12, bottom: 8, containLabel: true },
  xAxis: { type: 'category', data: reportTrend.value.map((point) => point.month), axisLabel: { fontSize: useMockVisualStyle.value ? 12 : 10 } },
  yAxis: { type: 'value', axisLabel: { formatter: compactAxisAmount, fontSize: useMockVisualStyle.value ? 12 : 10 }, splitLine: { lineStyle: { color: '#eef1f5' } } },
  series: [
    { name: '销售额', type: 'bar', barWidth: useMockVisualStyle.value ? '55%' : undefined, data: reportTrend.value.map((point) => point.salesAmount), itemStyle: { color: '#1677ff', borderRadius: [3, 3, 0, 0] } },
    { name: '成本', type: 'line', data: reportTrend.value.map((point) => point.costAmount), smooth: true, itemStyle: { color: '#f59e0b' }, lineStyle: { color: '#f59e0b', width: 2 } },
  ],
}))
const ratioOption = computed<EChartsOption>(() => ({
  tooltip: { trigger: 'item' }, legend: {
    orient: 'vertical', right: useMockVisualStyle.value ? 28 : 5, top: useMockVisualStyle.value ? '27%' : 'center',
    icon: useMockVisualStyle.value ? 'circle' : undefined, itemWidth: useMockVisualStyle.value ? 8 : undefined,
    itemHeight: useMockVisualStyle.value ? 8 : undefined, itemGap: useMockVisualStyle.value ? 39 : undefined,
    textStyle: { fontSize: useMockVisualStyle.value ? 16 : 10 },
    formatter: useMockVisualStyle.value
      ? (name: string) => `${name}      ${reportCategoryShare(name).toFixed(1)}%`
      : undefined,
  },
  color: ['#5b8ff9', '#5ad8a6', '#f6bd16', '#7c5cfc', '#9ca3af'],
  series: [{ type: 'pie', radius: ['50.75%', '73%'], center: ['28%', useMockVisualStyle.value ? '47.25%' : '50%'], label: { show: false }, data: reportCategories.value }],
}))
const categoryOption = computed<EChartsOption>(() => ({ tooltip:{trigger:'axis'}, grid:{left:10,right:10,bottom:8,containLabel:true}, xAxis:{type:'category',data:data.value?.category.map(item=>item.name),axisLabel:{fontSize:10,interval:0}}, yAxis:{type:'value',splitLine:{lineStyle:{color:'#eef1f5'}}}, series:[{type:'bar',data:data.value?.category.map(item=>item.value),itemStyle:{color:'#21b890',borderRadius:[3,3,0,0]}}] }))
const customerOption = computed<EChartsOption>(() => ({ tooltip:{trigger:'axis'}, grid:{left:12,right:14,bottom:8,containLabel:true}, xAxis:{type:'value',axisLabel:{formatter:compactAxisAmount},splitLine:{lineStyle:{color:'#eef1f5'}}}, yAxis:{type:'category',inverse:true,data:data.value?.customerTop.map(item=>item.name),axisLabel:{fontSize:9,width:90,overflow:'truncate'}}, series:[{type:'bar',data:data.value?.customerTop.map(item=>item.value),itemStyle:{color:'#7c5cfc',borderRadius:[0,3,3,0]}}] }))

onMounted(() => {
  void load()
  void loadFilterLookup('categories')
  void loadFilterLookup('salespersons')
})
</script>

<template>
  <section v-loading="loading" class="report-page erp-card">
    <header class="report-heading"><span>经营分析</span><h1>家具销售分析</h1></header>
    <div class="filters">
      <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" start-placeholder="开始日期" end-placeholder="结束日期" />
      <div class="lookup-filter"><el-autocomplete v-model="customerText" :fetch-suggestions="loadCustomers" value-key="label" placeholder="客户/经销商" clearable :loading="lookupLoading.customers" @input="onCustomerInput" @select="selectCustomer" /><div v-if="lookupError.customers" class="lookup-error"><span>名称加载失败</span><el-button link type="primary" @click="retryCustomers">重试</el-button></div></div>
      <div class="lookup-filter"><el-select v-model="query.category" aria-label="家具品类" placeholder="家具品类" clearable :loading="lookupLoading.categories"><el-option v-for="category in categoryOptions" :key="category.value" :label="category.label" :value="category.value" :disabled="category.disabled" /></el-select><div v-if="lookupError.categories" class="lookup-error"><span>名称加载失败</span><el-button link type="primary" @click="loadFilterLookup('categories')">重试</el-button></div></div>
      <div class="lookup-filter"><el-select v-model="query.salespersonId" aria-label="销售人员" placeholder="销售人员" clearable :loading="lookupLoading.salespersons"><el-option v-for="salesperson in salespersonOptions" :key="salesperson.value" :label="salesperson.label" :value="salesperson.value" :disabled="salesperson.disabled" /></el-select><div v-if="lookupError.salespersons" class="lookup-error"><span>名称加载失败</span><el-button link type="primary" @click="loadFilterLookup('salespersons')">重试</el-button></div></div>
      <el-button type="primary" :icon="Search" :loading="loading" @click="load(true)">查询</el-button><el-button :icon="Refresh" @click="reset">重置</el-button><el-button :icon="Download" :loading="exporting" :disabled="exporting" @click="exportReport">导出</el-button>
    </div>
    <el-alert v-if="error" class="report-error" :title="error" type="error" show-icon :closable="false"><el-button size="small" @click="load">重新加载</el-button></el-alert>
    <template v-if="data">
      <div class="report-kpis"><div v-for="item in kpis" :key="item.label"><span>{{ item.label }}</span><strong>{{ item.format === 'money' ? formatReportMoney(item.value) : `${item.value}%` }}</strong></div></div>
      <div class="report-charts"><article><h2>家具销售趋势</h2><EChart :option="trendOption" label="月度家具销售额与成本趋势组合图" /></article><article><h2>家具品类占比</h2><EChart :option="ratioOption" label="各家具品类销售占比环形图" /></article><article><h2>产品系列销售</h2><EChart :option="categoryOption" label="各家具产品系列销售额柱状图" /></article><article><h2>客户销售 Top10</h2><EChart :option="customerOption" label="客户与经销商销售额排名横向柱状图" /></article></div>
      <div class="report-table"><h2>家具销售明细</h2><el-table v-if="data.details.total" :data="data.details.records"><el-table-column prop="month" label="月份"/><el-table-column prop="orderCount" label="家具订单数"/><el-table-column label="订单金额"><template #default="{row}">{{formatMoney(row.salesAmount)}}</template></el-table-column><el-table-column label="销售成本"><template #default="{row}">{{formatMoney(row.costAmount)}}</template></el-table-column><el-table-column label="毛利额"><template #default="{row}">{{formatMoney(row.grossProfit)}}</template></el-table-column><el-table-column label="毛利率"><template #default="{row}">{{row.grossMargin}}%</template></el-table-column></el-table><EmptyState v-else message="暂无家具销售明细" /><el-pagination v-if="data.details.total" v-model:current-page="query.page" v-model:page-size="query.pageSize" class="report-pagination" background layout="total, sizes, prev, pager, next" :total="data.details.total" :page-sizes="[10, 20, 50, 100]" @current-change="changePage" @size-change="changePageSize" /></div>
    </template>
  </section>
</template>

<style scoped>
.report-page { width: 100%; min-width: 0; min-height: calc(100vh - var(--erp-header-height)); overflow: hidden; background: transparent; border: 0; border-radius: 0; box-shadow: none; }
.report-heading { min-height: 58px; padding: 0 2px 14px; }
.report-heading span { color: #8a6b52; font-size: 11px; font-weight: 700; }
.report-heading h1 { margin: 3px 0 0; color: var(--erp-text); font-size: 22px; line-height: 28px; }
.filters { display: flex; flex-wrap: wrap; gap: 12px; align-items: flex-start; padding: 16px; background: var(--erp-surface); border: 1px solid var(--erp-border); border-radius: var(--erp-radius); }
.filters :deep(.el-date-editor) { width: 260px; }
.lookup-filter, .lookup-filter :deep(.el-autocomplete), .filters .el-select { width: 160px; }
.lookup-error { display: flex; align-items: center; gap: 4px; margin-top: 4px; color: var(--erp-danger); font-size: 12px; }
.lookup-error :deep(.el-button) { height: auto; min-height: 0; padding: 0; }
.report-error { margin: 16px 0; }
.report-kpis { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 16px; margin-top: 16px; }
.report-kpis div { min-width: 0; min-height: 112px; display: flex; flex-direction: column; justify-content: center; gap: 8px; padding: 18px 20px; background: var(--erp-surface); border: 1px solid var(--erp-border); border-radius: var(--erp-radius); }
.report-kpis span { color: var(--erp-secondary); font-size: 13px; }
.report-kpis strong { overflow-wrap: anywhere; color: var(--erp-text); font-size: 24px; font-weight: 650; }
.report-charts { display: grid; grid-template-columns: minmax(0, 1.15fr) minmax(0, 1fr); gap: 16px; margin-top: 16px; }
.report-charts article { min-width: 0; height: 350px; padding: 0 20px 16px; overflow: hidden; background: var(--erp-surface); border: 1px solid var(--erp-border); border-radius: var(--erp-radius); }
.report-charts h2, .report-table h2 { height: 54px; margin: 0; display: flex; align-items: center; color: var(--erp-text); font-size: 15px; }
.report-charts :deep(.echart-root) { height: 280px; }
.report-table { min-width: 0; margin-top: 16px; padding: 0 20px 16px; overflow-x: auto; background: var(--erp-surface); border: 1px solid var(--erp-border); border-radius: var(--erp-radius); }
.report-table :deep(.el-table) { min-width: 760px; }
.report-table :deep(.cell) { white-space: nowrap; }
.report-pagination { display: flex; justify-content: flex-end; margin-top: 16px; }
@media (max-width: 1100px) { .report-charts { grid-template-columns: 1fr 1fr; } }
@media (max-width: 900px) {
  .report-heading { min-height: 52px; padding-bottom: 10px; }
  .report-heading h1 { font-size: 18px; line-height: 24px; }
  .filters { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; padding: 12px; }
  .filters > *, .filters :deep(.el-date-editor), .lookup-filter, .lookup-filter :deep(.el-autocomplete), .filters .el-select { width: 100% !important; min-width: 0; }
  .report-kpis { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; margin-top: 10px; }
  .report-kpis div { min-height: 92px; padding: 14px; }
  .report-kpis strong { font-size: 20px; white-space: nowrap; }
  .report-charts { grid-template-columns: 1fr; gap: 10px; margin-top: 10px; }
  .report-charts article { height: 300px; padding: 0 14px 12px; }
  .report-charts :deep(.echart-root) { height: 234px; }
  .report-table { margin-top: 10px; padding: 0 14px 14px; }
  .report-pagination { justify-content: center; }
}
</style>
