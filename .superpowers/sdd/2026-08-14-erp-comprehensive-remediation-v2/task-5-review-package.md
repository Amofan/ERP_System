# Task 5 Review Package

## Inputs

- Brief: `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-5-brief.md`
- Report: `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-5-report.md`
- RED evidence: `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-5-red-proof.log`
- GREEN evidence: `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-5-green-proof.log`

## Controller Verification

- Targeted Vitest: 3 files, 12 tests passed.
- Full Vitest: 4 files, 15 tests passed.
- `npx vue-tsc -b --pretty false`: exit 0.
- `npm run build`: exit 0; only existing Rollup annotation and chunk-size warnings.

## Binding Constraints

- Every drawer open must fetch current lookups; promises may be reused only within that open session and must be cleared on close.
- View mode must prefer Task 3 VO labels and never display raw foreign-key IDs.
- Existing inactive references must remain visible as disabled local options.
- Lookup failures must show field-level `名称加载失败` with retry and must not submit empty required IDs.
- Customer, role, department, and salesperson values are numbers; category values are strings in both Mock and real mode.
- Product `unitCost` is informational only. Sales `unitPrice` remains user input and must never be auto-populated from cost.
- Mock lookups must derive from current seed/business data and include `REPORT_VIEWER`.
- Report customer selection sends `customerId`; free text sends legacy `customer`; salesperson sends `salespersonId`; category sends `category`.
- No persistent database, Docker, migration, deployment, credential, or remote-state operation is allowed.

## Existing File Diffs


### erp-web\src\types\common.ts

```diff
warning: in the working copy of 'E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\pre-task-5\erp-web\src\types\common.ts', LF will be replaced by CRLF the next time Git touches it
warning: in the working copy of 'E:\erp-houtai-management-system\erp-web\src\types\common.ts', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-5\\erp-web\\src\\types\\common.ts" "b/E:\\erp-houtai-management-system\\erp-web\\src\\types\\common.ts"
index 593514d..b5c9c8d 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-5\\erp-web\\src\\types\\common.ts"
+++ "b/E:\\erp-houtai-management-system\\erp-web\\src\\types\\common.ts"
@@ -4,56 +4,55 @@ export interface ApiResult<T> {
   data: T
 }
 
 export interface PageResult<T> {
   total: number
   page: number
   pageSize: number
   records: T[]
 }
 
-export interface LookupOption {
-  value: number
-  label: string
-  code: string
-  disabled: boolean
-}
-
-export interface DictionaryOption {
-  value: string
-  label: string
-}
+export type LookupKey =
+  | 'customers' | 'suppliers' | 'products' | 'roles'
+  | 'departments' | 'categories' | 'salespersons'
 
 export interface PageQuery {
   page: number
   pageSize: number
   keyword?: string
   status?: string
   startDate?: string
   endDate?: string
   [key: string]: unknown
 }
 
 export type BusinessRecord = Record<string, unknown> & { id: number }
 
 export type FieldType = 'text' | 'select' | 'date' | 'dateRange' | 'number' | 'textarea'
 
 export interface OptionItem {
   label: string
   value: string | number
+  code?: string
+  disabled?: boolean
+  unitCost?: number
+  availableQuantity?: number
+  category?: string
 }
 
 export interface FieldConfig {
   key: string
   label: string
   type?: FieldType
   placeholder?: string
+  lookup?: LookupKey
+  displayKey?: string
   options?: OptionItem[]
   required?: boolean
   min?: number
   span?: number
 }
 
 export interface ColumnConfig {
   key: string
   label: string
   minWidth?: number
```

### erp-web\src\views\pageConfigs.ts

```diff
warning: in the working copy of 'E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\pre-task-5\erp-web\src\views\pageConfigs.ts', LF will be replaced by CRLF the next time Git touches it
warning: in the working copy of 'E:\erp-houtai-management-system\erp-web\src\views\pageConfigs.ts', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-5\\erp-web\\src\\views\\pageConfigs.ts" "b/E:\\erp-houtai-management-system\\erp-web\\src\\views\\pageConfigs.ts"
index 7bffca9..fcf75ee 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-5\\erp-web\\src\\views\\pageConfigs.ts"
+++ "b/E:\\erp-houtai-management-system\\erp-web\\src\\views\\pageConfigs.ts"
@@ -10,38 +10,38 @@ const is = (...statuses: string[]) => (row: BusinessRecord) => statuses.includes
 export const salesConfig: BusinessPageConfig = {
   module: 'sales', title: '销售订单', canCreate: true, canExport: true, exportPermission: 'sales:order:list', createPermission: 'sales:order:create', updatePermission: 'sales:order:update', deletePermission: 'sales:order:delete',
   searchFields: [commonText('orderNo', '订单编号'), commonText('customerName', '客户名称'), statusSearch([
     { label: '待审核', value: 'PENDING_REVIEW' }, { label: '已审核', value: 'APPROVED' }, { label: '待发货', value: 'PENDING_SHIP' }, { label: '已发货', value: 'SHIPPED' }, { label: '已完成', value: 'COMPLETED' }, { label: '已取消', value: 'CANCELLED' },
   ]), { key: 'dateRange', label: '订单日期', type: 'dateRange' }],
   columns: [
     { key: 'orderNo', label: '订单编号', minWidth: 140 }, { key: 'customerName', label: '客户名称', minWidth: 170 },
     { key: 'totalAmount', label: '订单金额', minWidth: 115, format: 'money' }, { key: 'orderDate', label: '订单日期', minWidth: 105 },
     { key: 'deliveryDate', label: '交货日期', minWidth: 105 }, { key: 'status', label: '状态', minWidth: 90, format: 'status' },
   ],
-  formFields: [{ key: 'customerId', label: '客户', type: 'select', required: true, options: ['北京科技有限公司','上海贸易有限公司','广州电子有限公司','深圳创新科技有限公司','杭州软件有限公司'].map((label, index) => ({ label, value: index + 1 })) }, date('orderDate', '订单日期', true), date('deliveryDate', '交货日期', true), { key: 'remark', label: '备注', type: 'textarea', span: 24 }],
+  formFields: [{ key: 'customerId', label: '客户', type: 'select', required: true, lookup: 'customers', displayKey: 'customerName' }, date('orderDate', '订单日期', true), date('deliveryDate', '交货日期', true), { key: 'remark', label: '备注', type: 'textarea', span: 24 }],
   rowActions: [
     { key: 'approve', label: '审核', permission: 'sales:order:approve', visible: is('PENDING_REVIEW') },
     { key: 'ship', label: '发货', permission: 'sales:order:ship', visible: (row) => ['APPROVED', 'PENDING_SHIP'].includes(String(row.status)) },
   ],
 }
 
 export const purchaseConfig: BusinessPageConfig = {
   module: 'purchase', title: '采购订单', canCreate: true, canExport: true, exportPermission: 'purchase:order:list', createPermission: 'purchase:order:create', updatePermission: 'purchase:order:update', deletePermission: 'purchase:order:delete',
   searchFields: [commonText('orderNo', '订单编号'), commonText('supplierName', '供应商'), statusSearch([
     { label: '待审核', value: 'PENDING_REVIEW' }, { label: '已审核', value: 'APPROVED' }, { label: '待收货', value: 'PENDING_RECEIVE' }, { label: '已收货', value: 'RECEIVED' }, { label: '已完成', value: 'COMPLETED' },
   ]), { key: 'dateRange', label: '采购日期', type: 'dateRange' }],
   columns: [
     { key: 'orderNo', label: '订单编号', minWidth: 140 }, { key: 'supplierName', label: '供应商', minWidth: 190 },
     { key: 'totalAmount', label: '采购金额', minWidth: 115, format: 'money' }, { key: 'orderDate', label: '采购日期', minWidth: 105 },
     { key: 'expectedArrivalDate', label: '预计到货日', minWidth: 110 }, { key: 'status', label: '状态', minWidth: 90, format: 'status' },
   ],
-  formFields: [{ key: 'supplierId', label: '供应商', type: 'select', required: true, options: ['广州恒源贸易有限公司','深圳协创物料有限公司','上海华信贸易有限公司','北京金象有限公司','杭州新材料有限公司'].map((label, index) => ({ label, value: index + 1 })) }, number('totalAmount', '采购金额', true), date('orderDate', '采购日期', true), date('expectedArrivalDate', '预计到货日', true), { key: 'remark', label: '备注', type: 'textarea', span: 24 }],
+  formFields: [{ key: 'supplierId', label: '供应商', type: 'select', required: true, lookup: 'suppliers', displayKey: 'supplierName' }, number('totalAmount', '采购金额', true), date('orderDate', '采购日期', true), date('expectedArrivalDate', '预计到货日', true), { key: 'remark', label: '备注', type: 'textarea', span: 24 }],
   rowActions: [
     { key: 'approve', label: '审核', permission: 'purchase:order:approve', visible: is('PENDING_REVIEW') },
     { key: 'receive', label: '收货', permission: 'purchase:order:receive', visible: is('APPROVED', 'PENDING_RECEIVE') },
   ],
 }
 
 export const inventoryConfig: BusinessPageConfig = {
   module: 'inventory', title: '库存列表', canCreate: false, canExport: true, exportPermission: 'inventory:item:list', canEdit: false, canDelete: false,
   searchFields: [commonText('sku', '商品编号'), commonText('productName', '商品名称'), commonText('category', '商品分类'), statusSearch([{ label: '正常', value: 'NORMAL' }, { label: '预警', value: 'WARNING' }, { label: '缺货', value: 'OUT_OF_STOCK' }])],
   columns: [
@@ -88,14 +88,14 @@ const partyFields = (kind: 'customer' | 'supplier') => [
 const partyConfig = (module: 'customers' | 'suppliers'): BusinessPageConfig => {
   const isCustomer = module === 'customers'; const prefix = isCustomer ? 'customer' : 'supplier'; const label = isCustomer ? '客户' : '供应商'
   return { module, title: `${label}列表`, canCreate: true, canExport: true, exportPermission: `${prefix}:list`, createPermission: `${prefix}:create`, updatePermission: `${prefix}:update`, deletePermission: `${prefix}:delete`, searchFields: [commonText(`${prefix}Name`, `${label}名称`), commonText(`${prefix}Code`, `${label}编码`), commonText(`${prefix}Type`, `${label}类型`), statusSearch(activeOptions)], columns: [{ key: `${prefix}Code`, label: `${label}编码`, minWidth: 100 }, { key: `${prefix}Name`, label: `${label}名称`, minWidth: 190 }, { key: `${prefix}Type`, label: `${label}类型`, minWidth: 120 }, { key: 'contactName', label: '联系人', minWidth: 90 }, { key: 'phone', label: '联系电话', minWidth: 125 }, { key: 'status', label: '状态', minWidth: 80, format: 'status' }], formFields: partyFields(prefix), rowActions: [{ key: 'enable', label: '启用', permission: `${prefix}:update`, visible: is('DISABLED') }, { key: 'disable', label: '停用', permission: `${prefix}:update`, visible: is('ACTIVE') }] }
 }
 export const customerConfig = partyConfig('customers')
 export const supplierConfig = partyConfig('suppliers')
 
 export const userConfig: BusinessPageConfig = {
   module: 'users', title: '用户管理', canCreate: true, canExport: true, exportPermission: 'system:user:list', createPermission: 'system:user:create', updatePermission: 'system:user:update', deletePermission: 'system:user:delete',
   searchFields: [commonText('username', '用户名'), commonText('realName', '姓名'), commonText('phone', '手机号'), statusSearch(activeOptions)],
-  columns: [{ key: 'username', label: '用户名', minWidth: 105 }, { key: 'realName', label: '姓名', minWidth: 90 }, { key: 'role', label: '角色', minWidth: 120 }, { key: 'phone', label: '手机号', minWidth: 125 }, { key: 'department', label: '部门', minWidth: 100 }, { key: 'status', label: '状态', minWidth: 80, format: 'status' }],
-  formFields: [commonText('username', '用户名', true), commonText('realName', '姓名', true), { key: 'role', label: '角色', type: 'select', required: true, options: ['系统管理员', '销售经理', '采购经理', '仓库主管', '生产主管', '财务主管'].map((value) => ({ label: value, value })) }, commonText('phone', '手机号', true), { key: 'department', label: '部门', type: 'select', required: true, options: ['管理部', '销售部', '采购部', '仓储部', '生产部', '财务部'].map((value) => ({ label: value, value })) }, { key: 'status', label: '状态', type: 'select', options: activeOptions, required: true }],
+  columns: [{ key: 'username', label: '用户名', minWidth: 105 }, { key: 'realName', label: '姓名', minWidth: 90 }, { key: 'roleName', label: '角色', minWidth: 120 }, { key: 'phone', label: '手机号', minWidth: 125 }, { key: 'departmentName', label: '部门', minWidth: 100 }, { key: 'status', label: '状态', minWidth: 80, format: 'status' }],
+  formFields: [commonText('username', '用户名', true), commonText('realName', '姓名', true), { key: 'roleId', label: '角色', type: 'select', required: true, lookup: 'roles', displayKey: 'roleName' }, commonText('phone', '手机号', true), { key: 'departmentId', label: '部门', type: 'select', required: true, lookup: 'departments', displayKey: 'departmentName' }, { key: 'status', label: '状态', type: 'select', options: activeOptions, required: true }],
   rowActions: [{ key: 'reset-password', label: '重置密码', permission: 'system:user:reset-password' }, { key: 'enable', label: '启用', permission: 'system:user:update', visible: is('DISABLED') }, { key: 'disable', label: '停用', permission: 'system:user:update', visible: is('ACTIVE') }],
 }
```

### erp-web\src\components\common\RecordDrawer.vue

```diff
warning: in the working copy of 'E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\pre-task-5\erp-web\src\components\common\RecordDrawer.vue', LF will be replaced by CRLF the next time Git touches it
warning: in the working copy of 'E:\erp-houtai-management-system\erp-web\src\components\common\RecordDrawer.vue', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-5\\erp-web\\src\\components\\common\\RecordDrawer.vue" "b/E:\\erp-houtai-management-system\\erp-web\\src\\components\\common\\RecordDrawer.vue"
index 7af9088..bb4be79 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-5\\erp-web\\src\\components\\common\\RecordDrawer.vue"
+++ "b/E:\\erp-houtai-management-system\\erp-web\\src\\components\\common\\RecordDrawer.vue"
@@ -1,97 +1,150 @@
 <script setup lang="ts">
 import { computed, reactive, ref, watch } from 'vue'
 import { Delete, Plus } from '@element-plus/icons-vue'
 import { ElMessage } from 'element-plus'
 import type { FormInstance, FormRules } from 'element-plus'
-import type { BusinessRecord, FieldConfig } from '@/types/common'
+import { useLookupOptions } from '@/composables/useLookupOptions'
+import type { BusinessRecord, FieldConfig, LookupKey, OptionItem } from '@/types/common'
+
+type OrderItem = { itemId: number; productName: string; quantity: number; unitPrice: number; discount: number }
 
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
-const items = ref<{ itemId: number; productName: string; quantity: number; unitPrice: number; discount: number }[]>([])
-const productOptions = [
-  { itemId: 1, productName: '电子元器件A', unitPrice: 680 }, { itemId: 2, productName: '机械零部件B', unitPrice: 1200 },
-  { itemId: 3, productName: '办公用品C', unitPrice: 98 }, { itemId: 4, productName: '原材料D', unitPrice: 6800 }, { itemId: 5, productName: '电子元器件E', unitPrice: 806.5 },
-]
+const items = ref<OrderItem[]>([])
+const { stateFor, load, retry, reset } = useLookupOptions()
 const orderTotal = computed(() => items.value.reduce((sum, item) => sum + item.quantity * item.unitPrice * item.discount / 100, 0))
 const readonly = computed(() => props.mode === 'view')
+const productOptions = computed(() => stateFor('products').options)
 const rules = computed<FormRules>(() => Object.fromEntries(props.fields.filter((field) => field.required).map((field) => [field.key, [{ required: true, message: `请填写${field.label}`, trigger: field.type === 'select' ? 'change' : 'blur' }]])))
 const drawerTitle = computed(() => `${props.mode === 'create' ? '新增' : props.mode === 'edit' ? '编辑' : '查看'}${props.title}`)
-watch(() => [props.modelValue, props.record, props.mode] as const, () => {
-  if (!props.modelValue) return
+
+const hasValue = (value: unknown) => value !== '' && value !== null && value !== undefined
+const optionFor = (options: OptionItem[], value: unknown) => options.find((option) => option.value === value)
+const displayValue = (field: FieldConfig) => {
+  if (!field.lookup) return hasValue(form[field.key]) ? String(form[field.key]) : '-'
+  const display = field.displayKey ? form[field.displayKey] : undefined
+  if (hasValue(display)) return String(display)
+  const option = optionFor(stateFor(field.lookup).options, form[field.key]) ?? optionFor(field.options ?? [], form[field.key])
+  if (option) return option.label
+  if (!hasValue(form[field.key])) return '-'
+  return stateFor(field.lookup).loading ? '名称加载中...' : '名称加载失败'
+}
+const localReferenceOption = (field: FieldConfig, options: OptionItem[]) => {
+  const value = form[field.key]
+  if (!field.lookup || !hasValue(value) || optionFor(options, value)) return []
+  const label = field.displayKey ? form[field.displayKey] : undefined
+  return hasValue(label) ? [{ value: value as string | number, label: String(label), disabled: true }] : []
+}
+const fieldOptions = (field: FieldConfig) => {
+  const options = field.lookup ? stateFor(field.lookup).options : field.options ?? []
+  return [...options, ...localReferenceOption(field, options)]
+}
+const itemOptions = (item: OrderItem) => {
+  if (!hasValue(item.itemId) || optionFor(productOptions.value, item.itemId)) return productOptions.value
+  return item.productName ? [...productOptions.value, { value: item.itemId, label: item.productName, disabled: true }] : productOptions.value
+}
+const hydrate = () => {
   Object.keys(form).forEach((key) => delete form[key])
   Object.assign(form, props.record ?? {})
-  if (props.orderItems) {
-    const existing = props.record?.items as typeof items.value | undefined
-    items.value = existing?.length ? existing.map((item) => ({
-      itemId: Number(item.itemId),
-      productName: String(item.productName),
-      quantity: Number(item.quantity),
-      unitPrice: Number(item.unitPrice),
-      discount: Number(item.discount),
-    })) : props.record?.productName ? [{ itemId: Number(props.record.itemId ?? 1), productName: String(props.record.productName), quantity: Number(props.record.quantity ?? 1), unitPrice: Number(props.record.unitPrice ?? 0), discount: Number(props.record.discount ?? 100) }] : [{ itemId: 1, productName: '电子元器件A', quantity: 1, unitPrice: 680, discount: 100 }]
-  }
-}, { immediate: true })
+  if (!props.orderItems) return
+  const existing = props.record?.items as OrderItem[] | undefined
+  items.value = existing?.length ? existing.map((item) => ({
+    itemId: Number(item.itemId), productName: String(item.productName), quantity: Number(item.quantity), unitPrice: Number(item.unitPrice), discount: Number(item.discount),
+  })) : props.record?.productName ? [{
+    itemId: Number(props.record.itemId ?? 0), productName: String(props.record.productName), quantity: Number(props.record.quantity ?? 1), unitPrice: Number(props.record.unitPrice ?? 0), discount: Number(props.record.discount ?? 100),
+  }] : [{ itemId: 0, productName: '', quantity: 1, unitPrice: 0, discount: 100 }]
+}
+const loadDrawerLookups = () => {
+  const keys = new Set<LookupKey>(props.fields.flatMap((field) => field.lookup ? [field.lookup] : []))
+  if (props.orderItems) keys.add('products')
+  return Promise.all([...keys].map((key) => load(key)))
+}
+const retryLookup = (key: LookupKey) => { void retry(key) }
 const submit = async () => {
-  if (!await formRef.value?.validate()) return
-  if (props.orderItems && (!items.value.length || items.value.some((item) => item.quantity <= 0 || item.unitPrice <= 0 || item.discount <= 0))) return ElMessage.warning('请填写有效的商品明细')
+  const missingLookup = props.fields.find((field) => field.required && field.lookup && (!hasValue(form[field.key]) || Boolean(stateFor(field.lookup).error)))
+  if (missingLookup) return ElMessage.warning(`请先选择${missingLookup.label}`)
+  const valid = await formRef.value?.validate().catch(() => false)
+  if (!valid) return
+  if (props.orderItems && (!items.value.length || items.value.some((item) => item.itemId <= 0 || item.quantity <= 0 || item.unitPrice <= 0 || item.discount <= 0))) return ElMessage.warning('请填写有效的商品明细')
   emit('submit', { ...form, ...(props.orderItems ? { items: items.value.map(({ itemId, quantity, unitPrice, discount }) => ({ itemId, quantity, unitPrice, discount })) } : {}) })
 }
-const chooseProduct = (item: typeof items.value[number], id: number) => { const product = productOptions.find((option) => option.itemId === id); if (product) Object.assign(item, product) }
-const addItem = () => items.value.push({ itemId: 1, productName: '电子元器件A', quantity: 1, unitPrice: 680, discount: 100 })
+const chooseProduct = (item: OrderItem, id: string | number) => {
+  const product = optionFor(productOptions.value, id)
+  if (!product) return
+  item.itemId = Number(product.value)
+  item.productName = product.label
+  item.unitPrice = Number(product.unitCost ?? item.unitPrice)
+}
+const addItem = () => items.value.push({ itemId: 0, productName: '', quantity: 1, unitPrice: 0, discount: 100 })
+
+watch(() => props.modelValue, (open) => {
+  if (!open) {
+    reset()
+    items.value = []
+    return
+  }
+  reset()
+  hydrate()
+  void loadDrawerLookups()
+}, { immediate: true })
+watch(() => [props.record, props.mode] as const, () => { if (props.modelValue) hydrate() })
 </script>
 
 <template>
   <el-drawer :model-value="modelValue" :title="drawerTitle" size="min(520px, 92vw)" @update:model-value="emit('update:modelValue', $event)">
     <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="drawer-form">
       <el-row :gutter="16">
         <el-col v-for="field in fields" :key="field.key" :span="field.span ?? 12">
           <el-form-item :label="field.label" :prop="field.key">
-            <template v-if="readonly"><div class="read-value">{{ form[field.key] || '-' }}</div></template>
-            <el-select v-else-if="field.type === 'select'" v-model="form[field.key]" :placeholder="field.placeholder ?? `请选择${field.label}`" style="width: 100%">
-              <el-option v-for="option in field.options" :key="option.value" :label="option.label" :value="option.value" />
+            <template v-if="readonly"><div class="read-value">{{ displayValue(field) }}</div></template>
+            <el-select v-else-if="field.type === 'select'" v-model="form[field.key]" :loading="field.lookup ? stateFor(field.lookup).loading : false" :disabled="field.lookup ? stateFor(field.lookup).loading : false" :placeholder="field.placeholder ?? `请选择${field.label}`" no-data-text="暂无可选项" style="width: 100%">
+              <el-option v-for="option in fieldOptions(field)" :key="option.value" :label="option.label" :value="option.value" :disabled="option.disabled" />
             </el-select>
             <el-date-picker v-else-if="field.type === 'date'" v-model="form[field.key]" type="date" value-format="YYYY-MM-DD" :placeholder="`请选择${field.label}`" style="width: 100%" />
             <el-input-number v-else-if="field.type === 'number'" v-model="form[field.key] as number" :min="field.min ?? 0" controls-position="right" style="width: 100%" />
             <el-input v-else-if="field.type === 'textarea'" v-model="form[field.key] as string" type="textarea" :rows="3" :placeholder="field.placeholder ?? `请输入${field.label}`" />
             <el-input v-else v-model="form[field.key] as string" :placeholder="field.placeholder ?? `请输入${field.label}`" />
+            <div v-if="field.lookup && stateFor(field.lookup).error" class="lookup-error"><span>名称加载失败</span><el-button link type="primary" @click="retryLookup(field.lookup)">重试</el-button></div>
           </el-form-item>
         </el-col>
       </el-row>
       <section v-if="orderItems" class="order-items">
         <header><strong>商品明细</strong><el-button v-if="!readonly" type="primary" link :icon="Plus" @click="addItem">添加商品</el-button></header>
         <div class="item-head"><span>商品</span><span>数量</span><span>单价</span><span>折扣%</span><span>金额</span><i /></div>
         <div v-for="(item, index) in items" :key="index" class="item-row">
-          <div class="item-cell product-cell" data-label="商品"><el-select v-model="item.itemId" :disabled="readonly" placeholder="选择商品" @change="chooseProduct(item, $event)"><el-option v-for="product in productOptions" :key="product.itemId" :label="product.productName" :value="product.itemId" /></el-select></div>
+          <div class="item-cell product-cell" data-label="商品"><el-select v-model="item.itemId" :loading="stateFor('products').loading" :disabled="readonly || stateFor('products').loading" no-data-text="暂无可选商品" placeholder="选择商品" @change="chooseProduct(item, $event)"><el-option v-for="product in itemOptions(item)" :key="product.value" :label="product.label" :value="product.value" :disabled="product.disabled" /></el-select><div v-if="stateFor('products').error" class="lookup-error"><span>名称加载失败</span><el-button link type="primary" @click="retryLookup('products')">重试</el-button></div></div>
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
+.lookup-error { display: flex; align-items: center; gap: 4px; margin-top: 5px; color: #f56c6c; font-size: 12px; }
+.lookup-error :deep(.el-button) { height: auto; padding: 0; }
 .order-items { margin-top: 8px; padding-top: 18px; border-top: 1px solid var(--erp-border); } .order-items header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 14px; } .item-row, .item-head { display: grid; grid-template-columns: 1.7fr .8fr 1fr .8fr .85fr 32px; gap: 8px; align-items: center; margin-bottom: 10px; } .item-cell { min-width: 0; } .item-cell::before, .item-amount::before { display: none; } .item-amount { text-align: right; font-size: 12px; } .item-cell :deep(.el-select), .item-cell :deep(.el-input-number) { width: 100%; } .item-head { margin-bottom: 8px; color: var(--erp-muted); font-size: 11px; } .item-head span:nth-child(n+2) { text-align: center; } .order-total { display: flex; justify-content: flex-end; align-items: baseline; gap: 10px; margin-top: 16px; color: var(--erp-secondary); } .order-total strong { color: var(--erp-primary); font-size: 20px; }
 @media (max-width: 640px) { .item-head { display: none; } .item-row { grid-template-columns: minmax(0, 1fr) minmax(0, 1fr); padding: 12px; border: 1px solid var(--erp-border); border-radius: 6px; } .product-cell { grid-column: 1 / -1; } .item-cell::before, .item-amount::before { content: attr(data-label); display: block; margin-bottom: 5px; color: var(--erp-muted); font-size: 11px; } .item-amount { text-align: left; } .item-row > .el-button { align-self: end; justify-self: end; } .order-total { justify-content: space-between; } }
 </style>
```

### erp-web\src\views\reports\sales.vue

```diff
warning: in the working copy of 'E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\pre-task-5\erp-web\src\views\reports\sales.vue', LF will be replaced by CRLF the next time Git touches it
warning: in the working copy of 'E:\erp-houtai-management-system\erp-web\src\views\reports\sales.vue', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-5\\erp-web\\src\\views\\reports\\sales.vue" "b/E:\\erp-houtai-management-system\\erp-web\\src\\views\\reports\\sales.vue"
index cfd2a52..57b7626 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-5\\erp-web\\src\\views\\reports\\sales.vue"
+++ "b/E:\\erp-houtai-management-system\\erp-web\\src\\views\\reports\\sales.vue"
@@ -1,43 +1,91 @@
 <script setup lang="ts">
 import { computed, onMounted, reactive, ref } from 'vue'
 import type { EChartsOption } from 'echarts'
 import { Download, Refresh, Search } from '@element-plus/icons-vue'
 import { ElMessage } from 'element-plus'
 import { apiAdapter } from '@/api/adapter'
+import { loadLookup } from '@/api/lookups'
+import type { OptionItem } from '@/types/common'
 import { downloadBlob, downloadCsv, formatMoney } from '@/utils/format'
 import EChart from '@/components/charts/EChart.vue'
 
 interface Report {
   summary: { label: string; value: number; format: string }[]
   months: string[]
   sales: number[]
   costs: number[]
   categories: { name: string; value: number }[]
   customerTop: { name: string; value: number }[]
   details: { month:string; orderCount:number; salesAmount:number; costAmount:number; grossProfit:number; grossMargin:number }[]
 }
-const query = reactive({ dateRange: [] as string[], customer: '', category: '', salesperson: '' })
+const query = reactive({ dateRange: [] as string[], customer: '', customerId: undefined as number | undefined, category: '', salespersonId: undefined as number | undefined })
+const customerText = ref('')
+const customerOptions = ref<OptionItem[]>([])
+const categoryOptions = ref<OptionItem[]>([])
+const salespersonOptions = ref<OptionItem[]>([])
+const lookupLoading = reactive({ customers: false, categories: false, salespersons: false })
+const lookupError = reactive({ customers: '', categories: '', salespersons: '' })
 const loading = ref(true)
 const exporting = ref(false)
 const error = ref('')
 const data = ref<Report | null>(null)
 const load = async () => {
   loading.value = true
   error.value = ''
   try { data.value = await apiAdapter.report(query) as Report }
   catch (exception) {
     data.value = null
     error.value = exception instanceof Error ? exception.message : '报表加载失败'
   } finally { loading.value = false }
 }
-const reset = () => { query.dateRange = []; query.customer = ''; query.category = ''; query.salesperson = ''; load() }
+const loadFilterLookup = async (key: 'categories' | 'salespersons') => {
+  lookupLoading[key] = true
+  lookupError[key] = ''
+  try {
+    const options = await loadLookup(key)
+    if (key === 'categories') categoryOptions.value = options
+    else salespersonOptions.value = options
+  } catch (exception) {
+    lookupError[key] = exception instanceof Error ? exception.message : '名称加载失败'
+  } finally { lookupLoading[key] = false }
+}
+const loadCustomers = async (keyword: string, callback: (options: OptionItem[]) => void) => {
+  lookupLoading.customers = true
+  lookupError.customers = ''
+  try {
+    customerOptions.value = await loadLookup('customers', keyword)
+    callback(customerOptions.value)
+  } catch (exception) {
+    lookupError.customers = exception instanceof Error ? exception.message : '名称加载失败'
+    callback([])
+  } finally { lookupLoading.customers = false }
+}
+const retryCustomers = () => { void loadCustomers(customerText.value, (options) => { customerOptions.value = options }) }
+const onCustomerInput = (value: string) => {
+  query.customer = value
+  query.customerId = undefined
+}
+const selectCustomer = (option: OptionItem) => {
+  customerText.value = option.label
+  query.customer = ''
+  query.customerId = Number(option.value)
+}
+const reset = () => {
+  query.dateRange = []
+  query.customer = ''
+  query.customerId = undefined
+  query.category = ''
+  query.salespersonId = undefined
+  customerText.value = ''
+  load()
+}
 const exportReport = async () => {
   if (apiAdapter.isMock) return downloadCsv('销售报表', data.value?.details ?? [])
   exporting.value = true
   try {
     const blob = await apiAdapter.export('reports', query)
     if (blob) downloadBlob('销售报表.xlsx', blob)
   } catch (exception) { ElMessage.error(exception instanceof Error ? exception.message : '报表导出失败') }
   finally { exporting.value = false }
 }
 const compactAxisAmount = (value: string | number) => {
@@ -54,38 +102,42 @@ const trendOption = computed<EChartsOption>(() => ({
     { name: '成本', type: 'line', data: data.value?.costs, smooth: true, itemStyle: { color: '#f59e0b' } },
   ],
 }))
 const ratioOption = computed<EChartsOption>(() => ({
   tooltip: { trigger: 'item' }, legend: { orient: 'vertical', right: 5, top: 'center', textStyle: { fontSize: 10 } },
   color: ['#5b8ff9', '#5ad8a6', '#f6bd16', '#7c5cfc', '#9ca3af'],
   series: [{ type: 'pie', radius: ['42%', '66%'], center: ['35%', '50%'], label: { show: false }, data: data.value?.categories }],
 }))
 const categoryOption = computed<EChartsOption>(() => ({ tooltip:{trigger:'axis'}, grid:{left:10,right:10,bottom:8,containLabel:true}, xAxis:{type:'category',data:data.value?.categories.map(item=>item.name),axisLabel:{fontSize:10,interval:0}}, yAxis:{type:'value',splitLine:{lineStyle:{color:'#eef1f5'}}}, series:[{type:'bar',data:data.value?.categories.map(item=>item.value),itemStyle:{color:'#21b890',borderRadius:[3,3,0,0]}}] }))
 const customerOption = computed<EChartsOption>(() => ({ tooltip:{trigger:'axis'}, grid:{left:12,right:14,bottom:8,containLabel:true}, xAxis:{type:'value',axisLabel:{formatter:compactAxisAmount},splitLine:{lineStyle:{color:'#eef1f5'}}}, yAxis:{type:'category',inverse:true,data:data.value?.customerTop.map(item=>item.name),axisLabel:{fontSize:9,width:90,overflow:'truncate'}}, series:[{type:'bar',data:data.value?.customerTop.map(item=>item.value),itemStyle:{color:'#7c5cfc',borderRadius:[0,3,3,0]}}] }))
-onMounted(load)
+onMounted(() => {
+  void load()
+  void loadFilterLookup('categories')
+  void loadFilterLookup('salespersons')
+})
 </script>
 
 <template>
   <section v-loading="loading" class="report-page erp-card">
     <div class="filters">
       <el-date-picker v-model="query.dateRange" type="daterange" value-format="YYYY-MM-DD" start-placeholder="开始日期" end-placeholder="结束日期" />
-      <el-input v-model="query.customer" placeholder="客户名称" clearable />
-      <el-select v-model="query.category" aria-label="产品分类" placeholder="产品分类" clearable><el-option v-for="category in ['电子产品','机械设备','办公用品','原材料']" :key="category" :label="category" :value="category" /></el-select>
-      <el-select v-model="query.salesperson" aria-label="销售人员" placeholder="销售人员" clearable><el-option label="张管理员" value="张管理员" /></el-select>
+      <div class="lookup-filter"><el-autocomplete v-model="customerText" :fetch-suggestions="loadCustomers" value-key="label" placeholder="客户名称" clearable :loading="lookupLoading.customers" @input="onCustomerInput" @select="selectCustomer" /><div v-if="lookupError.customers" class="lookup-error"><span>名称加载失败</span><el-button link type="primary" @click="retryCustomers">重试</el-button></div></div>
+      <div class="lookup-filter"><el-select v-model="query.category" aria-label="产品分类" placeholder="产品分类" clearable :loading="lookupLoading.categories"><el-option v-for="category in categoryOptions" :key="category.value" :label="category.label" :value="category.value" :disabled="category.disabled" /></el-select><div v-if="lookupError.categories" class="lookup-error"><span>名称加载失败</span><el-button link type="primary" @click="loadFilterLookup('categories')">重试</el-button></div></div>
+      <div class="lookup-filter"><el-select v-model="query.salespersonId" aria-label="销售人员" placeholder="销售人员" clearable :loading="lookupLoading.salespersons"><el-option v-for="salesperson in salespersonOptions" :key="salesperson.value" :label="salesperson.label" :value="salesperson.value" :disabled="salesperson.disabled" /></el-select><div v-if="lookupError.salespersons" class="lookup-error"><span>名称加载失败</span><el-button link type="primary" @click="loadFilterLookup('salespersons')">重试</el-button></div></div>
       <el-button type="primary" :icon="Search" :loading="loading" @click="load">查询</el-button><el-button :icon="Refresh" @click="reset">重置</el-button><el-button :icon="Download" :loading="exporting" @click="exportReport">导出</el-button>
     </div>
     <el-alert v-if="error" class="report-error" :title="error" type="error" show-icon :closable="false"><el-button size="small" @click="load">重新加载</el-button></el-alert>
     <template v-if="data">
       <div class="report-kpis"><div v-for="item in data.summary" :key="item.label"><span>{{ item.label }}</span><strong>{{ item.format === 'money' ? formatMoney(item.value) : `${item.value}%` }}</strong></div></div>
       <div class="report-charts"><article><h2>月度销售趋势</h2><EChart :option="trendOption" label="月度销售额与成本趋势组合图" /></article><article><h2>产品销售占比</h2><EChart :option="ratioOption" label="各产品类别销售占比环形图" /></article><article><h2>产品分类销售</h2><EChart :option="categoryOption" label="各产品类别销售额柱状图" /></article><article><h2>客户销售 Top10</h2><EChart :option="customerOption" label="客户销售额排名横向柱状图" /></article></div>
       <div class="report-table"><h2>销售明细</h2><el-table :data="data.details"><el-table-column prop="month" label="月份"/><el-table-column prop="orderCount" label="销售订单数"/><el-table-column label="销售金额"><template #default="{row}">{{formatMoney(row.salesAmount)}}</template></el-table-column><el-table-column label="成本金额"><template #default="{row}">{{formatMoney(row.costAmount)}}</template></el-table-column><el-table-column label="毛利额"><template #default="{row}">{{formatMoney(row.grossProfit)}}</template></el-table-column><el-table-column label="毛利率"><template #default="{row}">{{row.grossMargin}}%</template></el-table-column></el-table></div>
     </template>
   </section>
 </template>
 
 <style scoped>
-.report-page { width: 100%; min-width: 0; min-height: calc(100vh - 104px); overflow: hidden; } .filters { display: flex; gap: 10px; align-items: center; padding: 18px; border-bottom: 1px solid var(--erp-border); } .filters .el-input, .filters .el-select { width: 150px; }
+  .report-page { width: 100%; min-width: 0; min-height: calc(100vh - 104px); overflow: hidden; } .filters { display: flex; gap: 10px; align-items: center; padding: 18px; border-bottom: 1px solid var(--erp-border); } .lookup-filter, .lookup-filter :deep(.el-autocomplete), .filters .el-select { width: 150px; } .lookup-error { display:flex; align-items:center; gap:4px; margin-top:4px; color:#f56c6c; font-size:12px; } .lookup-error :deep(.el-button) { height:auto; padding:0; }
 .report-error { margin: 16px; width: auto; }
 .report-kpis { display: grid; grid-template-columns: repeat(4, 1fr); border-bottom: 1px solid var(--erp-border); } .report-kpis div { height: 112px; display: flex; flex-direction: column; justify-content: center; gap: 10px; padding: 0 24px; border-right: 1px solid var(--erp-border); } .report-kpis span { color: var(--erp-secondary); font-size: 13px; } .report-kpis strong { font-size: 25px; }
 .report-charts { display: grid; grid-template-columns: minmax(0, 1.5fr) minmax(0, 1fr); gap: 16px; padding: 16px; background: #f8fafc; } .report-charts article { min-width: 0; height: 340px; padding: 0 16px 16px; overflow: hidden; background: #fff; border: 1px solid var(--erp-border); border-radius: 8px; } .report-charts h2,.report-table h2 { height: 50px; margin: 0; display: flex; align-items:center; font-size:14px; } .report-charts :deep(.echart-root) { height: 270px; } .report-table { min-width: 0; margin:0 16px 16px; padding:0 16px 16px; overflow-x: auto; background:#fff; border:1px solid var(--erp-border); border-radius:8px; } .report-table :deep(.el-table) { min-width: 760px; } .report-table :deep(.cell) { white-space: nowrap; }
 @media (max-width: 900px) { .filters { flex-wrap: wrap; } .filters > * { width: calc(50% - 5px) !important; margin: 0; } .report-kpis { grid-template-columns: repeat(2, minmax(0, 1fr)); } .report-kpis div { min-width: 0; height: 88px; padding: 0 12px; overflow: visible; } .report-kpis strong { font-size: 21px; white-space: nowrap; } .report-charts { grid-template-columns: minmax(0, 1fr); padding: 10px; } .report-charts article { height: 300px; } .report-charts :deep(.echart-root) { height: 240px; } .report-table { margin: 0 10px 10px; padding: 0 10px 10px; } }
 </style>
```

### erp-web\src\mock\service.ts

```diff
warning: in the working copy of 'E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\pre-task-5\erp-web\src\mock\service.ts', LF will be replaced by CRLF the next time Git touches it
warning: in the working copy of 'E:\erp-houtai-management-system\erp-web\src\mock\service.ts', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-5\\erp-web\\src\\mock\\service.ts" "b/E:\\erp-houtai-management-system\\erp-web\\src\\mock\\service.ts"
index 7ea696e..eaff71f 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-5\\erp-web\\src\\mock\\service.ts"
+++ "b/E:\\erp-houtai-management-system\\erp-web\\src\\mock\\service.ts"
@@ -1,27 +1,88 @@
-import type { BusinessRecord, PageQuery, PageResult } from '@/types/common'
+import type { BusinessRecord, LookupKey, OptionItem, PageQuery, PageResult } from '@/types/common'
 import { createSeedData, dashboardData, reportData } from './seed'
 
 let database = createSeedData()
 
 export const resetMockData = () => {
   database = createSeedData()
 }
 
 const clone = <T>(value: T): T => structuredClone(value)
 const wait = <T>(value: T) => new Promise<T>((resolve) => setTimeout(() => resolve(clone(value)), 120))
 const getRows = (module: string) => {
   const rows = database[module]
   if (!rows) throw new Error(`未知业务模块：${module}`)
   return rows
 }
 
+const includesKeyword = (option: OptionItem, keyword: string) =>
+  !keyword || [option.label, option.code].some((value) => String(value ?? '').toLowerCase().includes(keyword))
+
+const sortOptions = (options: OptionItem[], keyword?: string) => {
+  const term = keyword?.trim().toLowerCase() ?? ''
+  return options
+    .filter((option) => includesKeyword(option, term))
+    .sort((left, right) => {
+      const leftExact = term && [left.label, left.code].some((value) => String(value ?? '').toLowerCase() === term) ? 0 : 1
+      const rightExact = term && [right.label, right.code].some((value) => String(value ?? '').toLowerCase() === term) ? 0 : 1
+      return leftExact - rightExact || left.label.localeCompare(right.label, 'zh-CN')
+    })
+    .slice(0, 100)
+}
+
+const uniqueOptions = (options: OptionItem[]) => [...new Map(options.map((option) => [String(option.value), option])).values()]
+
+const lookupOptions = (key: LookupKey, keyword?: string): OptionItem[] => {
+  if (key === 'customers') return sortOptions(getRows('customers')
+    .filter((row) => row.status === 'ACTIVE')
+    .map((row) => ({ value: row.id, label: String(row.customerName), code: String(row.customerCode), disabled: false })), keyword)
+  if (key === 'suppliers') return sortOptions(getRows('suppliers')
+    .filter((row) => row.status === 'ACTIVE')
+    .map((row) => ({ value: row.id, label: String(row.supplierName), code: String(row.supplierCode), disabled: false })), keyword)
+  if (key === 'products') return sortOptions(getRows('inventory').map((row) => ({
+    value: row.id,
+    label: String(row.productName),
+    code: String(row.sku),
+    unitCost: Number(row.unitCost ?? 0),
+    availableQuantity: Number(row.availableQuantity ?? 0),
+    category: String(row.category ?? ''),
+    disabled: Number(row.availableQuantity ?? 0) <= 0,
+  })), keyword)
+  if (key === 'roles') return sortOptions(uniqueOptions(getRows('users').map((row) => ({
+    value: Number(row.roleId), label: String(row.roleName), code: String(row.roleCode), disabled: false,
+  }))), keyword)
+  if (key === 'departments') return sortOptions(uniqueOptions(getRows('users').map((row) => ({
+    value: Number(row.departmentId), label: String(row.departmentName), disabled: false,
+  }))), keyword)
+  if (key === 'categories') return sortOptions(uniqueOptions(getRows('inventory')
+    .map((row) => String(row.category ?? '').trim())
+    .filter(Boolean)
+    .map((category) => ({ value: category, label: category }))), keyword)
+  return sortOptions(getRows('users')
+    .filter((row) => row.status === 'ACTIVE')
+    .map((row) => ({ value: row.id, label: String(row.realName), code: String(row.username), disabled: false })), keyword)
+}
+
+const lookupLabel = (key: LookupKey, value: unknown) =>
+  lookupOptions(key).find((option) => option.value === value)?.label
+
+const syncReferenceLabels = (module: string, row: BusinessRecord) => {
+  if (module === 'sales') row.customerName = lookupLabel('customers', row.customerId) ?? String(row.customerName ?? '未知客户')
+  if (module === 'purchase') row.supplierName = lookupLabel('suppliers', row.supplierId) ?? String(row.supplierName ?? '未知供应商')
+  if (module === 'users') {
+    row.departmentName = lookupLabel('departments', row.departmentId) ?? String(row.departmentName ?? '')
+    row.roleName = lookupLabel('roles', row.roleId) ?? String(row.roleName ?? '')
+    row.roleCode = lookupOptions('roles').find((option) => option.value === row.roleId)?.code ?? row.roleCode
+  }
+}
+
 const containsKeyword = (row: BusinessRecord, keyword: string) =>
   Object.values(row).some((value) => String(value ?? '').toLowerCase().includes(keyword.toLowerCase()))
 
 const rowDate = (row: BusinessRecord) =>
   String(row.orderDate ?? row.plannedStartDate ?? row.dueDate ?? row.createdAt ?? '')
 
 const recalculateStockStatus = (row: BusinessRecord) => {
   const available = Number(row.availableQuantity)
   const threshold = Number(row.warningThreshold)
   row.status = available <= 0 ? 'OUT_OF_STOCK' : available <= threshold ? 'WARNING' : 'NORMAL'
@@ -32,20 +93,24 @@ const sequence = (module: string) => String(getRows(module).length + 1).padStart
 const createDefaults: Record<string, () => Record<string, unknown>> = {
   sales: () => ({ orderNo: `SO202406${sequence('sales')}`, status: 'PENDING_REVIEW' }),
   purchase: () => ({ orderNo: `PO202406${sequence('purchase')}`, status: 'PENDING_REVIEW' }),
   production: () => ({ orderNo: `MO202406${sequence('production')}`, status: 'PENDING' }),
   customers: () => ({ customerCode: `C${sequence('customers')}`, status: 'ACTIVE' }),
   suppliers: () => ({ supplierCode: `S${sequence('suppliers')}`, status: 'ACTIVE' }),
   users: () => ({ status: 'ACTIVE' }),
 }
 
 export const mockService = {
+  async lookup(key: LookupKey, keyword?: string): Promise<OptionItem[]> {
+    return wait(lookupOptions(key, keyword))
+  },
+
   async list(module: string, query: PageQuery): Promise<PageResult<BusinessRecord>> {
     let rows = [...getRows(module)]
     const excluded = new Set(['page', 'pageSize', 'keyword', 'status', 'startDate', 'endDate'])
     if (query.keyword) rows = rows.filter((row) => containsKeyword(row, String(query.keyword)))
     if (query.status) rows = rows.filter((row) => row.status === query.status)
     if (query.startDate) rows = rows.filter((row) => rowDate(row) >= String(query.startDate))
     if (query.endDate) rows = rows.filter((row) => rowDate(row) <= String(query.endDate))
     Object.entries(query).forEach(([key, value]) => {
       if (excluded.has(key) || value === '' || value == null) return
       rows = rows.filter((row) => String(row[key] ?? '').toLowerCase().includes(String(value).toLowerCase()))
@@ -59,38 +124,36 @@ export const mockService = {
   async get(module: string, id: number) {
     const row = getRows(module).find((item) => item.id === id)
     if (!row) throw new Error('记录不存在或已被删除')
     return wait(row)
   },
 
   async create(module: string, payload: Record<string, unknown>) {
     const rows = getRows(module)
     const id = Math.max(0, ...rows.map((row) => row.id)) + 1
     const row = { id, ...(createDefaults[module]?.() ?? {}), ...clone(payload) } as BusinessRecord
-    if (module === 'sales') row.customerName = ['北京科技有限公司','上海贸易有限公司','广州电子有限公司','深圳创新科技有限公司','杭州软件有限公司'][Number(row.customerId) - 1] ?? '未知客户'
+    syncReferenceLabels(module, row)
     if (module === 'sales' && Array.isArray(row.items)) row.totalAmount = (row.items as Record<string, number>[]).reduce((sum, item) => sum + item.quantity * item.unitPrice * item.discount / 100, 0)
-    if (module === 'purchase') row.supplierName = ['广州恒源贸易有限公司','深圳协创物料有限公司','上海华信贸易有限公司','北京金象有限公司','杭州新材料有限公司'][Number(row.supplierId) - 1] ?? '未知供应商'
     if (module === 'inventory') recalculateStockStatus(row)
     rows.unshift(row)
     return wait(row)
   },
 
   async update(module: string, id: number, payload: Record<string, unknown>) {
     const rows = getRows(module)
     const index = rows.findIndex((row) => row.id === id)
     if (index < 0) throw new Error('记录不存在或已被删除')
     rows[index] = { ...rows[index], ...clone(payload), id }
+    syncReferenceLabels(module, rows[index])
     if (module === 'sales') {
-      rows[index].customerName = ['北京科技有限公司','上海贸易有限公司','广州电子有限公司','深圳创新科技有限公司','杭州软件有限公司'][Number(rows[index].customerId) - 1] ?? rows[index].customerName
       if (Array.isArray(rows[index].items)) rows[index].totalAmount = (rows[index].items as Record<string, number>[]).reduce((sum, item) => sum + item.quantity * item.unitPrice * item.discount / 100, 0)
     }
-    if (module === 'purchase') rows[index].supplierName = ['广州恒源贸易有限公司','深圳协创物料有限公司','上海华信贸易有限公司','北京金象有限公司','杭州新材料有限公司'][Number(rows[index].supplierId) - 1] ?? rows[index].supplierName
     if (module === 'inventory') recalculateStockStatus(rows[index])
     return wait(rows[index])
   },
 
   async remove(module: string, id: number) {
     const rows = getRows(module)
     const index = rows.findIndex((row) => row.id === id)
     if (index < 0) throw new Error('记录不存在或已被删除')
     rows.splice(index, 1)
     await wait(null)
@@ -149,22 +212,24 @@ export const mockService = {
 
   async report(query: Record<string, unknown> = {}) {
     const hasFilter = Object.values(query).some((value) => Array.isArray(value) ? value.length > 0 : value !== '' && value != null)
     if (!hasFilter) return wait(reportData)
 
     const dateRange = Array.isArray(query.dateRange) ? query.dateRange.map(String) : []
     const [startDate, endDate] = dateRange
     const rows = getRows('sales').filter((row) => {
       if (startDate && String(row.orderDate) < startDate) return false
       if (endDate && String(row.orderDate) > endDate) return false
+      if (query.customerId != null && Number(row.customerId) !== Number(query.customerId)) return false
       if (query.customer && !String(row.customerName).includes(String(query.customer))) return false
       if (query.category && row.category !== query.category) return false
+      if (query.salespersonId != null && Number(row.salespersonId) !== Number(query.salespersonId)) return false
       if (query.salesperson && row.salesperson !== query.salesperson) return false
       return true
     })
     const grouped = new Map<string, BusinessRecord[]>()
     rows.forEach((row) => {
       const month = String(row.orderDate).slice(0, 7)
       grouped.set(month, [...(grouped.get(month) ?? []), row])
     })
     const details = [...grouped.entries()].sort(([left], [right]) => right.localeCompare(left)).map(([month, records]) => {
       const salesAmount = records.reduce((sum, row) => sum + Number(row.totalAmount), 0)
```

### erp-web\src\mock\seed.ts

```diff
warning: in the working copy of 'E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\pre-task-5\erp-web\src\mock\seed.ts', LF will be replaced by CRLF the next time Git touches it
warning: in the working copy of 'E:\erp-houtai-management-system\erp-web\src\mock\seed.ts', LF will be replaced by CRLF the next time Git touches it
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-5\\erp-web\\src\\mock\\seed.ts" "b/E:\\erp-houtai-management-system\\erp-web\\src\\mock\\seed.ts"
index b384e5e..4d6373c 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-5\\erp-web\\src\\mock\\seed.ts"
+++ "b/E:\\erp-houtai-management-system\\erp-web\\src\\mock\\seed.ts"
@@ -24,43 +24,53 @@ const products = [
   ['电子元器件A', '电子元器件', '型号A-01', '个'],
   ['机械零部件B', '机械零件', '型号B-02', '个'],
   ['办公用品C', '办公用品', '型号C-03', '盒'],
   ['原材料D', '原材料', '型号D-04', '吨'],
   ['电子元器件E', '电子元器件', '型号E-05', '个'],
   ['包装材料F', '包装材料', '型号F-06', '箱'],
   ['机械零部件G', '机械零件', '型号G-07', '个'],
 ]
 
 const contacts = ['张三', '李四', '王五', '赵六', '孙七', '周八', '吴九']
-const roles = ['销售经理', '销售主管', '采购经理', '仓库主管', '生产主管', '财务主管', '系统管理员']
+const roles = [
+  { code: 'SUPER_ADMIN', label: '系统管理员' },
+  { code: 'SALES_MANAGER', label: '销售经理' },
+  { code: 'PURCHASE_MANAGER', label: '采购经理' },
+  { code: 'WAREHOUSE_MANAGER', label: '仓库主管' },
+  { code: 'PRODUCTION_MANAGER', label: '生产主管' },
+  { code: 'FINANCE_MANAGER', label: '财务主管' },
+  { code: 'REPORT_VIEWER', label: '报表查看员' },
+]
 const departments = ['销售部', '采购部', '仓储部', '生产部', '财务部', '管理部']
 const isoDate = (offset: number) => `2024-${String(6 - Math.floor(offset / 26)).padStart(2, '0')}-${String(1 + (offset % 26)).padStart(2, '0')}`
 
 export const createSeedData = (): Record<string, BusinessRecord[]> => {
   const salesStatuses = ['PENDING_REVIEW', 'APPROVED', 'PENDING_SHIP', 'SHIPPED', 'COMPLETED', 'CANCELLED']
   const purchaseStatuses = ['PENDING_REVIEW', 'APPROVED', 'PENDING_RECEIVE', 'RECEIVED', 'COMPLETED']
   const productionStatuses = ['PENDING', 'IN_PROGRESS', 'PAUSED', 'COMPLETED', 'CANCELLED']
   const receivableStatuses = ['UNPAID', 'PARTIAL', 'PAID', 'OVERDUE']
 
   return {
     sales: Array.from({ length: 42 }, (_, i) => ({
       id: i + 1,
       orderNo: `SO202406${String(i + 1).padStart(4, '0')}`,
       customerId: (i % customers.length) + 1,
       customerName: customers[i % customers.length],
       totalAmount: [23456, 45678, 12345, 67890, 34567, 56789, 78901][i % 7] + i * 18,
       orderDate: isoDate(i),
       deliveryDate: isoDate(i + 9),
       status: salesStatuses[i % salesStatuses.length],
+      itemId: (i % products.length) + 1,
       productName: products[i % products.length][0],
       category: products[i % products.length][1],
       salesperson: i % 3 === 0 ? '张管理员' : i % 3 === 1 ? '张三' : '李四',
+      salespersonId: (i % 3) + 1,
       quantity: 20 + i,
       unitPrice: 680 + i * 5,
       discount: 100,
       remark: i % 3 === 0 ? '优先安排交付' : '',
     })),
     purchase: Array.from({ length: 37 }, (_, i) => ({
       id: i + 1,
       orderNo: `PO202406${String(i + 1).padStart(4, '0')}`,
       supplierId: (i % suppliers.length) + 1,
       supplierName: suppliers[i % suppliers.length],
@@ -74,20 +84,21 @@ export const createSeedData = (): Record<string, BusinessRecord[]> => {
       const quantity = [45, 68, 120, 30, 25, 200, 55][i % 7]
       const availableQuantity = [40, 65, 115, 25, 20, 198, 50][i % 7]
       const warningThreshold = i % 5 === 0 ? 45 : i % 5 === 1 ? 70 : 20
       return {
         id: i + 1,
         sku: `P${String(i + 1001)}`,
         productName: products[i % products.length][0],
         category: products[i % products.length][1],
         specification: products[i % products.length][2],
         unit: products[i % products.length][3],
+        unitCost: [680, 1200, 98, 6800, 806.5, 245, 1350][i % products.length],
         quantity,
         availableQuantity,
         warningThreshold,
         status: availableQuantity <= 0 ? 'OUT_OF_STOCK' : availableQuantity <= warningThreshold ? 'WARNING' : 'NORMAL',
       }
     }),
     production: Array.from({ length: 28 }, (_, i) => ({
       id: i + 1,
       orderNo: `MO202406${String(i + 1).padStart(4, '0')}`,
       productName: `产品${String.fromCharCode(65 + (i % 7))}`,
@@ -128,31 +139,38 @@ export const createSeedData = (): Record<string, BusinessRecord[]> => {
       id: i + 1,
       supplierCode: `S${String(i + 1).padStart(4, '0')}`,
       supplierName: suppliers[i % suppliers.length],
       supplierType: ['原材料供应商', '设备供应商', '服务供应商'][i % 3],
       contactName: contacts[(i + 2) % contacts.length],
       phone: `136${String(20000000 + i * 6151).slice(-8)}`,
       status: i % 11 === 10 ? 'DISABLED' : 'ACTIVE',
       address: ['广州市白云区', '深圳市南山区', '苏州市工业园区'][i % 3],
       remark: '',
     })),
-    users: Array.from({ length: 36 }, (_, i) => ({
-      id: i + 1,
-      username: i === 0 ? 'admin' : ['zhangsan', 'lisi', 'wangwu', 'zhaoliu', 'sunqi', 'zhouba'][i % 6] + (i > 6 ? i : ''),
-      realName: i === 0 ? '张管理员' : contacts[i % contacts.length],
-      role: i === 0 ? '系统管理员' : roles[i % roles.length],
-      phone: `138${String(30000000 + i * 3571).slice(-8)}`,
-      department: departments[i % departments.length],
-      deptId: (i % departments.length) + 1,
-      status: i % 12 === 11 ? 'DISABLED' : 'ACTIVE',
-      lastLoginAt: `2024-06-${String(1 + (i % 26)).padStart(2, '0')} 09:30:00`,
-    })),
+    users: Array.from({ length: 36 }, (_, i) => {
+      const role = i === 0 ? roles[0] : roles[i % roles.length]
+      const departmentId = (i % departments.length) + 1
+      const departmentName = departments[i % departments.length]
+      return {
+        id: i + 1,
+        username: i === 0 ? 'admin' : ['zhangsan', 'lisi', 'wangwu', 'zhaoliu', 'sunqi', 'zhouba'][i % 6] + (i > 6 ? i : ''),
+        realName: i === 0 ? '张管理员' : contacts[i % contacts.length],
+        roleId: roles.findIndex((item) => item.code === role.code) + 1,
+        roleCode: role.code,
+        roleName: role.label,
+        phone: `138${String(30000000 + i * 3571).slice(-8)}`,
+        departmentId,
+        departmentName,
+        status: i % 12 === 11 ? 'DISABLED' : 'ACTIVE',
+        lastLoginAt: `2024-06-${String(1 + (i % 26)).padStart(2, '0')} 09:30:00`,
+      }
+    }),
   }
 }
 
 export const dashboardData = {
   summary: [
     { key: 'salesOrderAmount', label: '销售订单金额', value: 1234567, change: 12.5, icon: 'ShoppingCart', color: '#4c8dff' },
     { key: 'purchaseOrderAmount', label: '采购订单金额', value: 890123, change: -3.2, icon: 'ShoppingBag', color: '#21b890' },
     { key: 'inventoryValue', label: '库存总价值', value: 2345678, change: 8.1, icon: 'Box', color: '#7c5cfc' },
     { key: 'receivableAmount', label: '应收账款', value: 456789, change: 15.3, icon: 'Wallet', color: '#f59e0b' },
     { key: 'payableAmount', label: '应付账款', value: 321456, change: -2.1, icon: 'CreditCard', color: '#ef5b63' },
```

### erp-web\tests\mock-service.test.ts

```diff
warning: in the working copy of 'E:\erp-houtai-management-system\.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2\pre-task-5\erp-web\tests\mock-service.test.ts', LF will be replaced by CRLF the next time Git touches it
warning: in the working copy of 'E:\erp-houtai-management-system\erp-web\tests\mock-service.test.ts', LF will be replaced by CRLF the next time Git touches it
```

## New Files

### erp-web\src\api\lookups.ts

```text
import { mockService } from '@/mock/service'
import type { LookupKey, OptionItem } from '@/types/common'
import request from '@/utils/request'

export type { LookupKey }

const isMock = import.meta.env.VITE_USE_MOCK !== 'false'

export async function loadLookup(key: LookupKey, keyword?: string): Promise<OptionItem[]> {
  if (isMock) return mockService.lookup(key, keyword)
  return request.get(`/lookups/${key}`, { params: keyword?.trim() ? { keyword: keyword.trim() } : undefined }) as Promise<OptionItem[]>
}
```

### erp-web\src\composables\useLookupOptions.ts

```text
import { reactive } from 'vue'
import { loadLookup } from '@/api/lookups'
import type { LookupKey, OptionItem } from '@/types/common'

export interface LookupState {
  loading: boolean
  error: string
  options: OptionItem[]
}

const emptyState = (): LookupState => ({ loading: false, error: '', options: [] })

export const useLookupOptions = () => {
  const states = reactive<Partial<Record<LookupKey, LookupState>>>({})
  const pending = new Map<LookupKey, Promise<OptionItem[]>>()

  const stateFor = (key: LookupKey) => {
    if (!states[key]) states[key] = emptyState()
    return states[key]
  }
  const load = (key: LookupKey) => {
    const current = pending.get(key)
    if (current) return current

    const state = stateFor(key)
    state.loading = true
    state.error = ''
    const request = loadLookup(key)
      .then((options) => {
        state.options = options
        return options
      })
      .catch((error: unknown) => {
        state.options = []
        state.error = error instanceof Error ? error.message : '名称加载失败'
        return []
      })
      .finally(() => { state.loading = false })
    pending.set(key, request)
    return request
  }

  const retry = (key: LookupKey) => {
    pending.delete(key)
    return load(key)
  }

  const reset = () => {
    pending.clear()
    Object.keys(states).forEach((key) => delete states[key as LookupKey])
  }

  return { stateFor, load, retry, reset }
}
```

### erp-web\tests\lookups.test.ts

```text
import { describe, expect, it } from 'vitest'
import { mockService, resetMockData } from '@/mock/service'
import { purchaseConfig, salesConfig, userConfig } from '@/views/pageConfigs'

const formField = (fields: typeof salesConfig.formFields, key: string) => {
  const field = fields.find((item) => item.key === key)
  if (!field) throw new Error(`Missing field: ${key}`)
  return field
}

describe('lookup-driven form configuration', () => {
  it('declares sales customers, purchase suppliers, and user role/department as lookups', () => {
    expect(formField(salesConfig.formFields, 'customerId')).toMatchObject({ lookup: 'customers' })
    expect(formField(salesConfig.formFields, 'customerId').options).toBeUndefined()
    expect(formField(purchaseConfig.formFields, 'supplierId')).toMatchObject({ lookup: 'suppliers' })
    expect(formField(purchaseConfig.formFields, 'supplierId').options).toBeUndefined()
    expect(formField(userConfig.formFields, 'roleId')).toMatchObject({ lookup: 'roles' })
    expect(formField(userConfig.formFields, 'roleId').options).toBeUndefined()
    expect(formField(userConfig.formFields, 'departmentId')).toMatchObject({ lookup: 'departments' })
    expect(formField(userConfig.formFields, 'departmentId').options).toBeUndefined()
  })

  it('derives mock role lookup values from seed data and includes REPORT_VIEWER', async () => {
    resetMockData()
    const lookup = mockService as unknown as { lookup: (key: 'roles') => Promise<{ value: number; label: string; code?: string; disabled?: boolean }[]> }

    await expect(lookup.lookup('roles')).resolves.toContainEqual(expect.objectContaining({
      value: expect.any(Number),
      code: 'REPORT_VIEWER',
      disabled: false,
    }))
  })
})
```

### erp-web\tests\record-drawer.test.ts

```text
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import ElementPlus from 'element-plus'
import RecordDrawer from '@/components/common/RecordDrawer.vue'
import { salesConfig } from '@/views/pageConfigs'
import { loadLookup } from '@/api/lookups'

vi.mock('@/api/lookups', () => ({ loadLookup: vi.fn() }))

const lookup = vi.mocked(loadLookup)

const mountDrawer = () => mount(RecordDrawer, {
  attachTo: document.body,
  props: {
    modelValue: true,
    title: '销售订单',
    mode: 'create',
    fields: salesConfig.formFields,
    orderItems: true,
  },
  global: { plugins: [ElementPlus] },
})

describe('RecordDrawer lookup loading', () => {
  beforeEach(() => {
    lookup.mockReset()
    lookup.mockImplementation(async (key) => key === 'products'
      ? [{ value: 9, label: '动态商品', code: 'P0009', unitCost: 120, availableQuantity: 8, category: '电子元器件', disabled: false }]
      : [{ value: 7, label: '动态客户', code: 'C0007', disabled: false }])
  })

  afterEach(() => {
    vi.restoreAllMocks()
    document.body.replaceChildren()
  })

  it('loads customers and products each time a new sales drawer opens', async () => {
    const wrapper = mountDrawer()
    await flushPromises()

    expect(lookup).toHaveBeenCalledWith('customers')
    expect(lookup).toHaveBeenCalledWith('products')
    const selects = wrapper.findAll('.el-select')
    await selects[0].trigger('click')
    await flushPromises()
    expect(document.body.textContent).toContain('动态客户')
    await selects[1].trigger('click')
    await flushPromises()
    expect(document.body.textContent).toContain('动态商品')
    await wrapper.setProps({ modelValue: false })
    await wrapper.setProps({ modelValue: true })
    await flushPromises()
    expect(lookup).toHaveBeenCalledTimes(4)
    wrapper.unmount()
  })

  it('shows a field-level retry after lookup failure and never emits an empty required ID', async () => {
    let customerAttempts = 0
    lookup.mockImplementation(async (key) => {
      if (key === 'customers' && customerAttempts++ === 0) throw new Error('lookup unavailable')
      return key === 'products'
        ? [{ value: 9, label: '动态商品', code: 'P0009', unitCost: 120, availableQuantity: 8, category: '电子元器件', disabled: false }]
        : [{ value: 7, label: '动态客户', code: 'C0007', disabled: false }]
    })
    const wrapper = mountDrawer()
    await flushPromises()

    expect(wrapper.text()).toContain('名称加载失败')
    const retry = wrapper.findAll('button').find((button) => button.text() === '重试')
    expect(retry).toBeTruthy()
    await retry?.trigger('click')
    await flushPromises()
    expect(lookup).toHaveBeenCalledWith('customers')
    expect(wrapper.text()).not.toContain('名称加载失败')
    const save = wrapper.findAll('button').find((button) => button.text() === '保存')
    await save?.trigger('click')
    await flushPromises()
    expect(wrapper.emitted('submit')).toBeUndefined()
    wrapper.unmount()
  })

  it('never exposes a raw lookup ID in view mode when its name cannot load', async () => {
    lookup.mockRejectedValue(new Error('lookup unavailable'))
    const wrapper = mount(RecordDrawer, {
      attachTo: document.body,
      props: {
        modelValue: true,
        title: '销售订单',
        mode: 'view',
        fields: salesConfig.formFields,
        record: { id: 1, customerId: 42 },
      },
      global: { plugins: [ElementPlus] },
    })
    await flushPromises()

    expect(wrapper.text()).toContain('名称加载失败')
    expect(wrapper.text()).not.toContain('42')
    wrapper.unmount()
  })

  it('keeps an inactive referenced customer visible as a disabled local option while editing', async () => {
    lookup.mockResolvedValue([])
    const wrapper = mount(RecordDrawer, {
      attachTo: document.body,
      props: {
        modelValue: true,
        title: '销售订单',
        mode: 'edit',
        fields: salesConfig.formFields,
        record: { id: 1, customerId: 42, customerName: '已停用客户' },
      },
      global: { plugins: [ElementPlus] },
    })
    await flushPromises()

    await wrapper.find('.el-select').trigger('click')
    await flushPromises()
    const disabledOption = [...document.querySelectorAll('.el-select-dropdown__item')]
      .find((option) => option.classList.contains('is-disabled') && option.textContent?.includes('已停用客户'))
    expect(disabledOption).toBeTruthy()
    wrapper.unmount()
  })
})
```
