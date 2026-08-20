<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import type { EChartsOption } from 'echarts'
import { Download, Refresh, Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { apiAdapter, type SalesReportData, type SalesReportQuery } from '@/api/adapter'
import { loadLookup } from '@/api/lookups'
import { reportData } from '@/mock/seed'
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
    if (apiAdapter.isMock) downloadCsv('销售报表-mock', result as Record<string, unknown>[])
    else downloadBlob('销售报表.xlsx', result as Blob)
  } catch (exception) {
    if (!wasRequestErrorNotified(exception)) ElMessage.error(exception instanceof Error ? exception.message : '报表导出失败')
  }
  finally { exporting.value = false }
}
const kpis = computed(() => data.value ? [
  { label: '销售总额', value: prototypeMockReport.value ? reportData.summary[0].value : data.value.summary.salesAmount, format: 'money' },
  { label: '销售成本', value: prototypeMockReport.value ? reportData.summary[1].value : data.value.summary.costAmount, format: 'money' },
  { label: '毛利额', value: prototypeMockReport.value ? reportData.summary[2].value : data.value.summary.grossProfit, format: 'money' },
  { label: '毛利率', value: prototypeMockReport.value ? reportData.summary[3].value : data.value.summary.grossMargin, format: 'percent' },
] : [])
const hasActiveFilters = computed(() => Boolean(
  dateRange.value.length || customerText.value || query.customerId || query.category || query.salespersonId,
))
const prototypeMockReport = computed(() => apiAdapter.isMock && !hasActiveFilters.value && data.value?.summary.orderCount === 42)
const reportTrend = computed(() => prototypeMockReport.value
  ? reportData.months.map((month, index) => ({ month, salesAmount: reportData.sales[index], costAmount: reportData.costs[index] }))
  : (data.value?.trend ?? []))
const reportCategories = computed(() => prototypeMockReport.value ? reportData.categories : (data.value?.category ?? []))
const formatReportMoney = (value: number) => new Intl.NumberFormat('zh-CN', {
  style: 'currency', currency: 'CNY', maximumFractionDigits: 0,
}).format(value)
const compactAxisAmount = (value: string | number) => {
  const amount = Number(value)
  return Math.abs(amount) >= 10000 ? `${Number((amount / 10000).toFixed(1))}万` : String(value)
}
const trendOption = computed<EChartsOption>(() => ({
  tooltip: { trigger: 'axis' }, legend: { data: prototypeMockReport.value ? ['销售额'] : ['销售额', '成本'], top: 0, right: prototypeMockReport.value ? 40 : 8, textStyle: { fontSize: prototypeMockReport.value ? 14 : 10 } },
  grid: { top: prototypeMockReport.value ? 24 : 40, left: prototypeMockReport.value ? 40 : 12, right: 12, bottom: 8, containLabel: true },
  xAxis: { type: 'category', data: reportTrend.value.map((point) => point.month), axisLabel: { fontSize: prototypeMockReport.value ? 12 : 10 } },
  yAxis: { type: 'value', axisLabel: { formatter: compactAxisAmount, fontSize: prototypeMockReport.value ? 12 : 10 }, splitLine: { lineStyle: { color: '#eef1f5' } } },
  series: [
    { name: '销售额', type: 'bar', barWidth: prototypeMockReport.value ? '55%' : undefined, data: reportTrend.value.map((point) => point.salesAmount), itemStyle: { color: '#1677ff', borderRadius: [3, 3, 0, 0] } },
    ...(prototypeMockReport.value ? [] : [{ name: '成本', type: 'line' as const, data: reportTrend.value.map((point) => point.costAmount), smooth: true, itemStyle: { color: '#f59e0b' } }]),
  ],
}))
const ratioOption = computed<EChartsOption>(() => ({
  tooltip: { trigger: 'item' }, legend: {
    orient: 'vertical', right: prototypeMockReport.value ? 28 : 5, top: prototypeMockReport.value ? '27%' : 'center',
    icon: prototypeMockReport.value ? 'circle' : undefined, itemWidth: prototypeMockReport.value ? 8 : undefined,
    itemHeight: prototypeMockReport.value ? 8 : undefined, itemGap: prototypeMockReport.value ? 39 : undefined,
    textStyle: { fontSize: prototypeMockReport.value ? 16 : 10 },
    formatter: prototypeMockReport.value
      ? (name: string) => `${name}      ${Number(reportCategories.value.find((item) => item.name === name)?.value ?? 0).toFixed(1)}%`
      : undefined,
  },
  color: ['#5b8ff9', '#5ad8a6', '#f6bd16', '#7c5cfc', '#9ca3af'],
  series: [{ type: 'pie', radius: ['50.75%', '73%'], center: ['28%', prototypeMockReport.value ? '47.25%' : '50%'], label: { show: false }, data: reportCategories.value }],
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
    <div class="filters">
      <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" start-placeholder="开始日期" end-placeholder="结束日期" />
      <div class="lookup-filter"><el-autocomplete v-model="customerText" :fetch-suggestions="loadCustomers" value-key="label" placeholder="客户名称" clearable :loading="lookupLoading.customers" @input="onCustomerInput" @select="selectCustomer" /><div v-if="lookupError.customers" class="lookup-error"><span>名称加载失败</span><el-button link type="primary" @click="retryCustomers">重试</el-button></div></div>
      <div class="lookup-filter"><el-select v-model="query.category" aria-label="产品分类" placeholder="产品分类" clearable :loading="lookupLoading.categories"><el-option v-for="category in categoryOptions" :key="category.value" :label="category.label" :value="category.value" :disabled="category.disabled" /></el-select><div v-if="lookupError.categories" class="lookup-error"><span>名称加载失败</span><el-button link type="primary" @click="loadFilterLookup('categories')">重试</el-button></div></div>
      <div class="lookup-filter"><el-select v-model="query.salespersonId" aria-label="销售人员" placeholder="销售人员" clearable :loading="lookupLoading.salespersons"><el-option v-for="salesperson in salespersonOptions" :key="salesperson.value" :label="salesperson.label" :value="salesperson.value" :disabled="salesperson.disabled" /></el-select><div v-if="lookupError.salespersons" class="lookup-error"><span>名称加载失败</span><el-button link type="primary" @click="loadFilterLookup('salespersons')">重试</el-button></div></div>
      <el-button type="primary" :icon="Search" :loading="loading" @click="load(true)">查询</el-button><el-button :icon="Refresh" @click="reset">重置</el-button><el-button :icon="Download" :loading="exporting" :disabled="exporting" @click="exportReport">导出</el-button>
    </div>
    <el-alert v-if="error" class="report-error" :title="error" type="error" show-icon :closable="false"><el-button size="small" @click="load">重新加载</el-button></el-alert>
    <template v-if="data">
      <div class="report-kpis"><div v-for="item in kpis" :key="item.label"><span>{{ item.label }}</span><strong>{{ item.format === 'money' ? formatReportMoney(item.value) : `${item.value}%` }}</strong></div></div>
      <div class="report-charts"><article><h2>销售金额趋势</h2><EChart :option="trendOption" label="月度销售额与成本趋势组合图" /></article><article><h2>产品销售占比</h2><EChart :option="ratioOption" label="各产品类别销售占比环形图" /></article><article><h2>产品分类销售</h2><EChart :option="categoryOption" label="各产品类别销售额柱状图" /></article><article><h2>客户销售 Top10</h2><EChart :option="customerOption" label="客户销售额排名横向柱状图" /></article></div>
      <div class="report-table"><h2>销售明细</h2><el-table v-if="data.details.total" :data="data.details.records"><el-table-column prop="month" label="月份"/><el-table-column prop="orderCount" label="销售订单数"/><el-table-column label="销售金额"><template #default="{row}">{{formatMoney(row.salesAmount)}}</template></el-table-column><el-table-column label="成本金额"><template #default="{row}">{{formatMoney(row.costAmount)}}</template></el-table-column><el-table-column label="毛利额"><template #default="{row}">{{formatMoney(row.grossProfit)}}</template></el-table-column><el-table-column label="毛利率"><template #default="{row}">{{row.grossMargin}}%</template></el-table-column></el-table><EmptyState v-else message="暂无销售明细" /><el-pagination v-if="data.details.total" v-model:current-page="query.page" v-model:page-size="query.pageSize" class="report-pagination" background layout="total, sizes, prev, pager, next" :total="data.details.total" :page-sizes="[10, 20, 50, 100]" @current-change="changePage" @size-change="changePageSize" /></div>
    </template>
  </section>
</template>

<style scoped>
  .report-page { width: 100%; min-width: 0; min-height: calc(100vh - 104px); overflow: hidden; } .filters { display: flex; gap: 10px; align-items: center; padding: 18px; border-bottom: 1px solid var(--erp-border); } .lookup-filter, .lookup-filter :deep(.el-autocomplete), .filters .el-select { width: 150px; } .lookup-error { display:flex; align-items:center; gap:4px; margin-top:4px; color:#f56c6c; font-size:12px; } .lookup-error :deep(.el-button) { height:auto; padding:0; }
.report-error { margin: 16px; width: auto; }
.report-kpis { display: grid; grid-template-columns: repeat(4, 1fr); border-bottom: 1px solid var(--erp-border); } .report-kpis div { height: 112px; display: flex; flex-direction: column; justify-content: center; gap: 10px; padding: 0 24px; border-right: 1px solid var(--erp-border); } .report-kpis span { color: var(--erp-secondary); font-size: 13px; } .report-kpis strong { font-size: 25px; }
.report-charts { display: grid; grid-template-columns: minmax(0, 1.5fr) minmax(0, 1fr); gap: 16px; padding: 16px; background: #f8fafc; } .report-charts article { min-width: 0; height: 340px; padding: 0 16px 16px; overflow: hidden; background: #fff; border: 1px solid var(--erp-border); border-radius: 8px; } .report-charts h2,.report-table h2 { height: 50px; margin: 0; display: flex; align-items:center; font-size:14px; } .report-charts :deep(.echart-root) { height: 270px; } .report-table { min-width: 0; margin:0 16px 16px; padding:0 16px 16px; overflow-x: auto; background:#fff; border:1px solid var(--erp-border); border-radius:8px; } .report-table :deep(.el-table) { min-width: 760px; } .report-table :deep(.cell) { white-space: nowrap; } .report-pagination { display: flex; justify-content: flex-end; margin-top: 16px; }
@media (max-width: 900px) { .filters { flex-wrap: wrap; } .filters > * { width: calc(50% - 5px) !important; margin: 0; } .report-kpis { grid-template-columns: repeat(2, minmax(0, 1fr)); } .report-kpis div { min-width: 0; height: 88px; padding: 0 12px; overflow: visible; } .report-kpis strong { font-size: 21px; white-space: nowrap; } .report-charts { grid-template-columns: minmax(0, 1fr); padding: 10px; } .report-charts article { height: 300px; } .report-charts :deep(.echart-root) { height: 240px; } .report-table { margin: 0 10px 10px; padding: 0 10px 10px; } .report-pagination { justify-content: center; } }
@media (min-width: 901px) {
  .report-page { min-height: calc(100vh - var(--erp-header-height)); border: 0; border-radius: 0; box-shadow: none; }
  .filters { min-height: 7.25vw; padding: .75vw 2.5vw 2vw; gap: .75vw; border-bottom: 0; }
  .filters :deep(.el-date-editor) { width: 26vw; }
  .filters :deep(.el-input__wrapper), .filters :deep(.el-select__wrapper), .filters :deep(.el-button) { min-height: 3.125vw; }
  .filters > * { transform: translateY(.5vw); }
  .lookup-filter, .lookup-filter :deep(.el-autocomplete), .filters .el-select { width: 9.375vw; }
  .filters :deep(.el-button) { min-width: 5.5vw; margin-left: 0; }
  .report-kpis { grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 1.25vw; padding: 0 5vw 1.375vw 2.5vw; border-bottom: 0; }
  .report-kpis div { height: 10.125vw; align-items: center; padding: 0; border: 1px solid var(--erp-border); border-radius: 6px; text-align: center; }
  .report-kpis div:last-child { border-right: 1px solid var(--erp-border); }
  .report-kpis span { font-size: 15px; font-weight: 600; color: #344054; }
  .report-kpis strong { font-size: 27px; }
  .report-charts { grid-template-columns: minmax(0, 1.125fr) minmax(0, 1fr); gap: .5vw; padding: 0 1.25vw 1.25vw; }
  .report-charts article { height: 33vw; padding: 0 1.5vw 1vw; border-radius: 6px; }
  .report-charts h2 { height: 4.5vw; font-size: 16px; }
  .report-charts :deep(.echart-root) { height: 27.0625vw; }
  .report-charts article:nth-child(2) :deep(.echart-root canvas) { transform: scaleX(.91); transform-origin: 28% 47.25%; }
  .report-table { margin: 0 1.25vw 1.25vw; }
}
</style>
