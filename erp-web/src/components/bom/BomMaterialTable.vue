<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ArrowDown, ArrowUp, Delete, Plus } from '@element-plus/icons-vue'
import { loadLookup } from '@/api/lookups'
import type { OptionItem } from '@/types/common'
import type { ProductBomItem } from '@/types/catalog'

const props = defineProps<{ modelValue: ProductBomItem[]; readonly?: boolean }>()
const emit = defineEmits<{ 'update:modelValue': [value: ProductBomItem[]] }>()
const materials = ref<OptionItem[]>([])
const loadError = ref(false)
const load = async () => { try { materials.value = await loadLookup('production-materials'); loadError.value = false } catch { loadError.value = true } }
const update = (index: number, patch: Partial<ProductBomItem>) => emit('update:modelValue', props.modelValue.map((item, position) => position === index ? { ...item, ...patch } : item))
const add = () => emit('update:modelValue', [...props.modelValue, { materialItemId: 0, quantity: 1, lossRate: 0, unit: '', sequenceNo: props.modelValue.length + 1 }])
const remove = (index: number) => emit('update:modelValue', props.modelValue.filter((_, position) => position !== index).map((item, position) => ({ ...item, sequenceNo: position + 1 })))
const move = (index: number, offset: -1 | 1) => {
  const target = index + offset
  if (target < 0 || target >= props.modelValue.length) return
  const items = props.modelValue.map((item) => ({ ...item }))
  ;[items[index], items[target]] = [items[target], items[index]]
  emit('update:modelValue', items.map((item, position) => ({ ...item, sequenceNo: position + 1 })))
}
const selected = (value: number) => materials.value.find((item) => Number(item.value) === value)
const choose = (index: number, value: number) => { const option = selected(value); update(index, { materialItemId: value, materialName: option?.label, materialSku: option?.code, unit: option?.unit || props.modelValue[index].unit }) }
onMounted(load)
</script>

<template>
  <div class="material-editor">
    <div class="material-toolbar"><span>物料明细（{{ modelValue.length }}）</span><el-button v-if="!readonly" type="primary" plain :icon="Plus" @click="add">添加物料</el-button></div>
    <el-alert v-if="loadError" title="物料名称加载失败" type="error" :closable="false"><el-button size="small" @click="load">重试</el-button></el-alert>
    <div v-for="(item, index) in modelValue" :key="item.id ?? index" class="material-row">
      <div class="field material"><label>生产物料</label><el-select :model-value="item.materialItemId || undefined" :disabled="readonly" filterable @change="(value: number) => choose(index, value)"><el-option v-for="option in materials" :key="option.value" :label="`${option.code} ${option.label}`" :value="Number(option.value)" /></el-select><span v-if="readonly" class="readonly-name">{{ item.materialSku }} {{ item.materialName }}</span></div>
      <div class="field"><label>用量</label><el-input-number :model-value="item.quantity" :disabled="readonly" :min="0.0001" :precision="4" :step="0.1" controls-position="right" aria-label="BOM 用量" @update:model-value="(value: number | undefined) => update(index, { quantity: Number(value) })" /></div>
      <div class="field"><label>损耗率 %</label><el-input-number :model-value="item.lossRate" :disabled="readonly" :min="0" :max="100" :precision="4" controls-position="right" @update:model-value="(value: number | undefined) => update(index, { lossRate: Number(value) })" /></div>
      <div class="field"><label>单位</label><el-input :model-value="item.unit" :disabled="readonly" @update:model-value="(value: string) => update(index, { unit: value })" /></div>
      <div v-if="!readonly" class="row-actions">
        <el-button text :icon="ArrowUp" :disabled="index === 0" :aria-label="`上移第 ${index + 1} 行物料`" @click="move(index, -1)" />
        <el-button text :icon="ArrowDown" :disabled="index === modelValue.length - 1" :aria-label="`下移第 ${index + 1} 行物料`" @click="move(index, 1)" />
        <el-button text type="danger" :icon="Delete" aria-label="删除物料" @click="remove(index)" />
      </div>
    </div>
    <el-empty v-if="!modelValue.length" :image-size="64" description="尚未添加物料" />
  </div>
</template>

<style scoped>
.material-toolbar { min-height: 40px; display: flex; align-items: center; justify-content: space-between; margin-bottom: 10px; font-size: 13px; font-weight: 600; }
.material-row { display: grid; grid-template-columns: minmax(240px, 1fr) 132px 132px 100px 104px; gap: 10px; align-items: end; padding: 12px 0; border-top: 1px solid var(--erp-border); }
.field { min-width: 0; } .field label { display: block; margin-bottom: 6px; color: var(--erp-secondary); font-size: 12px; }
.field :deep(.el-select), .field :deep(.el-input-number) { width: 100%; }
.readonly-name { display: none; }
.row-actions { display: flex; align-items: center; justify-content: flex-end; gap: 0; }
.row-actions :deep(.el-button) { width: 32px; height: 32px; margin: 0; }
@media (max-width: 720px) { .material-row { grid-template-columns: 1fr 1fr; align-items: start; } .material { grid-column: 1 / -1; } .remove { justify-self: end; } }
</style>
