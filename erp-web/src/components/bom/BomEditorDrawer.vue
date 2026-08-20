<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { loadLookup } from '@/api/lookups'
import BomMaterialTable from './BomMaterialTable.vue'
import BomVersionHistory from './BomVersionHistory.vue'
import type { OptionItem } from '@/types/common'
import type { FurnitureBom, FurnitureBomItem, FurnitureBomPayload } from '@/types/catalog'

const props = withDefaults(defineProps<{ modelValue: boolean; mode: 'create' | 'edit' | 'view'; record?: FurnitureBom | null; saving?: boolean; versions?: FurnitureBom[] }>(), { record: null, saving: false, versions: () => [] })
const emit = defineEmits<{ 'update:modelValue': [value: boolean]; submit: [payload: FurnitureBomPayload] }>()
const finishedProducts = ref<OptionItem[]>([])
const form = reactive<FurnitureBomPayload>({ finishedItemId: 0, versionNo: '', effectiveDate: '', remark: '', rowVersion: 0, items: [] })
const readonly = computed(() => props.mode === 'view' || Boolean(props.record && props.record.status !== 'DRAFT'))
const title = computed(() => props.mode === 'create' ? '新建 BOM 草稿' : props.mode === 'edit' ? '编辑 BOM 草稿' : 'BOM 详情')
watch(() => [props.modelValue, props.record] as const, ([open, record]) => {
  if (!open) return
  Object.assign(form, { finishedItemId: 0, versionNo: '', effectiveDate: '', remark: '', rowVersion: 0, items: [] }, record ? {
    finishedItemId: record.finishedItemId,
    versionNo: record.versionNo,
    effectiveDate: record.effectiveDate ?? '',
    remark: record.remark ?? '',
    rowVersion: record.rowVersion,
    items: record.items.map((item) => ({ ...item })),
  } : {})
  loadLookup('finished-products').then((items) => { finishedProducts.value = items }).catch(() => { finishedProducts.value = [] })
}, { immediate: true, deep: true })
const save = () => {
  if (!form.finishedItemId || !form.versionNo.trim()) return ElMessage.warning('请选择成品并填写版本号')
  if (!form.items.length) return ElMessage.warning('BOM 至少需要一条物料明细')
  const ids = form.items.map((item) => item.materialItemId)
  if (ids.some((id) => !id) || new Set(ids).size !== ids.length) return ElMessage.warning('请选择物料且不能重复')
  if (form.items.some((item) => item.quantity <= 0 || item.lossRate < 0 || item.lossRate > 100 || !item.unit.trim())) return ElMessage.warning('请检查用量、损耗率和单位')
  emit('submit', { ...form, items: form.items.map((item) => ({ ...item })) })
}
const updateItems = (items: FurnitureBomItem[]) => { form.items = items }
</script>

<template>
  <el-drawer :model-value="modelValue" :title="title" size="min(880px, 96vw)" destroy-on-close @close="emit('update:modelValue', false)">
    <el-alert v-if="readonly && record?.status !== 'DRAFT'" title="启用版本只读" description="ACTIVE 或 ARCHIVED 版本不能修改；请新建版本继续调整。" type="info" :closable="false" show-icon />
    <el-form label-position="top" class="bom-form">
      <div class="header-grid">
        <el-form-item label="成品家具"><el-select v-model="form.finishedItemId" :disabled="readonly" filterable><el-option v-for="item in finishedProducts" :key="item.value" :label="`${item.code} ${item.label}`" :value="Number(item.value)" /></el-select></el-form-item>
        <el-form-item label="版本号"><el-input v-model="form.versionNo" :disabled="readonly" /></el-form-item>
        <el-form-item label="生效日期"><el-date-picker v-model="form.effectiveDate" :disabled="readonly" type="date" value-format="YYYY-MM-DD" /></el-form-item>
        <el-form-item label="备注" class="span-2"><el-input v-model="form.remark" :disabled="readonly" type="textarea" :rows="2" maxlength="500" /></el-form-item>
      </div>
      <BomMaterialTable :model-value="form.items" :readonly="readonly" @update:model-value="updateItems" />
      <p class="summary-note">不同计量单位不直接合并总用量。</p>
      <BomVersionHistory v-if="versions.length" :versions="versions" :current-id="record?.id" />
    </el-form>
    <template #footer><el-button @click="emit('update:modelValue', false)">关闭</el-button><el-button v-if="!readonly" type="primary" :loading="saving" :disabled="saving" @click="save">保存草稿</el-button></template>
  </el-drawer>
</template>

<style scoped>
.bom-form { margin-top: 16px; }.header-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 0 18px; }.header-grid :deep(.el-select), .header-grid :deep(.el-date-editor) { width: 100%; }.span-2 { grid-column: 1 / -1; }.summary-note { color: var(--erp-secondary); font-size: 12px; }
@media (max-width: 640px) { .header-grid { grid-template-columns: 1fr; }.span-2 { grid-column: auto; } }
</style>
