<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { Delete, Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { useLookupOptions } from '@/composables/useLookupOptions'
import type { BusinessRecord, FieldConfig, LookupKey, OptionItem } from '@/types/common'
import { hasAllowedPrecision, toFormRules, validateFormValues } from '@/utils/validation'
import { getProductDisplayProfile, productPlaceholder } from '@/utils/productProfile'

type OrderItem = { itemId: number; productName: string; quantity: number; unitPrice: number | undefined; discount: number }

const props = defineProps<{
  modelValue: boolean
  title: string
  mode: 'create' | 'edit' | 'view'
  fields: FieldConfig[]
  record?: BusinessRecord | null
  saving?: boolean
  orderItems?: boolean
  module?: string
}>()
const emit = defineEmits<{
  'update:modelValue': [value: boolean]
  submit: [value: Record<string, unknown>]
}>()
const formRef = ref<FormInstance>()
const form = reactive<Record<string, unknown>>({})
const submissionErrors = reactive<Record<string, string>>({})
const items = ref<OrderItem[]>([])
const thumbnailFailed = ref(false)
const { stateFor, load, retry, reset } = useLookupOptions()
const itemAmount = (item: OrderItem) => item.quantity * Number(item.unitPrice ?? 0) * item.discount / 100
const orderTotal = computed(() => items.value.reduce((sum, item) => sum + itemAmount(item), 0))
const readonly = computed(() => props.mode === 'view')
const productOptions = computed(() => stateFor('finished-products').options)
const rules = computed<FormRules>(() => toFormRules(props.fields, form))
const drawerTitle = computed(() => `${props.mode === 'create' ? '新增' : props.mode === 'edit' ? '编辑' : '查看'}${props.title}`)
const productProfile = computed(() => getProductDisplayProfile(props.module, props.record))

const hasValue = (value: unknown) => value !== '' && value !== null && value !== undefined
const optionFor = (options: OptionItem[], value: unknown) => options.find((option) => option.value === value)
const displayValue = (field: FieldConfig) => {
  if (!field.lookup) return hasValue(form[field.key]) ? String(form[field.key]) : '-'
  const display = field.displayKey ? form[field.displayKey] : undefined
  if (hasValue(display)) return String(display)
  const option = optionFor(stateFor(field.lookup).options, form[field.key]) ?? optionFor(field.options ?? [], form[field.key])
  if (option) return option.label
  if (!hasValue(form[field.key])) return '-'
  return stateFor(field.lookup).loading ? '名称加载中...' : '名称加载失败'
}
const localReferenceOption = (field: FieldConfig, options: OptionItem[]) => {
  const value = form[field.key]
  if (!field.lookup || !hasValue(value) || optionFor(options, value)) return []
  const label = field.displayKey ? form[field.displayKey] : undefined
  return hasValue(label) ? [{ value: value as string | number, label: String(label), disabled: true }] : []
}
const fieldOptions = (field: FieldConfig) => {
  const options = field.lookup ? stateFor(field.lookup).options : field.options ?? []
  return [...options, ...localReferenceOption(field, options)]
}
const itemOptions = (item: OrderItem) => {
  if (!hasValue(item.itemId) || optionFor(productOptions.value, item.itemId)) return productOptions.value
  return item.productName ? [...productOptions.value, { value: item.itemId, label: item.productName, disabled: true }] : productOptions.value
}
const hydrate = () => {
  Object.keys(form).forEach((key) => delete form[key])
  Object.keys(submissionErrors).forEach((key) => delete submissionErrors[key])
  Object.assign(form, props.record ?? {})
  if (!props.orderItems) return
  const existing = props.record?.items as OrderItem[] | undefined
  items.value = existing?.length ? existing.map((item) => ({
    itemId: Number.isFinite(Number(item.itemId)) ? Number(item.itemId) : 0, productName: String(item.productName ?? ''), quantity: Number(item.quantity), unitPrice: hasValue(item.unitPrice) ? Number(item.unitPrice) : undefined, discount: Number(item.discount),
  })) : props.record?.productName ? [{
    itemId: Number(props.record.itemId ?? 0), productName: String(props.record.productName), quantity: Number(props.record.quantity ?? 1), unitPrice: Number(props.record.unitPrice ?? 0), discount: Number(props.record.discount ?? 100),
  }] : [{ itemId: 0, productName: '', quantity: 1, unitPrice: undefined, discount: 100 }]
}
const loadDrawerLookups = () => {
  const keys = new Set<LookupKey>(props.fields.flatMap((field) => field.lookup ? [field.lookup] : []))
  if (props.orderItems) keys.add('finished-products')
  return Promise.all([...keys].map((key) => load(key)))
}
const retryLookup = (key: LookupKey) => { void retry(key) }
const submit = async () => {
  if (props.saving) return
  const failedLookup = props.fields.find((field) => field.required && field.lookup && Boolean(stateFor(field.lookup).error))
  if (failedLookup) return ElMessage.warning(`请先选择${failedLookup.label}`)
  const errors = validateFormValues(props.fields, form)
  Object.keys(submissionErrors).forEach((key) => delete submissionErrors[key])
  Object.assign(submissionErrors, errors)
  const invalidFields = Object.keys(errors)
  if (invalidFields.length) {
    await formRef.value?.validateField(invalidFields).catch(() => undefined)
    return
  }
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  if (props.orderItems && (!items.value.length || items.value.some((item) => item.itemId <= 0 || !Number.isInteger(item.quantity) || item.quantity < 1 || !hasAllowedPrecision(item.unitPrice, 2) || Number(item.unitPrice) < 0.01 || !hasAllowedPrecision(item.discount, 2) || item.discount < 0.01 || item.discount > 100))) return ElMessage.warning('请填写有效的产品明细')
  emit('submit', { ...form, ...(props.orderItems ? { items: items.value.map(({ itemId, quantity, unitPrice, discount }) => ({ itemId, quantity, unitPrice, discount })) } : {}) })
}
const chooseProduct = (item: OrderItem, id: string | number) => {
  const product = optionFor(productOptions.value, id)
  if (!product) return
  item.itemId = Number(product.value)
  item.productName = product.label
}
const addItem = () => items.value.push({ itemId: 0, productName: '', quantity: 1, unitPrice: undefined, discount: 100 })

watch(() => props.modelValue, (open) => {
  if (!open) {
    reset()
    items.value = []
    return
  }
  reset()
  thumbnailFailed.value = false
  hydrate()
  void loadDrawerLookups()
}, { immediate: true })
watch(() => [props.record, props.mode] as const, () => { if (props.modelValue) hydrate() })
watch(() => props.fields.filter((field) => field.validation?.some((rule) => rule.kind === 'dateAfterOrEqual')).map((field) => [field.key, form[field.key], form[field.validation?.find((rule) => rule.kind === 'dateAfterOrEqual')?.otherKey ?? '']]), () => {
  props.fields.filter((field) => field.validation?.some((rule) => rule.kind === 'dateAfterOrEqual')).forEach((field) => { void formRef.value?.validateField(field.key).catch(() => undefined) })
})
watch(form, () => {
  if (!Object.keys(submissionErrors).length) return
  const errors = validateFormValues(props.fields, form)
  Object.keys(submissionErrors).forEach((key) => {
    if (errors[key]) submissionErrors[key] = errors[key]
    else delete submissionErrors[key]
  })
}, { deep: true })
</script>

<template>
  <el-drawer :model-value="modelValue" :title="drawerTitle" size="min(520px, 92vw)" @update:model-value="emit('update:modelValue', $event)">
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="drawer-form">
      <el-row :gutter="16">
        <el-col v-for="field in fields" :key="field.key" :span="field.span ?? 12">
          <el-form-item :label="field.label" :prop="field.key" :error="submissionErrors[field.key]">
            <template v-if="readonly"><div class="read-value">{{ displayValue(field) }}</div></template>
            <el-select v-else-if="field.type === 'select'" v-model="form[field.key]" :loading="field.lookup ? stateFor(field.lookup).loading : false" :disabled="field.lookup ? stateFor(field.lookup).loading : false" :placeholder="field.placeholder ?? `请选择${field.label}`" no-data-text="暂无可选项" style="width: 100%">
              <el-option v-for="option in fieldOptions(field)" :key="option.value" :label="option.label" :value="option.value" :disabled="option.disabled" />
            </el-select>
            <el-date-picker v-else-if="field.type === 'date'" v-model="form[field.key]" type="date" value-format="YYYY-MM-DD" :placeholder="`请选择${field.label}`" style="width: 100%" />
            <el-input-number v-else-if="field.type === 'number'" v-model="form[field.key] as number" :min="field.validation?.find((rule) => rule.kind === 'positive' || rule.kind === 'range')?.min ?? field.min ?? 0" :max="field.validation?.find((rule) => rule.kind === 'range')?.max" :precision="field.validation?.find((rule) => rule.kind === 'positive')?.precision" :step="field.validation?.find((rule) => rule.kind === 'positive')?.precision === 2 ? 0.01 : 1" controls-position="right" style="width: 100%" />
            <el-input v-else-if="field.type === 'textarea'" v-model="form[field.key] as string" type="textarea" :rows="3" :placeholder="field.placeholder ?? `请输入${field.label}`" />
            <el-input v-else v-model="form[field.key] as string" :placeholder="field.placeholder ?? `请输入${field.label}`" />
            <div v-if="field.lookup && stateFor(field.lookup).error" class="lookup-error"><span>名称加载失败</span><el-button link type="primary" @click="retryLookup(field.lookup)">重试</el-button></div>
          </el-form-item>
        </el-col>
      </el-row>
      <section v-if="productProfile && mode !== 'create'" class="product-profile" aria-label="产品属性展示">
        <header><strong>产品属性</strong><span>展示信息，不参与提交</span></header>
        <div class="product-profile-body">
          <div class="product-thumbnail">
            <img :src="thumbnailFailed || !productProfile.imageUrl ? productPlaceholder : productProfile.imageUrl" :alt="`${productProfile.productName}产品图片`" @error="thumbnailFailed = true" />
          </div>
          <dl>
            <div><dt>产品名称</dt><dd>{{ productProfile.productName }}</dd></div>
            <div><dt>产品型号</dt><dd>{{ productProfile.modelCode }}</dd></div>
            <div><dt>产品系列</dt><dd>{{ productProfile.series }}</dd></div>
            <div><dt>材质</dt><dd>{{ productProfile.material }}</dd></div>
            <div><dt>颜色</dt><dd><i class="color-swatch" />{{ productProfile.color }}</dd></div>
            <div class="wide"><dt>规格尺寸</dt><dd>{{ productProfile.specification }}</dd></div>
          </dl>
        </div>
        <div class="product-progress">
          <div><span>生产进度</span><strong>{{ productProfile.progress }}</strong></div>
          <div><span>交付信息</span><strong>{{ productProfile.deliveryDate }}</strong></div>
        </div>
      </section>
      <section v-if="orderItems" class="order-items">
        <header><strong>产品明细</strong><el-button v-if="!readonly" type="primary" link :icon="Plus" @click="addItem">添加产品</el-button></header>
        <div class="item-head"><span>产品</span><span>数量</span><span>单价</span><span>折扣%</span><span>金额</span><i /></div>
        <div v-for="(item, index) in items" :key="index" class="item-row">
          <div class="item-cell product-cell" data-label="产品"><el-select v-model="item.itemId" :loading="stateFor('finished-products').loading" :disabled="readonly || stateFor('finished-products').loading" no-data-text="暂无可选产品" placeholder="选择产品" @change="chooseProduct(item, $event)"><el-option v-for="product in itemOptions(item)" :key="product.value" :label="product.label" :value="product.value" :disabled="product.disabled" /></el-select><div v-if="!readonly" class="lookup-hint">仅显示可销售的成品</div><div v-if="stateFor('finished-products').error" class="lookup-error"><span>名称加载失败</span><el-button link type="primary" @click="retryLookup('finished-products')">重试</el-button></div></div>
          <div class="item-cell" data-label="数量"><el-input-number v-model="item.quantity" :disabled="readonly" :min="1" :precision="0" :step="1" controls-position="right" /></div>
          <div class="item-cell" data-label="单价"><el-input-number v-model="item.unitPrice" :disabled="readonly" :min="0.01" :precision="2" controls-position="right" /></div>
          <div class="item-cell" data-label="折扣%"><el-input-number v-model="item.discount" :disabled="readonly" :min="0.01" :max="100" :precision="2" :step="0.01" controls-position="right" /></div>
          <span class="item-amount" data-label="金额">{{ itemAmount(item).toFixed(2) }}</span><el-button v-if="!readonly" text type="danger" :icon="Delete" title="删除商品" :disabled="items.length === 1" @click="items.splice(index, 1)" />
        </div>
        <div class="order-total">订单合计 <strong>¥{{ orderTotal.toFixed(2) }}</strong></div>
      </section>
    </el-form>
    <template #footer>
      <el-button :disabled="saving" @click="emit('update:modelValue', false)">{{ readonly ? '关闭' : '取消' }}</el-button>
      <el-button v-if="!readonly" type="primary" :loading="saving" :disabled="saving" @click="submit">保存</el-button>
    </template>
  </el-drawer>
</template>
<style scoped>
  .drawer-form { padding-bottom: 24px; }
  .drawer-form :deep(.el-form-item) { margin-bottom: 20px; }
  .drawer-form :deep(.el-form-item__label) { color: var(--erp-secondary); font-size: 13px; line-height: 20px; }
  .read-value { width: 100%; min-height: 32px; padding: 5px 11px; color: var(--erp-text, #1f1f1f); background: #fafafa; border: 1px solid var(--erp-border); border-radius: 6px; line-height: 20px; }
  .lookup-error { display: flex; align-items: center; gap: 4px; margin-top: 5px; color: var(--erp-danger, #ff4d4f); font-size: 12px; }
  .lookup-error :deep(.el-button) { height: auto; padding: 0; }
  .lookup-hint { margin-top: 5px; color: var(--erp-secondary); font-size: 12px; line-height: 18px; }
  .product-profile { margin: 2px 0 20px; padding: 18px; background: #f7f9fc; border: 1px solid var(--erp-border); border-radius: 8px; }
  .product-profile > header { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 14px; }
  .product-profile > header span { color: var(--erp-secondary); font-size: 12px; }
  .product-profile-body { display: grid; grid-template-columns: 116px minmax(0, 1fr); gap: 16px; }
  .product-thumbnail { aspect-ratio: 4 / 3; display: grid; place-items: center; overflow: hidden; color: var(--erp-muted); background: #eef2f6; border-radius: 6px; }
  .product-thumbnail img { width: 100%; height: 100%; object-fit: cover; }
  .product-thumbnail .el-icon { font-size: 28px; }
  .product-profile dl { display: grid; grid-template-columns: 1fr 1fr; gap: 10px 16px; margin: 0; }
  .product-profile dl div { min-width: 0; }
  .product-profile dl .wide { grid-column: 1 / -1; }
  .product-profile dt { margin-bottom: 3px; color: var(--erp-muted); font-size: 11px; }
  .product-profile dd { display: flex; align-items: center; gap: 6px; margin: 0; color: var(--erp-text); font-size: 13px; line-height: 19px; overflow-wrap: anywhere; }
  .color-swatch { flex: 0 0 12px; width: 12px; height: 12px; background: #8a746a; border: 1px solid rgb(0 0 0 / 10%); border-radius: 3px; }
  .product-progress { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; margin-top: 14px; padding-top: 14px; border-top: 1px solid var(--erp-border); }
  .product-progress div { display: flex; flex-direction: column; gap: 4px; }
  .product-progress span { color: var(--erp-muted); font-size: 11px; }
  .product-progress strong { color: var(--erp-secondary); font-size: 13px; font-weight: 500; }
  .order-items { margin-top: 4px; padding-top: 20px; border-top: 1px solid var(--erp-border); } .order-items header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 16px; } .item-row, .item-head { display: grid; grid-template-columns: 1.7fr .8fr 1fr .8fr .85fr 32px; gap: 8px; align-items: center; margin-bottom: 12px; } .item-cell { min-width: 0; } .item-cell::before, .item-amount::before { display: none; } .item-amount { text-align: right; color: var(--erp-text, #1f1f1f); font-size: 12px; } .item-cell :deep(.el-select), .item-cell :deep(.el-input-number) { width: 100%; } .item-head { margin-bottom: 8px; color: var(--erp-muted); font-size: 12px; } .item-head span:nth-child(n+2) { text-align: center; } .order-total { display: flex; justify-content: flex-end; align-items: baseline; gap: 10px; margin-top: 20px; color: var(--erp-secondary); } .order-total strong { color: var(--erp-primary); font-size: 20px; }
@media (max-width: 640px) { .product-profile { padding: 14px; } .product-profile-body { grid-template-columns: 86px minmax(0, 1fr); } .product-profile dl { grid-template-columns: 1fr; } .product-profile dl .wide { grid-column: auto; } .product-progress { grid-template-columns: 1fr; } .item-head { display: none; } .item-row { grid-template-columns: minmax(0, 1fr) minmax(0, 1fr); padding: 12px; border: 1px solid var(--erp-border); border-radius: 6px; } .product-cell { grid-column: 1 / -1; } .item-cell::before, .item-amount::before { content: attr(data-label); display: block; margin-bottom: 5px; color: var(--erp-muted); font-size: 11px; } .item-amount { text-align: left; } .item-row > .el-button { align-self: end; justify-self: end; } .order-total { justify-content: space-between; } }
</style>
