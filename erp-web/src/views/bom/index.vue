<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { Edit, Plus, Refresh, Search, View } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { bomApi } from '@/api/bom'
import { loadLookup } from '@/api/lookups'
import BomEditorDrawer from '@/components/bom/BomEditorDrawer.vue'
import { useAuthStore } from '@/stores/auth'
import type { OptionItem } from '@/types/common'
import type { BomQuery, ProductBom, ProductBomPayload } from '@/types/catalog'

const auth = useAuthStore()
const query = reactive<BomQuery>({ page: 1, pageSize: 10, status: '' })
const dateRange = ref<[string, string] | null>(null)
const products = ref<OptionItem[]>([])
const rows = ref<ProductBom[]>([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const busy = reactive<Record<number, boolean>>({})
const drawerOpen = ref(false)
const drawerMode = ref<'create' | 'edit' | 'view'>('create')
const current = ref<ProductBom | null>(null)
const versions = ref<ProductBom[]>([])
const versionsLoading = ref(false)
const versionsError = ref('')
const canCreate = computed(() => auth.hasPermission('bom:create'))

const load = async () => { loading.value = true; try { const range = dateRange.value; const result = await bomApi.list({ ...query, startDate: range?.[0], endDate: range?.[1] }); rows.value = result.records; total.value = result.total } catch (e) { ElMessage.error(e instanceof Error ? e.message : 'BOM 加载失败') } finally { loading.value = false } }
const reset = () => { Object.assign(query, { page: 1, pageSize: 10, status: '', finishedItemId: undefined }); dateRange.value = null; load() }
const loadVersions = async (finishedItemId: number) => {
  versionsLoading.value = true
  versionsError.value = ''
  try {
    const collected: ProductBom[] = []
    let page = 1
    let total = 0
    do {
      const result = await bomApi.list({ page, pageSize: 100, finishedItemId })
      collected.push(...result.records)
      total = result.total
      page += 1
    } while (collected.length < total)
    versions.value = collected
  } catch (error) {
    versions.value = []
    versionsError.value = error instanceof Error ? error.message : '版本历史加载失败'
  } finally {
    versionsLoading.value = false
  }
}
const open = async (mode: 'create' | 'edit' | 'view', row: ProductBom | null = null) => {
  drawerMode.value = mode
  versions.value = []
  versionsError.value = ''
  current.value = row && mode !== 'create' ? await bomApi.get(row.id) : null
  drawerOpen.value = true
  if (current.value) await loadVersions(current.value.finishedItemId)
}
const retryVersions = () => { if (current.value) void loadVersions(current.value.finishedItemId) }
const save = async (payload: ProductBomPayload) => { saving.value = true; try { if (drawerMode.value === 'create') await bomApi.create(payload); else if (current.value) await bomApi.update(current.value.id, payload); ElMessage.success('BOM 草稿已保存'); drawerOpen.value = false; await load() } catch (e) { ElMessage.error(e instanceof Error ? e.message : '保存失败') } finally { saving.value = false } }
const transition = async (row: ProductBom, action: 'activate' | 'archive') => {
  if (busy[row.id]) return
  const label = action === 'activate' ? '启用' : '归档'
  try {
    await ElMessageBox.confirm(action === 'activate' ? `将启用 ${row.finishedItemName} ${row.versionNo}，共 ${row.itemCount} 项物料；同成品旧有效版本会自动归档。` : `确定归档 ${row.versionNo} 吗？`, `${label} BOM`, { type: 'warning' })
    busy[row.id] = true
    if (action === 'activate') await bomApi.activate(row.id); else await bomApi.archive(row.id)
    ElMessage.success(`${label}成功`); await load()
  } catch (e) { if (e !== 'cancel' && e !== 'close') ElMessage.error(e instanceof Error ? e.message : `${label}失败`) }
  finally { delete busy[row.id] }
}
onMounted(async () => { products.value = await loadLookup('finished-products').catch(() => []); await load() })
</script>

<template>
  <section class="bom-page">
    <header class="page-heading"><div><h1>BOM管理</h1><p>维护成品的物料组成、版本状态与生效日期。</p></div><el-button v-if="canCreate" type="primary" :icon="Plus" @click="open('create')">新建 BOM</el-button></header>
    <div class="filter-bar"><el-select v-model="query.finishedItemId" clearable filterable placeholder="成品"><el-option v-for="item in products" :key="item.value" :label="item.label" :value="Number(item.value)" /></el-select><el-select v-model="query.status" clearable placeholder="状态"><el-option label="草稿" value="DRAFT" /><el-option label="已启用" value="ACTIVE" /><el-option label="已归档" value="ARCHIVED" /></el-select><el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" start-placeholder="生效开始" end-placeholder="生效结束" /><div class="filter-actions"><el-button type="primary" :icon="Search" @click="query.page = 1; load()">查询</el-button><el-button :icon="Refresh" @click="reset">重置</el-button></div></div>
    <div class="table-region"><el-table v-loading="loading" :data="rows" height="calc(100vh - 300px)" table-layout="fixed" stripe><el-table-column prop="finishedItemName" label="成品" min-width="160" /><el-table-column prop="versionNo" label="版本号" width="100" /><el-table-column prop="status" label="状态" width="100"><template #default="{ row }"><el-tag :type="row.status === 'ACTIVE' ? 'success' : row.status === 'ARCHIVED' ? 'info' : 'warning'">{{ row.status }}</el-tag></template></el-table-column><el-table-column prop="effectiveDate" label="生效日期" width="120" /><el-table-column prop="itemCount" label="物料项数" width="100" align="right" /><el-table-column prop="updatedAt" label="更新时间" min-width="150" /><el-table-column label="操作" width="240" fixed="right" align="right"><template #default="{ row }"><el-button link type="primary" :icon="View" @click="open('view', row)">查看</el-button><el-button v-if="row.status === 'DRAFT' && auth.hasPermission('bom:update')" link type="primary" :icon="Edit" @click="open('edit', row)">编辑</el-button><el-button v-if="row.status === 'DRAFT' && auth.hasPermission('bom:activate')" link type="success" :loading="busy[row.id]" :disabled="busy[row.id]" @click="transition(row, 'activate')">启用</el-button><el-button v-if="row.status === 'ACTIVE' && auth.hasPermission('bom:archive')" link type="warning" :loading="busy[row.id]" :disabled="busy[row.id]" @click="transition(row, 'archive')">归档</el-button></template></el-table-column></el-table><div class="pagination"><span>共 {{ total }} 条</span><el-pagination v-model:current-page="query.page" v-model:page-size="query.pageSize" layout="prev, pager, next" :total="total" @current-change="load" /></div></div>
    <BomEditorDrawer v-model="drawerOpen" :mode="drawerMode" :record="current" :versions="versions" :versions-loading="versionsLoading" :versions-error="versionsError" :saving="saving" @retry-versions="retryVersions" @submit="save" />
  </section>
</template>

<style scoped>
.bom-page { min-height: calc(100vh - 104px); background: #fff; border: 1px solid var(--erp-border); border-radius: 8px; overflow: hidden; }.page-heading { min-height: 76px; display: flex; align-items: center; justify-content: space-between; gap: 20px; padding: 14px 24px; border-bottom: 1px solid var(--erp-border); }.page-heading h1 { margin: 0; font-size: 18px; }.page-heading p { margin: 6px 0 0; color: var(--erp-secondary); font-size: 12px; }.filter-bar { display: grid; grid-template-columns: 220px 140px minmax(260px, 330px) 1fr; gap: 12px; padding: 16px 24px; border-bottom: 1px solid var(--erp-border); }.filter-actions { display: flex; justify-content: flex-end; gap: 8px; }.filter-actions .el-button { margin: 0; }.table-region { padding: 16px 24px 0; overflow-x: auto; }.pagination { min-height: 56px; display: flex; align-items: center; justify-content: center; gap: 14px; color: var(--erp-secondary); font-size: 12px; }
@media (max-width: 900px) { .bom-page { min-height: calc(100vh - 80px); }.page-heading { padding: 14px 12px; }.page-heading p { display: none; }.filter-bar { grid-template-columns: 1fr; padding: 12px; }.filter-bar :deep(.el-date-editor) { width: 100%; }.filter-actions .el-button { flex: 1; }.table-region { padding: 10px 8px 0; } }
</style>
