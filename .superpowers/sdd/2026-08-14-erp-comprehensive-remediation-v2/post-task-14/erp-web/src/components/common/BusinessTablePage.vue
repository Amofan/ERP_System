<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { Download, MoreFilled, Plus, Search, Refresh } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { BusinessPageConfig, BusinessRecord, FieldConfig, RowAction } from '@/types/common'
import { apiAdapter } from '@/api/adapter'
import { wasRequestErrorNotified } from '@/utils/request'
import { downloadBlob, downloadCsv, formatMoney, formatNumber } from '@/utils/format'
import { hasAllowedPrecision } from '@/utils/validation'
import { useAuthStore } from '@/stores/auth'
import StatusTag from './StatusTag.vue'
import EmptyState from './EmptyState.vue'
import RecordDrawer from './RecordDrawer.vue'

const props = defineProps<{ config: BusinessPageConfig; summary?: { label: string; value: number; tone?: string; format?: string }[] }>()
const auth = useAuthStore()
const query = reactive<Record<string, unknown>>({ page: 1, pageSize: 10 })
const rows = ref<BusinessRecord[]>([])
const total = ref(0)
const loading = ref(false)
const exporting = ref(false)
const error = ref('')
const drawerOpen = ref(false)
const drawerMode = ref<'create' | 'edit' | 'view'>('create')
const currentRecord = ref<BusinessRecord | null>(null)
const saving = ref(false)
const actionBusy = reactive<Record<string, boolean>>({})
const isMobile = ref(false)
const actionDialog = reactive({ open: false, title: '', action: '', row: null as BusinessRecord | null, value: 1, field: 'quantity', label: '数量' })
const actionKey = (action: string, recordId: number) => `${action}:${recordId}`
const isActionBusy = (row: BusinessRecord, action: string) => Boolean(actionBusy[actionKey(action, row.id)])
const actionSubmitting = computed(() => Boolean(actionDialog.row && isActionBusy(actionDialog.row, actionDialog.action)))
const isRowActionBusy = (row: BusinessRecord) => [...defaultActions(row), ...visibleActions(row)].some((action) => !['view', 'edit'].includes(action.key) && isActionBusy(row, action.key))
const tableHeight = computed(() => {
  if (isMobile.value) return 'min(550px, calc(100vh - 248px))'
  if (['inventory', 'production'].includes(props.config.module)) return '31.5vw'
  if (props.config.module === 'receivables') return '31.9375vw'
  if (props.config.module === 'suppliers') return '35vw'
  return 'min(550px, calc(100vh - 248px))'
})
const visibleSearchFields = computed(() => props.config.module === 'suppliers' && !isMobile.value
  ? props.config.searchFields.filter((field) => field.key !== 'supplierCode')
  : props.config.searchFields)

const allowsRow = (rule: BusinessPageConfig['canEdit'] | BusinessPageConfig['canDelete'], row: BusinessRecord) => rule !== false && (typeof rule !== 'function' || rule(row))
const defaultActions = (row: BusinessRecord): RowAction[] => [
  { key: 'view', label: '查看', type: 'primary' },
  ...(!allowsRow(props.config.canEdit, row) || (props.config.updatePermission && !auth.hasPermission(props.config.updatePermission)) ? [] : [{ key: 'edit', label: '编辑', type: 'primary' as const }]),
  ...(!allowsRow(props.config.canDelete, row) || (props.config.deletePermission && !auth.hasPermission(props.config.deletePermission)) ? [] : [{ key: 'delete', label: '删除', type: 'danger' as const }]),
]
const visibleActions = (row: BusinessRecord) => (props.config.rowActions ?? []).filter((action) => (!action.visible || action.visible(row)) && (!action.permission || auth.hasPermission(action.permission)))
const mobileActions = (row: BusinessRecord) => [...defaultActions(row).filter((action) => action.key !== 'view'), ...visibleActions(row)]
const canCreate = computed(() => props.config.canCreate !== false && (!props.config.createPermission || auth.hasPermission(props.config.createPermission)))
const canExport = computed(() => props.config.canExport !== false && (!props.config.exportPermission || auth.hasPermission(props.config.exportPermission)))
const actionMaximum = computed(() => {
  if (actionDialog.field === 'amount') return Number(actionDialog.row?.outstandingAmount)
  if (actionDialog.action === 'stock-out') return Number(actionDialog.row?.availableQuantity)
  return undefined
})

const load = async () => {
  loading.value = true; error.value = ''
  try {
    const result = await apiAdapter.list(props.config.module, query as never)
    rows.value = result.records; total.value = result.total
  } catch (e) { error.value = e instanceof Error ? e.message : '数据加载失败' }
  finally { loading.value = false }
}
const reset = () => {
  Object.keys(query).forEach((key) => { if (!['page', 'pageSize'].includes(key)) delete query[key] })
  query.page = 1; load()
}
const exportRows = async () => {
  if (exporting.value) return
  exporting.value = true
  try {
    const result = await apiAdapter.export(props.config.module, query as never)
    if (apiAdapter.isMock) downloadCsv(`${props.config.title}-mock`, result as BusinessRecord[])
    else downloadBlob(`${props.config.title}.xlsx`, result as Blob)
  } catch (exception) {
    if (!wasRequestErrorNotified(exception)) ElMessage.error(exception instanceof Error ? exception.message : '导出失败')
  }
  finally { exporting.value = false }
}
const openDrawer = async (mode: 'create' | 'edit' | 'view', row: BusinessRecord | null = null) => {
  drawerMode.value = mode
  currentRecord.value = row
  drawerOpen.value = true
  if (row && mode !== 'create') {
    try { currentRecord.value = await apiAdapter.get(props.config.module, row.id) }
    catch (exception) { drawerOpen.value = false; ElMessage.error(exception instanceof Error ? exception.message : '详情加载失败') }
  }
}
const save = async (payload: Record<string, unknown>) => {
  if (saving.value) return
  saving.value = true
  try {
    if (drawerMode.value === 'create') await apiAdapter.create(props.config.module, payload)
    else if (currentRecord.value) await apiAdapter.update(props.config.module, currentRecord.value.id, payload)
    ElMessage.success(drawerMode.value === 'create' ? '新增成功' : '保存成功')
    drawerOpen.value = false; await load()
  } catch (e) { ElMessage.error(e instanceof Error ? e.message : '保存失败') }
  finally { saving.value = false }
}
const remove = async (row: BusinessRecord) => {
  const key = actionKey('delete', row.id)
  if (actionBusy[key]) return
  actionBusy[key] = true
  try {
    await ElMessageBox.confirm('确定删除该记录吗？删除后无法恢复。', '操作确认', { type: 'warning', confirmButtonText: '确定删除', cancelButtonText: '取消' })
    await apiAdapter.remove(props.config.module, row.id); ElMessage.success('删除成功'); await load()
  } finally { delete actionBusy[key] }
}
const basicAction = async (row: BusinessRecord, action: RowAction) => {
  const key = actionKey(action.key, row.id)
  if (actionBusy[key]) return
  actionBusy[key] = true
  try {
    const title = `确定${action.label}该记录吗？`
    await ElMessageBox.confirm(title, '操作确认', { type: 'warning' })
    await apiAdapter.action(props.config.module, row.id, action.key); ElMessage.success(`${action.label}成功`); await load()
  } finally { delete actionBusy[key] }
}
const handleAction = async (row: BusinessRecord, action: RowAction) => {
  if (isActionBusy(row, action.key)) return
  try {
    if (action.key === 'view') return openDrawer('view', row)
    if (action.key === 'edit') return openDrawer('edit', row)
    if (action.key === 'delete') return await remove(row)
    if (['stock-in', 'stock-out', 'receive'].includes(action.key) && ['inventory', 'receivables'].includes(props.config.module)) {
      const isReceive = props.config.module === 'receivables'
      Object.assign(actionDialog, { open: true, title: action.label, action: action.key, row, value: isReceive ? Math.min(1, Number(row.outstandingAmount)) : 1, field: isReceive ? 'amount' : 'quantity', label: isReceive ? '收款金额' : '数量' })
      return
    }
    await basicAction(row, action)
  } catch (e) { if (e !== 'cancel' && e !== 'close') ElMessage.error(e instanceof Error ? e.message : '操作失败') }
}
const submitAction = async () => {
  if (actionSubmitting.value || !actionDialog.row) return
  const isAmount = actionDialog.field === 'amount'
  const maximum = actionMaximum.value
  if (!Number.isFinite(actionDialog.value) || actionDialog.value < (isAmount ? 0.01 : 1) || (isAmount && !hasAllowedPrecision(actionDialog.value, 2)) || (!isAmount && !Number.isInteger(actionDialog.value)) || (maximum !== undefined && (!Number.isFinite(maximum) || actionDialog.value > maximum))) return ElMessage.warning(`请输入有效${actionDialog.label}`)
  const key = actionKey(actionDialog.action, actionDialog.row.id)
  actionBusy[key] = true
  try {
    await apiAdapter.action(props.config.module, actionDialog.row.id, actionDialog.action, { [actionDialog.field]: actionDialog.value })
    ElMessage.success(`${actionDialog.title}成功`); actionDialog.open = false; await load()
  } catch (e) { ElMessage.error(e instanceof Error ? e.message : '操作失败') }
  finally { delete actionBusy[key] }
}
const renderValue = (row: BusinessRecord, key: string, format?: string) => {
  const value = row[key]
  if (format === 'money') return formatMoney(value)
  if (format === 'number') return formatNumber(value)
  return String(value ?? '-')
}
const searchFieldWidth = (field: FieldConfig) => field.type === 'dateRange' ? '240px' : '150px'
const compactPrototypeActions = computed(() => ['customers', 'suppliers', 'users'].includes(props.config.module))
const isWide = ref(false)
const syncViewport = () => {
  isMobile.value = window.matchMedia('(max-width: 900px)').matches
  isWide.value = window.matchMedia('(min-width: 1800px)').matches
}
onMounted(() => { syncViewport(); window.addEventListener('resize', syncViewport); load() })
onBeforeUnmount(() => window.removeEventListener('resize', syncViewport))
</script>

<template>
  <section class="business-page" :data-module="config.module">
    <h1 class="sr-only">{{ config.title }}</h1>
    <div v-if="summary?.length" class="summary-grid">
      <div v-for="item in summary" :key="item.label" class="summary-item"><span>{{ item.label }}</span><strong :style="{ color: item.tone }">{{ item.format === 'money' ? formatMoney(item.value) : formatNumber(item.value) }}</strong></div>
    </div>
    <div class="search-toolbar">
      <el-form :model="query" inline label-position="left" @submit.prevent="query.page = 1; load()">
        <el-form-item v-for="field in visibleSearchFields" :key="field.key" :label="field.label + '：'">
          <el-select v-if="field.type === 'select'" v-model="query[field.key]" clearable :placeholder="field.placeholder ?? '全部'" :style="{ width: searchFieldWidth(field) }">
            <el-option v-for="option in field.options" :key="option.value" :label="option.label" :value="option.value" />
          </el-select>
          <el-date-picker v-else-if="field.type === 'dateRange'" v-model="query[field.key]" type="daterange" value-format="YYYY-MM-DD" start-placeholder="开始日期" end-placeholder="结束日期" :style="{ width: searchFieldWidth(field) }" />
          <el-input v-else v-model="query[field.key] as string" clearable :placeholder="field.placeholder ?? `请输入${field.label}`" :style="{ width: searchFieldWidth(field) }" />
        </el-form-item>
        <el-form-item class="toolbar-buttons">
          <el-button type="primary" :icon="Search" @click="query.page = 1; load()">查询</el-button>
          <el-button :icon="Refresh" @click="reset">重置</el-button>
          <el-button v-if="canCreate" class="create-button" type="primary" plain :icon="Plus" @click="openDrawer('create')">新增</el-button>
          <el-button v-if="canExport && (config.module !== 'suppliers' || isMobile)" :icon="Download" :loading="exporting" :disabled="exporting" @click="exportRows">导出</el-button>
          <el-popover v-if="config.module === 'suppliers' && !isMobile" placement="bottom-start" :width="280" trigger="click">
            <div class="supplier-advanced-tools">
              <label for="supplier-code-filter">供应商编码</label>
              <el-input id="supplier-code-filter" v-model="query.supplierCode as string" clearable placeholder="请输入供应商编码" @keyup.enter="query.page = 1; load()" />
              <el-button :icon="Download" :loading="exporting" :disabled="exporting" @click="exportRows">导出当前结果</el-button>
            </div>
            <template #reference><el-button :icon="MoreFilled" aria-label="更多供应商工具" title="更多供应商工具" /></template>
          </el-popover>
        </el-form-item>
      </el-form>
    </div>
    <div class="table-region">
      <el-alert v-if="error" :title="error" type="error" show-icon :closable="false"><el-button size="small" @click="load">重新加载</el-button></el-alert>
      <el-table v-else v-loading="loading" :data="rows" :height="tableHeight" table-layout="fixed" stripe>
        <el-table-column v-for="column in config.columns" :key="column.key" :label="column.label" :prop="column.key" :width="column.width" :min-width="column.minWidth" :align="column.align ?? 'left'" show-overflow-tooltip>
          <template #default="{ row }"><StatusTag v-if="column.format === 'status'" :status="row[column.key]" /><span v-else class="cell-value">{{ renderValue(row, column.key, column.format) }}</span></template>
        </el-table-column>
        <el-table-column label="操作" :width="isMobile ? 118 : compactPrototypeActions ? isWide ? 228 : 190 : 210" :align="compactPrototypeActions && !isMobile ? 'left' : 'right'" fixed="right">
          <template #default="{ row }">
            <template v-if="isMobile">
              <el-button link type="primary" class="action-link" @click="handleAction(row, defaultActions(row)[0])">查看</el-button>
              <el-dropdown v-if="mobileActions(row).length" trigger="click" @command="(key: string) => handleAction(row, mobileActions(row).find((item) => item.key === key)!)">
                <el-button link type="primary" :loading="isRowActionBusy(row)" :disabled="isRowActionBusy(row)">更多</el-button>
                <template #dropdown><el-dropdown-menu><el-dropdown-item v-for="action in mobileActions(row)" :key="action.key" :command="action.key" :disabled="isActionBusy(row, action.key)">{{ action.label }}</el-dropdown-item></el-dropdown-menu></template>
              </el-dropdown>
            </template>
            <template v-else>
              <el-button v-for="action in defaultActions(row)" :key="action.key" link :type="action.type" class="action-link" :loading="isActionBusy(row, action.key)" :disabled="isActionBusy(row, action.key)" @click="handleAction(row, action)">{{ action.label }}</el-button>
              <el-dropdown v-if="visibleActions(row).length" trigger="click" @command="(key: string) => handleAction(row, visibleActions(row).find((item) => item.key === key)!)">
                <el-button link type="primary" :loading="isRowActionBusy(row)" :disabled="isRowActionBusy(row)">更多</el-button>
                <template #dropdown><el-dropdown-menu><el-dropdown-item v-for="action in visibleActions(row)" :key="action.key" :command="action.key" :disabled="isActionBusy(row, action.key)">{{ action.label }}</el-dropdown-item></el-dropdown-menu></template>
              </el-dropdown>
            </template>
          </template>
        </el-table-column>
        <template #empty><EmptyState /></template>
      </el-table>
      <div class="pagination-bar"><span>共 {{ total }} 条</span><el-pagination v-model:current-page="query.page as number" v-model:page-size="query.pageSize as number" :layout="isMobile ? 'prev, pager, next' : 'prev, pager, next, jumper'" :total="total" @current-change="load" /></div>
    </div>
    <RecordDrawer v-model="drawerOpen" :title="config.title" :mode="drawerMode" :fields="config.formFields" :record="currentRecord" :saving="saving" :order-items="config.module === 'sales'" @submit="save" />
    <el-dialog v-model="actionDialog.open" :title="actionDialog.title" width="420px">
      <el-form label-position="top"><el-form-item :label="actionDialog.label"><el-input-number v-model="actionDialog.value" :min="actionDialog.field === 'amount' ? 0.01 : 1" :max="actionMaximum" :precision="actionDialog.field === 'amount' ? 2 : 0" :step="actionDialog.field === 'amount' ? 0.01 : 1" style="width: 100%" /></el-form-item></el-form>
      <template #footer><el-button :disabled="actionSubmitting" @click="actionDialog.open = false">取消</el-button><el-button type="primary" :loading="actionSubmitting" :disabled="actionSubmitting" @click="submitAction">确认</el-button></template>
    </el-dialog>
  </section>
</template>

<style scoped>
.business-page { min-height: calc(100vh - 104px); background: #fff; border: 1px solid var(--erp-border); border-radius: 8px; overflow: hidden; }
.sr-only { position: absolute; width: 1px; height: 1px; padding: 0; margin: -1px; overflow: hidden; clip: rect(0,0,0,0); white-space: nowrap; border: 0; }
.summary-grid { display: grid; grid-template-columns: repeat(4, 1fr); border-bottom: 1px solid var(--erp-border); }
.summary-item { min-height: 104px; display: flex; flex-direction: column; justify-content: center; gap: 10px; padding: 0 24px; border-right: 1px solid var(--erp-border); }
.summary-item:last-child { border-right: 0; } .summary-item span { color: var(--erp-secondary); font-size: 13px; } .summary-item strong { color: #101828; font-size: 24px; font-weight: 600; }
.search-toolbar { padding: 18px 18px 4px; border-bottom: 1px solid #eef1f5; }
.search-toolbar :deep(.el-form-item) { margin-right: 18px; margin-bottom: 14px; }
.search-toolbar :deep(.el-form-item__label) { color: #475467; font-size: 13px; }
.toolbar-buttons { margin-left: 0; }
.table-region { padding: 14px 18px 0; }
.action-link { margin-right: 10px; font-size: 12px; }
.pagination-bar { height: 58px; display: flex; align-items: center; justify-content: center; gap: 12px; color: var(--erp-secondary); font-size: 12px; }
@media (max-width: 900px) {
  .business-page { min-height: calc(100vh - 80px); overflow: visible; } .search-toolbar { padding: 14px 12px 2px; } .search-toolbar :deep(.el-form) { display: grid; grid-template-columns: 1fr; } .search-toolbar :deep(.el-form-item) { margin-right: 0; } .search-toolbar :deep(.el-form-item__content > *) { width: 100% !important; } .toolbar-buttons :deep(.el-form-item__content) { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; } .toolbar-buttons :deep(.el-button) { margin: 0; } .table-region { padding: 10px 8px 0; overflow-x: auto; } .table-region :deep(.el-table colgroup col:nth-child(1)) { width: 128px !important; } .table-region :deep(.el-table colgroup col:nth-child(2)) { width: 102px !important; } .table-region :deep(.el-table__cell:nth-child(2) .cell-value) { display: block; width: 64px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; } .table-region :deep(.el-table-fixed-column--right) { box-shadow: -8px 0 12px rgb(16 24 40 / 5%); } .summary-grid { grid-template-columns: 1fr 1fr; } .summary-item { min-height: 84px; padding: 0 14px; border-bottom: 1px solid var(--erp-border); } .summary-item strong { font-size: 19px; }
  .pagination-bar { height: auto; min-height: 58px; justify-content: space-between; gap: 4px; } .pagination-bar > span { white-space: nowrap; }
}
@media (min-width: 901px) {
  .summary-grid { display: var(--erp-business-summary-display, grid); }
  .search-toolbar { padding: var(--erp-business-search-padding, 18px 4px 4px); }
  .search-toolbar :deep(.el-form) { transform: translate(var(--erp-business-form-offset-x, 0), var(--erp-business-form-offset-y, 0)); }
  .search-toolbar :deep(.el-form-item) { margin-right: var(--erp-business-form-margin-right, 24px); margin-bottom: var(--erp-business-form-margin-bottom, 28px); }
  .search-toolbar :deep(.el-form-item__label) { font-size: var(--erp-business-label-font-size, 13px); }
  .search-toolbar :deep(.el-input__wrapper), .search-toolbar :deep(.el-select__wrapper) { min-height: var(--erp-business-control-height, 50px); }
  .search-toolbar :deep(.el-button) { min-height: var(--erp-business-control-height, 50px); padding: 0 var(--erp-business-button-padding, 24px); font-size: var(--erp-business-button-font-size, 15px); }
  .table-region { padding: var(--erp-business-table-padding, 14px 3px 0); }
  .table-region :deep(.el-table th.el-table__cell) { height: var(--erp-business-table-head-height, 60px); font-size: var(--erp-business-table-head-font-size, inherit); }
  .table-region :deep(.el-table td.el-table__cell) { height: var(--erp-business-table-row-height, 68px); font-size: var(--erp-business-table-row-font-size, inherit); }
  .pagination-bar { height: var(--erp-business-pagination-height, 66px); font-size: var(--erp-business-pagination-font-size, 12px); }
  .business-page[data-module='inventory'] .search-toolbar :deep(.el-input) { width: var(--erp-business-text-filter-width) !important; }
  .business-page[data-module='inventory'] .search-toolbar :deep(.el-select) { width: var(--erp-business-select-filter-width) !important; }
  .business-page[data-module='inventory'] .search-toolbar :deep(.el-form-item__label) { flex: 0 0 var(--erp-business-filter-label-width); width: var(--erp-business-filter-label-width); }
  .business-page[data-module='inventory'] .search-toolbar :deep(.el-form-item:nth-child(3)) { margin-right: var(--erp-business-third-filter-margin-right); }
  .business-page[data-module='inventory'] .search-toolbar :deep(.el-form-item:nth-child(4)) { margin-right: 0; }
  .business-page[data-module='production'] .toolbar-buttons :deep(.el-button) { padding-right: 1vw; padding-left: 1vw; }
  .business-page[data-module='production'] .toolbar-buttons :deep(.el-button:nth-child(3)) { margin-left: 5.6875vw; }
  .business-page[data-module='suppliers'] .search-toolbar :deep(.el-form-item:nth-child(1) .el-form-item__label) { flex: 0 0 7.6875vw; width: 7.6875vw; }
  .business-page[data-module='suppliers'] .search-toolbar :deep(.el-form-item:nth-child(2)) { margin-right: 2.625vw; }
  .business-page[data-module='suppliers'] .search-toolbar :deep(.el-form-item:nth-child(2) .el-form-item__label) { flex: 0 0 8.5vw; width: 8.5vw; }
  .business-page[data-module='suppliers'] .search-toolbar :deep(.el-form-item:nth-child(3) .el-form-item__label) { flex: 0 0 4.875vw; width: 4.875vw; }
  .business-page[data-module='suppliers'] .search-toolbar :deep(.el-form-item:nth-child(-n + 2) .el-input) { width: 13.125vw !important; }
  .business-page[data-module='suppliers'] .search-toolbar :deep(.el-form-item:nth-child(3) .el-select) { width: 11.25vw !important; }
  .business-page[data-module='suppliers'] .toolbar-buttons :deep(.create-button) { margin-left: 7.625vw; }
  .business-page[data-module='suppliers'] .table-region :deep(.el-table__cell:nth-child(1) .cell) { transform: translateX(.5vw); }
  .business-page[data-module='suppliers'] .table-region :deep(.el-table__cell:nth-child(2) .cell) { transform: translateX(1.125vw); }
  .business-page[data-module='suppliers'] .table-region :deep(.el-table__cell:nth-child(3) .cell) { transform: translateX(.5vw); }
  .business-page[data-module='suppliers'] .table-region :deep(.el-table__cell:nth-child(4) .cell) { transform: translateX(2vw); }
  .business-page[data-module='suppliers'] .table-region :deep(.el-table__cell:nth-child(5) .cell) { transform: translateX(1.5625vw); }
  .business-page[data-module='suppliers'] .table-region :deep(.el-table__cell:nth-child(6) .cell) { transform: translateX(.8125vw); }
  .business-page[data-module='suppliers'] .table-region :deep(.el-table__cell:nth-child(7) .cell) { transform: translateX(-.6875vw); }
  .business-page[data-module='receivables'] .toolbar-buttons { display: flex; width: 100%; margin-right: 0; }
}
.supplier-advanced-tools { display: grid; gap: 10px; }
.supplier-advanced-tools label { color: #475467; font-size: 13px; }
.supplier-advanced-tools .el-button { width: 100%; margin: 0; }
@media (min-width: 1800px) {
  .search-toolbar :deep(.el-input__wrapper), .search-toolbar :deep(.el-select__wrapper) { min-height: var(--erp-business-control-height-wide, 60px); }
  .search-toolbar :deep(.el-button) { min-height: var(--erp-business-control-height-wide, 60px); padding-right: var(--erp-business-button-padding-wide, 24px); padding-left: var(--erp-business-button-padding-wide, 24px); font-size: var(--erp-business-button-font-size-wide, 18px); }
  .search-toolbar :deep(.el-form-item__label) { font-size: var(--erp-business-label-font-size-wide, 17px); }
  .table-region :deep(.el-table th.el-table__cell) { height: var(--erp-business-table-head-height-wide, 72px); font-size: var(--erp-business-table-head-font-size-wide, 17px); }
  .table-region :deep(.el-table td.el-table__cell) { height: var(--erp-business-table-row-height-wide, 81px); font-size: var(--erp-business-table-row-font-size-wide, 16px); }
  .pagination-bar { height: var(--erp-business-pagination-height-wide, 78px); font-size: var(--erp-business-pagination-font-size-wide, 15px); }
  .business-page[data-module='receivables'] .toolbar-buttons { margin-bottom: 44px; transform: translateY(14px); }
}
</style>
