<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { Edit, Plus, Refresh, Search, View } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { catalogApi } from '@/api/catalog'
import ProductThumbnail from '@/components/catalog/ProductThumbnail.vue'
import CatalogEditorDrawer from '@/components/catalog/CatalogEditorDrawer.vue'
import StatusTag from '@/components/common/StatusTag.vue'
import { useAuthStore } from '@/stores/auth'
import type { CatalogItem, CatalogPayload, CatalogQuery, ItemType } from '@/types/catalog'

const auth = useAuthStore()
const query = reactive<CatalogQuery>({ page: 1, pageSize: 10, itemType: '', sku: '', productName: '', seriesName: '', status: '' })
const rows = ref<CatalogItem[]>([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const error = ref('')
const drawerOpen = ref(false)
const drawerMode = ref<'create' | 'edit' | 'view'>('create')
const current = ref<CatalogItem | null>(null)
const canCreate = computed(() => auth.hasPermission('inventory:item:create'))
const canUpdate = computed(() => auth.hasPermission('inventory:item:update'))
const typeLabels: Record<ItemType, string> = { FINISHED_GOOD: '成品', RAW_MATERIAL: '原材料', COMPONENT: '零部件', CONSUMABLE: '辅料与耗材', PACKAGING: '包装材料', OTHER_MATERIAL: '其他物料' }

const load = async () => {
  loading.value = true; error.value = ''
  try { const result = await catalogApi.list({ ...query }); rows.value = result.records; total.value = result.total }
  catch (exception) { error.value = exception instanceof Error ? exception.message : '产品目录加载失败' }
  finally { loading.value = false }
}
const reset = () => { Object.assign(query, { page: 1, pageSize: 10, itemType: '', sku: '', productName: '', seriesName: '', status: '' }); load() }
const open = (mode: 'create' | 'edit' | 'view', row: CatalogItem | null = null) => { drawerMode.value = mode; current.value = row; drawerOpen.value = true }
const save = async (payload: CatalogPayload) => {
  saving.value = true
  try {
    if (drawerMode.value === 'create') await catalogApi.create(payload)
    else if (current.value) await catalogApi.update(current.value.id, payload)
    ElMessage.success(drawerMode.value === 'create' ? '新增成功' : '保存成功')
    drawerOpen.value = false; await load()
  } catch (exception) { ElMessage.error(exception instanceof Error ? exception.message : '保存失败') }
  finally { saving.value = false }
}
onMounted(load)
</script>

<template>
  <section class="catalog-page">
    <header class="page-heading"><div><h1>产品与物料</h1><p>统一维护成品、原材料、零部件、辅料与包装材料。</p></div><el-button v-if="canCreate" type="primary" :icon="Plus" @click="open('create')">新增产品/物料</el-button></header>
    <div class="filter-bar">
      <el-select v-model="query.itemType" clearable placeholder="物品类型"><el-option v-for="type in (['FINISHED_GOOD','RAW_MATERIAL','COMPONENT','CONSUMABLE','PACKAGING','OTHER_MATERIAL'] as ItemType[])" :key="type" :label="typeLabels[type]" :value="type" /></el-select>
      <el-input v-model="query.sku" clearable placeholder="SKU" />
      <el-input v-model="query.productName" clearable placeholder="名称" />
      <el-input v-model="query.seriesName" clearable placeholder="产品系列" />
      <el-select v-model="query.status" clearable placeholder="状态"><el-option label="正常" value="ACTIVE" /><el-option label="停用" value="DISABLED" /></el-select>
      <div class="filter-actions"><el-button type="primary" :icon="Search" @click="query.page = 1; load()">查询</el-button><el-button :icon="Refresh" @click="reset">重置</el-button></div>
    </div>
    <div class="table-region">
      <el-alert v-if="error" :title="error" type="error" :closable="false" show-icon><el-button size="small" @click="load">重新加载</el-button></el-alert>
      <el-table v-else v-loading="loading" :data="rows" height="calc(100vh - 300px)" table-layout="fixed" stripe>
        <el-table-column label="图片" width="72"><template #default="{ row }"><ProductThumbnail :src="row.imageUrl" :alt="row.productName" /></template></el-table-column>
        <el-table-column prop="sku" label="SKU" min-width="130" show-overflow-tooltip />
        <el-table-column prop="productName" label="名称" min-width="150" show-overflow-tooltip />
        <el-table-column label="类型" width="120"><template #default="{ row }">{{ typeLabels[row.itemType as ItemType] }}</template></el-table-column>
        <el-table-column prop="modelCode" label="型号" min-width="110" show-overflow-tooltip />
        <el-table-column prop="seriesName" label="系列" min-width="110" show-overflow-tooltip />
        <el-table-column prop="specification" label="规格" min-width="150" show-overflow-tooltip />
        <el-table-column prop="quantity" label="库存数量" width="96" align="right" />
        <el-table-column prop="availableQuantity" label="可用库存" width="96" align="right" />
        <el-table-column label="状态" width="96"><template #default="{ row }"><StatusTag :status="row.status" module="inventory" /></template></el-table-column>
        <el-table-column label="操作" width="150" fixed="right" align="right"><template #default="{ row }"><el-button link type="primary" :icon="View" @click="open('view', row)">查看</el-button><el-button v-if="canUpdate" link type="primary" :icon="Edit" @click="open('edit', row)">编辑</el-button></template></el-table-column>
      </el-table>
      <div class="pagination"><span>共 {{ total }} 条</span><el-pagination v-model:current-page="query.page" v-model:page-size="query.pageSize" layout="prev, pager, next" :total="total" @current-change="load" /></div>
    </div>
    <CatalogEditorDrawer v-model="drawerOpen" :mode="drawerMode" :record="current" :saving="saving" @submit="save" />
  </section>
</template>

<style scoped>
.catalog-page { min-height: calc(100vh - 104px); background: #fff; border: 1px solid var(--erp-border); border-radius: 8px; overflow: hidden; }
.page-heading { min-height: 76px; display: flex; align-items: center; justify-content: space-between; gap: 20px; padding: 14px 24px; border-bottom: 1px solid var(--erp-border); }
.page-heading h1 { margin: 0; color: var(--erp-text); font-size: 18px; font-weight: 600; }
.page-heading p { margin: 6px 0 0; color: var(--erp-secondary); font-size: 12px; }
.filter-bar { display: grid; grid-template-columns: repeat(5, minmax(120px, 180px)) 1fr; gap: 12px; align-items: center; padding: 16px 24px; border-bottom: 1px solid var(--erp-border); }
.filter-actions { display: flex; justify-content: flex-end; gap: 8px; }
.filter-actions .el-button { margin: 0; }
.table-region { padding: 16px 24px 0; overflow-x: auto; }
.pagination { min-height: 56px; display: flex; align-items: center; justify-content: center; gap: 14px; color: var(--erp-secondary); font-size: 12px; }
@media (max-width: 900px) { .catalog-page { min-height: calc(100vh - 80px); } .page-heading { align-items: flex-start; padding: 14px 12px; } .page-heading p { display: none; } .filter-bar { grid-template-columns: 1fr 1fr; padding: 12px; } .filter-actions { grid-column: 1 / -1; } .filter-actions .el-button { flex: 1; } .table-region { padding: 10px 8px 0; } }
</style>
