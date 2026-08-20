<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { Delete, Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import type { BusinessRecord, FieldConfig } from '@/types/common'

const props = defineProps<{
  modelValue: boolean
  title: string
  mode: 'create' | 'edit' | 'view'
  fields: FieldConfig[]
  record?: BusinessRecord | null
  saving?: boolean
  orderItems?: boolean
}>()
const emit = defineEmits<{
  'update:modelValue': [value: boolean]
  submit: [value: Record<string, unknown>]
}>()
const formRef = ref<FormInstance>()
const form = reactive<Record<string, unknown>>({})
const items = ref<{ itemId: number; productName: string; quantity: number; unitPrice: number; discount: number }[]>([])
const productOptions = [
  { itemId: 1, productName: '电子元器件A', unitPrice: 680 }, { itemId: 2, productName: '机械零部件B', unitPrice: 1200 },
  { itemId: 3, productName: '办公用品C', unitPrice: 98 }, { itemId: 4, productName: '原材料D', unitPrice: 6800 }, { itemId: 5, productName: '电子元器件E', unitPrice: 806.5 },
]
const orderTotal = computed(() => items.value.reduce((sum, item) => sum + item.quantity * item.unitPrice * item.discount / 100, 0))
const readonly = computed(() => props.mode === 'view')
const rules = computed<FormRules>(() => Object.fromEntries(props.fields.filter((field) => field.required).map((field) => [field.key, [{ required: true, message: `请填写${field.label}`, trigger: field.type === 'select' ? 'change' : 'blur' }]])))
const drawerTitle = computed(() => `${props.mode === 'create' ? '新增' : props.mode === 'edit' ? '编辑' : '查看'}${props.title}`)
watch(() => [props.modelValue, props.record, props.mode] as const, () => {
  if (!props.modelValue) return
  Object.keys(form).forEach((key) => delete form[key])
  Object.assign(form, props.record ?? {})
  if (props.orderItems) {
    const existing = props.record?.items as typeof items.value | undefined
    items.value = existing?.length ? existing.map((item) => ({
      itemId: Number(item.itemId),
      productName: String(item.productName),
      quantity: Number(item.quantity),
      unitPrice: Number(item.unitPrice),
      discount: Number(item.discount),
    })) : props.record?.productName ? [{ itemId: Number(props.record.itemId ?? 1), productName: String(props.record.productName), quantity: Number(props.record.quantity ?? 1), unitPrice: Number(props.record.unitPrice ?? 0), discount: Number(props.record.discount ?? 100) }] : [{ itemId: 1, productName: '电子元器件A', quantity: 1, unitPrice: 680, discount: 100 }]
  }
}, { immediate: true })
const submit = async () => {
  if (!await formRef.value?.validate()) return
  if (props.orderItems && (!items.value.length || items.value.some((item) => item.quantity <= 0 || item.unitPrice <= 0 || item.discount <= 0))) return ElMessage.warning('请填写有效的商品明细')
  emit('submit', { ...form, ...(props.orderItems ? { items: items.value.map(({ itemId, quantity, unitPrice, discount }) => ({ itemId, quantity, unitPrice, discount })) } : {}) })
}
const chooseProduct = (item: typeof items.value[number], id: number) => { const product = productOptions.find((option) => option.itemId === id); if (product) Object.assign(item, product) }
const addItem = () => items.value.push({ itemId: 1, productName: '电子元器件A', quantity: 1, unitPrice: 680, discount: 100 })
</script>

<template>
  <el-drawer :model-value="modelValue" :title="drawerTitle" size="min(520px, 92vw)" @update:model-value="emit('update:modelValue', $event)">
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="drawer-form">
      <el-row :gutter="16">
        <el-col v-for="field in fields" :key="field.key" :span="field.span ?? 12">
          <el-form-item :label="field.label" :prop="field.key">
            <template v-if="readonly"><div class="read-value">{{ form[field.key] || '-' }}</div></template>
            <el-select v-else-if="field.type === 'select'" v-model="form[field.key]" :placeholder="field.placeholder ?? `请选择${field.label}`" style="width: 100%">
              <el-option v-for="option in field.options" :key="option.value" :label="option.label" :value="option.value" />
            </el-select>
            <el-date-picker v-else-if="field.type === 'date'" v-model="form[field.key]" type="date" value-format="YYYY-MM-DD" :placeholder="`请选择${field.label}`" style="width: 100%" />
            <el-input-number v-else-if="field.type === 'number'" v-model="form[field.key] as number" :min="field.min ?? 0" controls-position="right" style="width: 100%" />
            <el-input v-else-if="field.type === 'textarea'" v-model="form[field.key] as string" type="textarea" :rows="3" :placeholder="field.placeholder ?? `请输入${field.label}`" />
            <el-input v-else v-model="form[field.key] as string" :placeholder="field.placeholder ?? `请输入${field.label}`" />
          </el-form-item>
        </el-col>
      </el-row>
      <section v-if="orderItems" class="order-items">
        <header><strong>商品明细</strong><el-button v-if="!readonly" type="primary" link :icon="Plus" @click="addItem">添加商品</el-button></header>
        <div class="item-head"><span>商品</span><span>数量</span><span>单价</span><span>折扣%</span><span>金额</span><i /></div>
        <div v-for="(item, index) in items" :key="index" class="item-row">
          <div class="item-cell product-cell" data-label="商品"><el-select v-model="item.itemId" :disabled="readonly" placeholder="选择商品" @change="chooseProduct(item, $event)"><el-option v-for="product in productOptions" :key="product.itemId" :label="product.productName" :value="product.itemId" /></el-select></div>
          <div class="item-cell" data-label="数量"><el-input-number v-model="item.quantity" :disabled="readonly" :min="1" controls-position="right" /></div>
          <div class="item-cell" data-label="单价"><el-input-number v-model="item.unitPrice" :disabled="readonly" :min="0.01" :precision="2" controls-position="right" /></div>
          <div class="item-cell" data-label="折扣%"><el-input-number v-model="item.discount" :disabled="readonly" :min="1" :max="100" controls-position="right" /></div>
          <span class="item-amount" data-label="金额">{{ (item.quantity * item.unitPrice * item.discount / 100).toFixed(2) }}</span><el-button v-if="!readonly" text type="danger" :icon="Delete" title="删除商品" :disabled="items.length === 1" @click="items.splice(index, 1)" />
        </div>
        <div class="order-total">订单合计 <strong>¥{{ orderTotal.toFixed(2) }}</strong></div>
      </section>
    </el-form>
    <template #footer>
      <el-button @click="emit('update:modelValue', false)">{{ readonly ? '关闭' : '取消' }}</el-button>
      <el-button v-if="!readonly" type="primary" :loading="saving" @click="submit">保存</el-button>
    </template>
  </el-drawer>
</template>
<style scoped>
.drawer-form { padding-bottom: 20px; }
.read-value { width: 100%; min-height: 34px; padding: 6px 10px; color: #344054; background: #f8fafc; border: 1px solid #eef1f5; border-radius: 5px; }
.order-items { margin-top: 8px; padding-top: 18px; border-top: 1px solid var(--erp-border); } .order-items header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 14px; } .item-row, .item-head { display: grid; grid-template-columns: 1.7fr .8fr 1fr .8fr .85fr 32px; gap: 8px; align-items: center; margin-bottom: 10px; } .item-cell { min-width: 0; } .item-cell::before, .item-amount::before { display: none; } .item-amount { text-align: right; font-size: 12px; } .item-cell :deep(.el-select), .item-cell :deep(.el-input-number) { width: 100%; } .item-head { margin-bottom: 8px; color: var(--erp-muted); font-size: 11px; } .item-head span:nth-child(n+2) { text-align: center; } .order-total { display: flex; justify-content: flex-end; align-items: baseline; gap: 10px; margin-top: 16px; color: var(--erp-secondary); } .order-total strong { color: var(--erp-primary); font-size: 20px; }
@media (max-width: 640px) { .item-head { display: none; } .item-row { grid-template-columns: minmax(0, 1fr) minmax(0, 1fr); padding: 12px; border: 1px solid var(--erp-border); border-radius: 6px; } .product-cell { grid-column: 1 / -1; } .item-cell::before, .item-amount::before { content: attr(data-label); display: block; margin-bottom: 5px; color: var(--erp-muted); font-size: 11px; } .item-amount { text-align: left; } .item-row > .el-button { align-self: end; justify-self: end; } .order-total { justify-content: space-between; } }
</style>
