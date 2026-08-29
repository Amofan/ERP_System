<script setup lang="ts">
import { computed, reactive, watch } from 'vue'
import { ElMessage } from 'element-plus'
import type { CatalogItem, CatalogPayload, ItemType } from '@/types/catalog'

const props = withDefaults(defineProps<{
  modelValue: boolean
  mode: 'create' | 'edit' | 'view'
  record?: CatalogItem | null
  saving?: boolean
}>(), { record: null, saving: false })
const emit = defineEmits<{ 'update:modelValue': [value: boolean]; submit: [payload: CatalogPayload] }>()

const defaults = (): CatalogPayload => ({
  sku: '', productName: '', itemType: 'FINISHED_GOOD', category: '', modelCode: '', seriesName: '', material: '', color: '',
  specification: '', unit: '', unitCost: 0, warningThreshold: 0, imageUrl: '', rowVersion: 0,
})
const form = reactive<CatalogPayload>(defaults())
const readonly = computed(() => props.mode === 'view')
const finishedGood = computed(() => form.itemType === 'FINISHED_GOOD')
const title = computed(() => props.mode === 'create' ? '新增产品/物料' : props.mode === 'edit' ? '编辑产品/物料' : '产品与物料详情')
const itemTypes: { value: ItemType; label: string }[] = [
  { value: 'FINISHED_GOOD', label: '成品' }, { value: 'RAW_MATERIAL', label: '原材料' },
  { value: 'COMPONENT', label: '零部件' }, { value: 'CONSUMABLE', label: '辅料与耗材' },
  { value: 'PACKAGING', label: '包装材料' }, { value: 'OTHER_MATERIAL', label: '其他物料' },
]

watch(() => [props.modelValue, props.record] as const, ([open, record]) => {
  if (!open) return
  Object.assign(form, defaults(), record ?? {})
}, { immediate: true, deep: true })

const close = () => emit('update:modelValue', false)
const safeImageUrl = (value: unknown) => {
  const image = String(value ?? '').trim()
  if (!image || /^\/(?!\/)/.test(image)) return true
  try {
    const url = new URL(image)
    return url.protocol === 'https:' && Boolean(url.hostname) && !url.username && !url.password
  } catch {
    return false
  }
}
const save = () => {
  if (!form.sku.trim() || !form.productName.trim() || !form.unit.trim()) return ElMessage.warning('请填写 SKU、名称和单位')
  if (finishedGood.value && (!form.modelCode?.trim() || !form.seriesName?.trim() || !form.specification?.trim())) return ElMessage.warning('成品必须填写型号、系列和规格')
  if (!finishedGood.value && !form.category?.trim()) return ElMessage.warning('生产物料必须填写类别')
  if (Number(form.unitCost ?? 0) < 0 || Number(form.warningThreshold ?? 0) < 0) return ElMessage.warning('成本和预警值不能为负数')
  if (!safeImageUrl(form.imageUrl)) return ElMessage.warning('图片地址只允许项目内相对路径或 HTTPS')
  emit('submit', { ...form })
}
</script>

<template>
  <el-drawer :model-value="modelValue" :title="title" size="min(720px, 96vw)" destroy-on-close @close="close">
    <el-form label-position="top" class="catalog-form">
      <section class="form-section">
        <h3>基础信息</h3>
        <div class="form-grid">
          <el-form-item label="SKU"><el-input v-model="form.sku" :disabled="readonly" maxlength="100" /></el-form-item>
          <el-form-item label="名称"><el-input v-model="form.productName" :disabled="readonly" maxlength="200" /></el-form-item>
          <el-form-item label="物品类型"><el-select v-model="form.itemType" :disabled="readonly"><el-option v-for="item in itemTypes" :key="item.value" :label="item.label" :value="item.value" /></el-select></el-form-item>
          <el-form-item label="类别"><el-input v-model="form.category" :disabled="readonly" /></el-form-item>
          <el-form-item label="计量单位"><el-input v-model="form.unit" :disabled="readonly" /></el-form-item>
          <el-form-item label="单位成本"><el-input-number v-model="form.unitCost" :disabled="readonly" :min="0" :precision="2" controls-position="right" /></el-form-item>
        </div>
      </section>
      <section class="form-section">
        <h3>产品属性</h3>
        <div class="form-grid">
          <el-form-item label="产品型号"><el-input v-model="form.modelCode" :disabled="readonly" /></el-form-item>
          <el-form-item label="产品系列"><el-input v-model="form.seriesName" :disabled="readonly" /></el-form-item>
          <el-form-item label="材质"><el-input v-model="form.material" :disabled="readonly" /></el-form-item>
          <el-form-item label="颜色"><el-input v-model="form.color" :disabled="readonly" /></el-form-item>
          <el-form-item label="规格尺寸" class="span-2"><el-input v-model="form.specification" :disabled="readonly" /></el-form-item>
          <el-form-item label="图片地址" class="span-2"><el-input v-model="form.imageUrl" :disabled="readonly" placeholder="/assets/products/... 或 https://..." /></el-form-item>
        </div>
      </section>
      <section class="form-section">
        <h3>库存策略</h3>
        <div class="form-grid">
          <el-form-item label="库存数量"><el-input :model-value="String(record?.quantity ?? 0)" disabled /></el-form-item>
          <el-form-item label="可用库存"><el-input :model-value="String(record?.availableQuantity ?? 0)" disabled /></el-form-item>
          <el-form-item label="预警阈值"><el-input-number v-model="form.warningThreshold" :disabled="readonly" :min="0" controls-position="right" /></el-form-item>
        </div>
        <p class="stock-note">库存变化需通过入库或出库操作完成。</p>
      </section>
    </el-form>
    <template #footer>
      <el-button @click="close">关闭</el-button>
      <el-button v-if="!readonly" type="primary" :loading="saving" :disabled="saving" @click="save">保存</el-button>
    </template>
  </el-drawer>
</template>

<style scoped>
.catalog-form { padding-right: 4px; }
.form-section { padding: 0 0 20px; margin-bottom: 20px; border-bottom: 1px solid var(--erp-border); }
.form-section:last-child { border-bottom: 0; }
.form-section h3 { margin: 0 0 14px; color: var(--erp-text); font-size: 14px; font-weight: 600; }
.form-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 0 18px; }
.span-2 { grid-column: 1 / -1; }
.form-grid :deep(.el-input-number), .form-grid :deep(.el-select) { width: 100%; }
.stock-note { margin: -4px 0 0; color: var(--erp-secondary); font-size: 12px; }
@media (max-width: 640px) { .form-grid { grid-template-columns: 1fr; } .span-2 { grid-column: auto; } }
</style>
