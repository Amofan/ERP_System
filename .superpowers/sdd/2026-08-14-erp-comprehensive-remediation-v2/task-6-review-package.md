# Task 6 Review Package

## Inputs

- Brief: `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-6-brief.md`
- Report: `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-6-report.md`
- RED evidence: `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-6-red-proof.log`
- GREEN evidence: `.superpowers/sdd/2026-08-14-erp-comprehensive-remediation-v2/task-6-green-proof.log`

## Controller Verification

- Targeted Vitest: 4 files, 27/27 passed.
- Final full Vitest: 8 files, 36/36 passed.
- Final `npx vue-tsc -b --pretty false`: exit 0.
- Final `npm run build`: exit 0; existing Rollup annotation and chunk-size warnings only.
- Final Mock `npx playwright test e2e/erp.spec.ts`: 4/4 passed.

## Binding Constraints

- Frontend validation must block invalid submissions before adapter calls and must align with backend numeric, date, phone, status, inventory, and receivable rules.
- `pageConfigs.ts` and Mock must consume one state matrix; components and Mock may not carry independent copies.
- Sales/purchase/production edit, delete, and workflow action visibility must match the frozen Task 0 matrix for every state.
- Receivable amount must be 0.01 through outstanding amount with precision 2; inventory quantity must be a positive integer; double submission must be blocked.
- Production search must include `RELEASED` with label `已下达`.
- Failure paths must not mutate Mock records.
- No persistent database, Docker rebuild, migration/DDL, deployment, credential, or remote-state operation is allowed.

## Existing File Diffs


### erp-web\src\types\common.ts

`diff
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-6\\erp-web\\src\\types\\common.ts" "b/E:\\erp-houtai-management-system\\erp-web\\src\\types\\common.ts"
index b5c9c8d..149a82e 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-6\\erp-web\\src\\types\\common.ts"
+++ "b/E:\\erp-houtai-management-system\\erp-web\\src\\types\\common.ts"
@@ -27,6 +27,15 @@ export interface PageQuery {
 
 export type BusinessRecord = Record<string, unknown> & { id: number }
 
+export type ValidationRule =
+  | { kind: 'required'; message: string }
+  | { kind: 'positive'; min: number; precision?: number; message: string }
+  | { kind: 'phone'; message: string }
+  | { kind: 'dateAfterOrEqual'; otherKey: string; message: string }
+  | { kind: 'range'; min: number; max: number; message: string }
+
+export type RowPredicate = (row: BusinessRecord) => boolean
+
 export type FieldType = 'text' | 'select' | 'date' | 'dateRange' | 'number' | 'textarea'
 
 export interface OptionItem {
@@ -50,6 +59,7 @@ export interface FieldConfig {
   required?: boolean
   min?: number
   span?: number
+  validation?: ValidationRule[]
 }
 
 export interface ColumnConfig {
@@ -79,8 +89,8 @@ export interface BusinessPageConfig {
   canCreate?: boolean
   canExport?: boolean
   exportPermission?: string
-  canEdit?: boolean
-  canDelete?: boolean
+  canEdit?: boolean | RowPredicate
+  canDelete?: boolean | RowPredicate
   createPermission?: string
   updatePermission?: string
   deletePermission?: string
```

### erp-web\src\views\pageConfigs.ts

`diff
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-6\\erp-web\\src\\views\\pageConfigs.ts" "b/E:\\erp-houtai-management-system\\erp-web\\src\\views\\pageConfigs.ts"
index fcf75ee..e351370 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-6\\erp-web\\src\\views\\pageConfigs.ts"
+++ "b/E:\\erp-houtai-management-system\\erp-web\\src\\views\\pageConfigs.ts"
@@ -1,4 +1,5 @@
 import type { BusinessPageConfig, BusinessRecord, OptionItem } from '@/types/common'
+import { allowsState, stateMatrix, type StateMatrixModule } from '@/utils/stateMatrix'
 
 const activeOptions: OptionItem[] = [{ label: '正常', value: 'ACTIVE' }, { label: '停用', value: 'DISABLED' }]
 const commonText = (key: string, label: string, required = false) => ({ key, label, required })
@@ -6,9 +7,17 @@ const date = (key: string, label: string, required = false) => ({ key, label, ty
 const number = (key: string, label: string, required = false) => ({ key, label, type: 'number' as const, min: 0, required })
 const statusSearch = (options: OptionItem[]) => ({ key: 'status', label: '状态', type: 'select' as const, options, placeholder: '全部' })
 const is = (...statuses: string[]) => (row: BusinessRecord) => statuses.includes(String(row.status))
+const stateRule = (module: StateMatrixModule, operation: 'editable' | 'deletable') => (row: BusinessRecord) => allowsState(module, operation, row.status)
+const workflowActions = (module: StateMatrixModule, permission: string) => stateMatrix[module].actions.map((action) => ({
+  key: action.key,
+  label: action.label,
+  permission,
+  visible: (row: BusinessRecord) => action.from.includes(String(row.status)),
+}))
 
 export const salesConfig: BusinessPageConfig = {
   module: 'sales', title: '销售订单', canCreate: true, canExport: true, exportPermission: 'sales:order:list', createPermission: 'sales:order:create', updatePermission: 'sales:order:update', deletePermission: 'sales:order:delete',
+  canEdit: stateRule('sales', 'editable'), canDelete: stateRule('sales', 'deletable'),
   searchFields: [commonText('orderNo', '订单编号'), commonText('customerName', '客户名称'), statusSearch([
     { label: '待审核', value: 'PENDING_REVIEW' }, { label: '已审核', value: 'APPROVED' }, { label: '待发货', value: 'PENDING_SHIP' }, { label: '已发货', value: 'SHIPPED' }, { label: '已完成', value: 'COMPLETED' }, { label: '已取消', value: 'CANCELLED' },
   ]), { key: 'dateRange', label: '订单日期', type: 'dateRange' }],
@@ -17,15 +26,13 @@ export const salesConfig: BusinessPageConfig = {
     { key: 'totalAmount', label: '订单金额', minWidth: 115, format: 'money' }, { key: 'orderDate', label: '订单日期', minWidth: 105 },
     { key: 'deliveryDate', label: '交货日期', minWidth: 105 }, { key: 'status', label: '状态', minWidth: 90, format: 'status' },
   ],
-  formFields: [{ key: 'customerId', label: '客户', type: 'select', required: true, lookup: 'customers', displayKey: 'customerName' }, date('orderDate', '订单日期', true), date('deliveryDate', '交货日期', true), { key: 'remark', label: '备注', type: 'textarea', span: 24 }],
-  rowActions: [
-    { key: 'approve', label: '审核', permission: 'sales:order:approve', visible: is('PENDING_REVIEW') },
-    { key: 'ship', label: '发货', permission: 'sales:order:ship', visible: (row) => ['APPROVED', 'PENDING_SHIP'].includes(String(row.status)) },
-  ],
+  formFields: [{ key: 'customerId', label: '客户', type: 'select', required: true, lookup: 'customers', displayKey: 'customerName' }, date('orderDate', '订单日期', true), { ...date('deliveryDate', '交货日期', true), validation: [{ kind: 'dateAfterOrEqual' as const, otherKey: 'orderDate', message: '交货日期不得早于订单日期' }] }, { key: 'remark', label: '备注', type: 'textarea', span: 24 }],
+  rowActions: workflowActions('sales', 'sales:order:approve').map((action) => ({ ...action, permission: action.key === 'ship' ? 'sales:order:ship' : action.permission })),
 }
 
 export const purchaseConfig: BusinessPageConfig = {
   module: 'purchase', title: '采购订单', canCreate: true, canExport: true, exportPermission: 'purchase:order:list', createPermission: 'purchase:order:create', updatePermission: 'purchase:order:update', deletePermission: 'purchase:order:delete',
+  canEdit: stateRule('purchase', 'editable'), canDelete: stateRule('purchase', 'deletable'),
   searchFields: [commonText('orderNo', '订单编号'), commonText('supplierName', '供应商'), statusSearch([
     { label: '待审核', value: 'PENDING_REVIEW' }, { label: '已审核', value: 'APPROVED' }, { label: '待收货', value: 'PENDING_RECEIVE' }, { label: '已收货', value: 'RECEIVED' }, { label: '已完成', value: 'COMPLETED' },
   ]), { key: 'dateRange', label: '采购日期', type: 'dateRange' }],
@@ -34,11 +41,8 @@ export const purchaseConfig: BusinessPageConfig = {
     { key: 'totalAmount', label: '采购金额', minWidth: 115, format: 'money' }, { key: 'orderDate', label: '采购日期', minWidth: 105 },
     { key: 'expectedArrivalDate', label: '预计到货日', minWidth: 110 }, { key: 'status', label: '状态', minWidth: 90, format: 'status' },
   ],
-  formFields: [{ key: 'supplierId', label: '供应商', type: 'select', required: true, lookup: 'suppliers', displayKey: 'supplierName' }, number('totalAmount', '采购金额', true), date('orderDate', '采购日期', true), date('expectedArrivalDate', '预计到货日', true), { key: 'remark', label: '备注', type: 'textarea', span: 24 }],
-  rowActions: [
-    { key: 'approve', label: '审核', permission: 'purchase:order:approve', visible: is('PENDING_REVIEW') },
-    { key: 'receive', label: '收货', permission: 'purchase:order:receive', visible: is('APPROVED', 'PENDING_RECEIVE') },
-  ],
+  formFields: [{ key: 'supplierId', label: '供应商', type: 'select', required: true, lookup: 'suppliers', displayKey: 'supplierName' }, { ...number('totalAmount', '采购金额', true), validation: [{ kind: 'positive' as const, min: 0.01, precision: 2, message: '采购金额至少为 0.01，且最多两位小数' }] }, date('orderDate', '采购日期', true), { ...date('expectedArrivalDate', '预计到货日', true), validation: [{ kind: 'dateAfterOrEqual' as const, otherKey: 'orderDate', message: '预计到货日不得早于采购日期' }] }, { key: 'remark', label: '备注', type: 'textarea', span: 24 }],
+  rowActions: workflowActions('purchase', 'purchase:order:approve').map((action) => ({ ...action, permission: action.key === 'receive' ? 'purchase:order:receive' : action.permission })),
 }
 
 export const inventoryConfig: BusinessPageConfig = {
@@ -56,16 +60,14 @@ export const inventoryConfig: BusinessPageConfig = {
 
 export const productionConfig: BusinessPageConfig = {
   module: 'production', title: '生产订单', canCreate: true, canExport: false, createPermission: 'production:order:create', updatePermission: 'production:order:update', deletePermission: 'production:order:delete',
-  searchFields: [commonText('orderNo', '订单编号'), commonText('productName', '产品名称'), statusSearch([{ label: '待下达', value: 'PENDING' }, { label: '生产中', value: 'IN_PROGRESS' }, { label: '已暂停', value: 'PAUSED' }, { label: '已完成', value: 'COMPLETED' }, { label: '已取消', value: 'CANCELLED' }]), { key: 'dateRange', label: '计划日期', type: 'dateRange' }],
+  canEdit: stateRule('production', 'editable'), canDelete: stateRule('production', 'deletable'),
+  searchFields: [commonText('orderNo', '订单编号'), commonText('productName', '产品名称'), statusSearch([{ label: '待下达', value: 'PENDING' }, { label: '已下达', value: 'RELEASED' }, { label: '生产中', value: 'IN_PROGRESS' }, { label: '已暂停', value: 'PAUSED' }, { label: '已完成', value: 'COMPLETED' }, { label: '已取消', value: 'CANCELLED' }]), { key: 'dateRange', label: '计划日期', type: 'dateRange' }],
   columns: [
     { key: 'orderNo', label: '生产订单号', minWidth: 145 }, { key: 'productName', label: '产品名称', minWidth: 150 }, { key: 'plannedQuantity', label: '计划数量', minWidth: 100, format: 'number' },
     { key: 'plannedStartDate', label: '计划开始日期', minWidth: 115 }, { key: 'plannedEndDate', label: '计划结束日期', minWidth: 115 }, { key: 'status', label: '状态', minWidth: 90, format: 'status' },
   ],
-  formFields: [commonText('productName', '产品名称', true), number('plannedQuantity', '计划数量', true), date('plannedStartDate', '计划开始日期', true), date('plannedEndDate', '计划结束日期', true), { key: 'remark', label: '备注', type: 'textarea', span: 24 }],
-  rowActions: [
-    { key: 'release', label: '下达', permission: 'production:order:update', visible: is('PENDING') }, { key: 'start', label: '开始生产', permission: 'production:order:update', visible: is('RELEASED', 'PAUSED') },
-    { key: 'pause', label: '暂停', permission: 'production:order:update', visible: is('IN_PROGRESS') }, { key: 'complete', label: '完成', permission: 'production:order:update', visible: is('IN_PROGRESS') },
-  ],
+  formFields: [commonText('productName', '产品名称', true), { ...number('plannedQuantity', '计划数量', true), validation: [{ kind: 'positive' as const, min: 1, precision: 0, message: '计划数量必须为正整数' }] }, date('plannedStartDate', '计划开始日期', true), { ...date('plannedEndDate', '计划结束日期', true), validation: [{ kind: 'dateAfterOrEqual' as const, otherKey: 'plannedStartDate', message: '计划结束日期不得早于开始日期' }] }, { key: 'remark', label: '备注', type: 'textarea', span: 24 }],
+  rowActions: workflowActions('production', 'production:order:update'),
 }
 
 export const receivableConfig: BusinessPageConfig = {
@@ -83,19 +85,20 @@ export const receivableConfig: BusinessPageConfig = {
 const partyFields = (kind: 'customer' | 'supplier') => [
   commonText(`${kind}Name`, kind === 'customer' ? '客户名称' : '供应商名称', true),
   { key: `${kind}Type`, label: kind === 'customer' ? '客户类型' : '供应商类型', type: 'select' as const, required: true, options: kind === 'customer' ? [{ label: '制造企业', value: '制造企业' }, { label: '贸易企业', value: '贸易企业' }, { label: '科技企业', value: '科技企业' }] : [{ label: '原材料供应商', value: '原材料供应商' }, { label: '设备供应商', value: '设备供应商' }, { label: '服务供应商', value: '服务供应商' }] },
-  commonText('contactName', '联系人', true), commonText('phone', '联系电话', true), { key: 'status', label: '状态', type: 'select' as const, options: activeOptions, required: true }, commonText('address', '地址'), { key: 'remark', label: '备注', type: 'textarea' as const, span: 24 },
+  commonText('contactName', '联系人', true), { ...commonText('phone', '联系电话', true), validation: [{ kind: 'phone' as const, message: '请输入正确的联系电话' }] }, { key: 'status', label: '状态', type: 'select' as const, options: activeOptions, required: true }, commonText('address', '地址'), { key: 'remark', label: '备注', type: 'textarea' as const, span: 24 },
 ]
 const partyConfig = (module: 'customers' | 'suppliers'): BusinessPageConfig => {
   const isCustomer = module === 'customers'; const prefix = isCustomer ? 'customer' : 'supplier'; const label = isCustomer ? '客户' : '供应商'
-  return { module, title: `${label}列表`, canCreate: true, canExport: true, exportPermission: `${prefix}:list`, createPermission: `${prefix}:create`, updatePermission: `${prefix}:update`, deletePermission: `${prefix}:delete`, searchFields: [commonText(`${prefix}Name`, `${label}名称`), commonText(`${prefix}Code`, `${label}编码`), commonText(`${prefix}Type`, `${label}类型`), statusSearch(activeOptions)], columns: [{ key: `${prefix}Code`, label: `${label}编码`, minWidth: 100 }, { key: `${prefix}Name`, label: `${label}名称`, minWidth: 190 }, { key: `${prefix}Type`, label: `${label}类型`, minWidth: 120 }, { key: 'contactName', label: '联系人', minWidth: 90 }, { key: 'phone', label: '联系电话', minWidth: 125 }, { key: 'status', label: '状态', minWidth: 80, format: 'status' }], formFields: partyFields(prefix), rowActions: [{ key: 'enable', label: '启用', permission: `${prefix}:update`, visible: is('DISABLED') }, { key: 'disable', label: '停用', permission: `${prefix}:update`, visible: is('ACTIVE') }] }
+  return { module, title: `${label}列表`, canCreate: true, canExport: true, exportPermission: `${prefix}:list`, createPermission: `${prefix}:create`, updatePermission: `${prefix}:update`, deletePermission: `${prefix}:delete`, canEdit: true, canDelete: (row) => Number(row.businessReferenceCount ?? 1) === 0, searchFields: [commonText(`${prefix}Name`, `${label}名称`), commonText(`${prefix}Code`, `${label}编码`), commonText(`${prefix}Type`, `${label}类型`), statusSearch(activeOptions)], columns: [{ key: `${prefix}Code`, label: `${label}编码`, minWidth: 100 }, { key: `${prefix}Name`, label: `${label}名称`, minWidth: 190 }, { key: `${prefix}Type`, label: `${label}类型`, minWidth: 120 }, { key: 'contactName', label: '联系人', minWidth: 90 }, { key: 'phone', label: '联系电话', minWidth: 125 }, { key: 'status', label: '状态', minWidth: 80, format: 'status' }], formFields: partyFields(prefix), rowActions: [{ key: 'enable', label: '启用', permission: `${prefix}:update`, visible: is('DISABLED') }, { key: 'disable', label: '停用', permission: `${prefix}:update`, visible: is('ACTIVE') }] }
 }
 export const customerConfig = partyConfig('customers')
 export const supplierConfig = partyConfig('suppliers')
 
 export const userConfig: BusinessPageConfig = {
   module: 'users', title: '用户管理', canCreate: true, canExport: true, exportPermission: 'system:user:list', createPermission: 'system:user:create', updatePermission: 'system:user:update', deletePermission: 'system:user:delete',
+  canEdit: true, canDelete: (row) => row.username !== 'admin',
   searchFields: [commonText('username', '用户名'), commonText('realName', '姓名'), commonText('phone', '手机号'), statusSearch(activeOptions)],
   columns: [{ key: 'username', label: '用户名', minWidth: 105 }, { key: 'realName', label: '姓名', minWidth: 90 }, { key: 'roleName', label: '角色', minWidth: 120 }, { key: 'phone', label: '手机号', minWidth: 125 }, { key: 'departmentName', label: '部门', minWidth: 100 }, { key: 'status', label: '状态', minWidth: 80, format: 'status' }],
-  formFields: [commonText('username', '用户名', true), commonText('realName', '姓名', true), { key: 'roleId', label: '角色', type: 'select', required: true, lookup: 'roles', displayKey: 'roleName' }, commonText('phone', '手机号', true), { key: 'departmentId', label: '部门', type: 'select', required: true, lookup: 'departments', displayKey: 'departmentName' }, { key: 'status', label: '状态', type: 'select', options: activeOptions, required: true }],
-  rowActions: [{ key: 'reset-password', label: '重置密码', permission: 'system:user:reset-password' }, { key: 'enable', label: '启用', permission: 'system:user:update', visible: is('DISABLED') }, { key: 'disable', label: '停用', permission: 'system:user:update', visible: is('ACTIVE') }],
+  formFields: [commonText('username', '用户名', true), commonText('realName', '姓名', true), { key: 'roleId', label: '角色', type: 'select', required: true, lookup: 'roles', displayKey: 'roleName' }, { ...commonText('phone', '手机号', true), validation: [{ kind: 'phone' as const, message: '请输入正确的手机号' }] }, { key: 'departmentId', label: '部门', type: 'select', required: true, lookup: 'departments', displayKey: 'departmentName' }, { key: 'status', label: '状态', type: 'select', options: activeOptions, required: true }],
+  rowActions: [{ key: 'reset-password', label: '重置密码', permission: 'system:user:reset-password' }, { key: 'enable', label: '启用', permission: 'system:user:update', visible: is('DISABLED') }, { key: 'disable', label: '停用', permission: 'system:user:update', visible: (row) => row.status === 'ACTIVE' && row.username !== 'admin' }],
 }
```

### erp-web\src\components\common\RecordDrawer.vue

`diff
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-6\\erp-web\\src\\components\\common\\RecordDrawer.vue" "b/E:\\erp-houtai-management-system\\erp-web\\src\\components\\common\\RecordDrawer.vue"
index 3d0ea4d..b6ccb8a 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-6\\erp-web\\src\\components\\common\\RecordDrawer.vue"
+++ "b/E:\\erp-houtai-management-system\\erp-web\\src\\components\\common\\RecordDrawer.vue"
@@ -5,6 +5,7 @@ import { ElMessage } from 'element-plus'
 import type { FormInstance, FormRules } from 'element-plus'
 import { useLookupOptions } from '@/composables/useLookupOptions'
 import type { BusinessRecord, FieldConfig, LookupKey, OptionItem } from '@/types/common'
+import { hasAllowedPrecision, toFormRules, validateFormValues } from '@/utils/validation'
 
 type OrderItem = { itemId: number; productName: string; quantity: number; unitPrice: number | undefined; discount: number }
 
@@ -23,13 +24,14 @@ const emit = defineEmits<{
 }>()
 const formRef = ref<FormInstance>()
 const form = reactive<Record<string, unknown>>({})
+const submissionErrors = reactive<Record<string, string>>({})
 const items = ref<OrderItem[]>([])
 const { stateFor, load, retry, reset } = useLookupOptions()
 const itemAmount = (item: OrderItem) => item.quantity * Number(item.unitPrice ?? 0) * item.discount / 100
 const orderTotal = computed(() => items.value.reduce((sum, item) => sum + itemAmount(item), 0))
 const readonly = computed(() => props.mode === 'view')
 const productOptions = computed(() => stateFor('products').options)
-const rules = computed<FormRules>(() => Object.fromEntries(props.fields.filter((field) => field.required).map((field) => [field.key, [{ required: true, message: `请填写${field.label}`, trigger: field.type === 'select' ? 'change' : 'blur' }]])))
+const rules = computed<FormRules>(() => toFormRules(props.fields, form))
 const drawerTitle = computed(() => `${props.mode === 'create' ? '新增' : props.mode === 'edit' ? '编辑' : '查看'}${props.title}`)
 
 const hasValue = (value: unknown) => value !== '' && value !== null && value !== undefined
@@ -59,6 +61,7 @@ const itemOptions = (item: OrderItem) => {
 }
 const hydrate = () => {
   Object.keys(form).forEach((key) => delete form[key])
+  Object.keys(submissionErrors).forEach((key) => delete submissionErrors[key])
   Object.assign(form, props.record ?? {})
   if (!props.orderItems) return
   const existing = props.record?.items as OrderItem[] | undefined
@@ -75,11 +78,19 @@ const loadDrawerLookups = () => {
 }
 const retryLookup = (key: LookupKey) => { void retry(key) }
 const submit = async () => {
-  const missingLookup = props.fields.find((field) => field.required && field.lookup && (!hasValue(form[field.key]) || Boolean(stateFor(field.lookup).error)))
-  if (missingLookup) return ElMessage.warning(`请先选择${missingLookup.label}`)
+  const failedLookup = props.fields.find((field) => field.required && field.lookup && Boolean(stateFor(field.lookup).error))
+  if (failedLookup) return ElMessage.warning(`请先选择${failedLookup.label}`)
+  const errors = validateFormValues(props.fields, form)
+  Object.keys(submissionErrors).forEach((key) => delete submissionErrors[key])
+  Object.assign(submissionErrors, errors)
+  const invalidFields = Object.keys(errors)
+  if (invalidFields.length) {
+    await formRef.value?.validateField(invalidFields).catch(() => undefined)
+    return
+  }
   const valid = await formRef.value?.validate().catch(() => false)
   if (!valid) return
-  if (props.orderItems && (!items.value.length || items.value.some((item) => item.itemId <= 0 || item.quantity <= 0 || !Number.isFinite(item.unitPrice) || Number(item.unitPrice) <= 0 || item.discount <= 0))) return ElMessage.warning('请填写有效的商品明细')
+  if (props.orderItems && (!items.value.length || items.value.some((item) => item.itemId <= 0 || !Number.isInteger(item.quantity) || item.quantity < 1 || !hasAllowedPrecision(item.unitPrice, 2) || Number(item.unitPrice) < 0.01 || !hasAllowedPrecision(item.discount, 2) || item.discount < 0.01 || item.discount > 100))) return ElMessage.warning('请填写有效的商品明细')
   emit('submit', { ...form, ...(props.orderItems ? { items: items.value.map(({ itemId, quantity, unitPrice, discount }) => ({ itemId, quantity, unitPrice, discount })) } : {}) })
 }
 const chooseProduct = (item: OrderItem, id: string | number) => {
@@ -101,6 +112,17 @@ watch(() => props.modelValue, (open) => {
   void loadDrawerLookups()
 }, { immediate: true })
 watch(() => [props.record, props.mode] as const, () => { if (props.modelValue) hydrate() })
+watch(() => props.fields.filter((field) => field.validation?.some((rule) => rule.kind === 'dateAfterOrEqual')).map((field) => [field.key, form[field.key], form[field.validation?.find((rule) => rule.kind === 'dateAfterOrEqual')?.otherKey ?? '']]), () => {
+  props.fields.filter((field) => field.validation?.some((rule) => rule.kind === 'dateAfterOrEqual')).forEach((field) => { void formRef.value?.validateField(field.key).catch(() => undefined) })
+})
+watch(form, () => {
+  if (!Object.keys(submissionErrors).length) return
+  const errors = validateFormValues(props.fields, form)
+  Object.keys(submissionErrors).forEach((key) => {
+    if (errors[key]) submissionErrors[key] = errors[key]
+    else delete submissionErrors[key]
+  })
+}, { deep: true })
 </script>
 
 <template>
@@ -108,13 +130,13 @@ watch(() => [props.record, props.mode] as const, () => { if (props.modelValue) h
     <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="drawer-form">
       <el-row :gutter="16">
         <el-col v-for="field in fields" :key="field.key" :span="field.span ?? 12">
-          <el-form-item :label="field.label" :prop="field.key">
+          <el-form-item :label="field.label" :prop="field.key" :error="submissionErrors[field.key]">
             <template v-if="readonly"><div class="read-value">{{ displayValue(field) }}</div></template>
             <el-select v-else-if="field.type === 'select'" v-model="form[field.key]" :loading="field.lookup ? stateFor(field.lookup).loading : false" :disabled="field.lookup ? stateFor(field.lookup).loading : false" :placeholder="field.placeholder ?? `请选择${field.label}`" no-data-text="暂无可选项" style="width: 100%">
               <el-option v-for="option in fieldOptions(field)" :key="option.value" :label="option.label" :value="option.value" :disabled="option.disabled" />
             </el-select>
             <el-date-picker v-else-if="field.type === 'date'" v-model="form[field.key]" type="date" value-format="YYYY-MM-DD" :placeholder="`请选择${field.label}`" style="width: 100%" />
-            <el-input-number v-else-if="field.type === 'number'" v-model="form[field.key] as number" :min="field.min ?? 0" controls-position="right" style="width: 100%" />
+            <el-input-number v-else-if="field.type === 'number'" v-model="form[field.key] as number" :min="field.validation?.find((rule) => rule.kind === 'positive' || rule.kind === 'range')?.min ?? field.min ?? 0" :max="field.validation?.find((rule) => rule.kind === 'range')?.max" :precision="field.validation?.find((rule) => rule.kind === 'positive')?.precision" :step="field.validation?.find((rule) => rule.kind === 'positive')?.precision === 2 ? 0.01 : 1" controls-position="right" style="width: 100%" />
             <el-input v-else-if="field.type === 'textarea'" v-model="form[field.key] as string" type="textarea" :rows="3" :placeholder="field.placeholder ?? `请输入${field.label}`" />
             <el-input v-else v-model="form[field.key] as string" :placeholder="field.placeholder ?? `请输入${field.label}`" />
             <div v-if="field.lookup && stateFor(field.lookup).error" class="lookup-error"><span>名称加载失败</span><el-button link type="primary" @click="retryLookup(field.lookup)">重试</el-button></div>
@@ -126,9 +148,9 @@ watch(() => [props.record, props.mode] as const, () => { if (props.modelValue) h
         <div class="item-head"><span>商品</span><span>数量</span><span>单价</span><span>折扣%</span><span>金额</span><i /></div>
         <div v-for="(item, index) in items" :key="index" class="item-row">
           <div class="item-cell product-cell" data-label="商品"><el-select v-model="item.itemId" :loading="stateFor('products').loading" :disabled="readonly || stateFor('products').loading" no-data-text="暂无可选商品" placeholder="选择商品" @change="chooseProduct(item, $event)"><el-option v-for="product in itemOptions(item)" :key="product.value" :label="product.label" :value="product.value" :disabled="product.disabled" /></el-select><div v-if="stateFor('products').error" class="lookup-error"><span>名称加载失败</span><el-button link type="primary" @click="retryLookup('products')">重试</el-button></div></div>
-          <div class="item-cell" data-label="数量"><el-input-number v-model="item.quantity" :disabled="readonly" :min="1" controls-position="right" /></div>
+          <div class="item-cell" data-label="数量"><el-input-number v-model="item.quantity" :disabled="readonly" :min="1" :precision="0" :step="1" controls-position="right" /></div>
           <div class="item-cell" data-label="单价"><el-input-number v-model="item.unitPrice" :disabled="readonly" :min="0.01" :precision="2" controls-position="right" /></div>
-          <div class="item-cell" data-label="折扣%"><el-input-number v-model="item.discount" :disabled="readonly" :min="1" :max="100" controls-position="right" /></div>
+          <div class="item-cell" data-label="折扣%"><el-input-number v-model="item.discount" :disabled="readonly" :min="0.01" :max="100" :precision="2" :step="0.01" controls-position="right" /></div>
           <span class="item-amount" data-label="金额">{{ itemAmount(item).toFixed(2) }}</span><el-button v-if="!readonly" text type="danger" :icon="Delete" title="删除商品" :disabled="items.length === 1" @click="items.splice(index, 1)" />
         </div>
         <div class="order-total">订单合计 <strong>¥{{ orderTotal.toFixed(2) }}</strong></div>
```

### erp-web\src\components\common\BusinessTablePage.vue

`diff
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-6\\erp-web\\src\\components\\common\\BusinessTablePage.vue" "b/E:\\erp-houtai-management-system\\erp-web\\src\\components\\common\\BusinessTablePage.vue"
index 54c5e88..8a0ddcd 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-6\\erp-web\\src\\components\\common\\BusinessTablePage.vue"
+++ "b/E:\\erp-houtai-management-system\\erp-web\\src\\components\\common\\BusinessTablePage.vue"
@@ -5,6 +5,7 @@ import { ElMessage, ElMessageBox } from 'element-plus'
 import type { BusinessPageConfig, BusinessRecord, FieldConfig, RowAction } from '@/types/common'
 import { apiAdapter } from '@/api/adapter'
 import { downloadBlob, downloadCsv, formatMoney, formatNumber } from '@/utils/format'
+import { hasAllowedPrecision } from '@/utils/validation'
 import { useAuthStore } from '@/stores/auth'
 import StatusTag from './StatusTag.vue'
 import EmptyState from './EmptyState.vue'
@@ -21,16 +22,18 @@ const drawerOpen = ref(false)
 const drawerMode = ref<'create' | 'edit' | 'view'>('create')
 const currentRecord = ref<BusinessRecord | null>(null)
 const saving = ref(false)
+const actionSubmitting = ref(false)
 const isMobile = ref(false)
 const actionDialog = reactive({ open: false, title: '', action: '', row: null as BusinessRecord | null, value: 1, field: 'quantity', label: '数量' })
 
-const defaultActions = computed<RowAction[]>(() => [
+const allowsRow = (rule: BusinessPageConfig['canEdit'] | BusinessPageConfig['canDelete'], row: BusinessRecord) => rule !== false && (typeof rule !== 'function' || rule(row))
+const defaultActions = (row: BusinessRecord): RowAction[] => [
   { key: 'view', label: '查看', type: 'primary' },
-  ...(props.config.canEdit === false || (props.config.updatePermission && !auth.hasPermission(props.config.updatePermission)) ? [] : [{ key: 'edit', label: '编辑', type: 'primary' as const }]),
-  ...(props.config.canDelete === false || (props.config.deletePermission && !auth.hasPermission(props.config.deletePermission)) ? [] : [{ key: 'delete', label: '删除', type: 'danger' as const }]),
-])
+  ...(!allowsRow(props.config.canEdit, row) || (props.config.updatePermission && !auth.hasPermission(props.config.updatePermission)) ? [] : [{ key: 'edit', label: '编辑', type: 'primary' as const }]),
+  ...(!allowsRow(props.config.canDelete, row) || (props.config.deletePermission && !auth.hasPermission(props.config.deletePermission)) ? [] : [{ key: 'delete', label: '删除', type: 'danger' as const }]),
+]
 const visibleActions = (row: BusinessRecord) => (props.config.rowActions ?? []).filter((action) => (!action.visible || action.visible(row)) && (!action.permission || auth.hasPermission(action.permission)))
-const mobileActions = (row: BusinessRecord) => [...defaultActions.value.filter((action) => action.key !== 'view'), ...visibleActions(row)]
+const mobileActions = (row: BusinessRecord) => [...defaultActions(row).filter((action) => action.key !== 'view'), ...visibleActions(row)]
 const canCreate = computed(() => props.config.canCreate !== false && (!props.config.createPermission || auth.hasPermission(props.config.createPermission)))
 const canExport = computed(() => props.config.canExport !== false && (!props.config.exportPermission || auth.hasPermission(props.config.exportPermission)))
 
@@ -88,18 +91,24 @@ const handleAction = async (row: BusinessRecord, action: RowAction) => {
     if (action.key === 'edit') return openDrawer('edit', row)
     if (action.key === 'delete') return await remove(row)
     if (['stock-in', 'stock-out', 'receive'].includes(action.key) && ['inventory', 'receivables'].includes(props.config.module)) {
-      Object.assign(actionDialog, { open: true, title: action.label, action: action.key, row, value: 1, field: props.config.module === 'receivables' ? 'amount' : 'quantity', label: props.config.module === 'receivables' ? '收款金额' : '数量' })
+      const isReceive = props.config.module === 'receivables'
+      Object.assign(actionDialog, { open: true, title: action.label, action: action.key, row, value: isReceive ? Math.min(1, Number(row.outstandingAmount)) : 1, field: isReceive ? 'amount' : 'quantity', label: isReceive ? '收款金额' : '数量' })
       return
     }
     await basicAction(row, action)
   } catch (e) { if (e !== 'cancel' && e !== 'close') ElMessage.error(e instanceof Error ? e.message : '操作失败') }
 }
 const submitAction = async () => {
-  if (!actionDialog.row || actionDialog.value <= 0) return ElMessage.warning(`请输入有效${actionDialog.label}`)
+  if (actionSubmitting.value || !actionDialog.row) return
+  const isAmount = actionDialog.field === 'amount'
+  const maximum = isAmount ? Number(actionDialog.row.outstandingAmount) : Number.POSITIVE_INFINITY
+  if (!Number.isFinite(actionDialog.value) || actionDialog.value < (isAmount ? 0.01 : 1) || (isAmount && (!hasAllowedPrecision(actionDialog.value, 2) || actionDialog.value > maximum)) || (!isAmount && !Number.isInteger(actionDialog.value))) return ElMessage.warning(`请输入有效${actionDialog.label}`)
+  actionSubmitting.value = true
   try {
     await apiAdapter.action(props.config.module, actionDialog.row.id, actionDialog.action, { [actionDialog.field]: actionDialog.value })
     ElMessage.success(`${actionDialog.title}成功`); actionDialog.open = false; await load()
   } catch (e) { ElMessage.error(e instanceof Error ? e.message : '操作失败') }
+  finally { actionSubmitting.value = false }
 }
 const renderValue = (row: BusinessRecord, key: string, format?: string) => {
   const value = row[key]
@@ -145,14 +154,14 @@ onBeforeUnmount(() => window.removeEventListener('resize', syncViewport))
         <el-table-column label="操作" :width="isMobile ? 118 : 210" align="right" fixed="right">
           <template #default="{ row }">
             <template v-if="isMobile">
-              <el-link type="primary" underline="never" class="action-link" @click="handleAction(row, defaultActions[0])">查看</el-link>
+              <el-link type="primary" underline="never" class="action-link" @click="handleAction(row, defaultActions(row)[0])">查看</el-link>
               <el-dropdown v-if="mobileActions(row).length" trigger="click" @command="(key: string) => handleAction(row, mobileActions(row).find((item) => item.key === key)!)">
                 <el-link type="primary" underline="never">更多</el-link>
                 <template #dropdown><el-dropdown-menu><el-dropdown-item v-for="action in mobileActions(row)" :key="action.key" :command="action.key">{{ action.label }}</el-dropdown-item></el-dropdown-menu></template>
               </el-dropdown>
             </template>
             <template v-else>
-              <el-link v-for="action in defaultActions" :key="action.key" :type="action.type" underline="never" class="action-link" @click="handleAction(row, action)">{{ action.label }}</el-link>
+              <el-link v-for="action in defaultActions(row)" :key="action.key" :type="action.type" underline="never" class="action-link" @click="handleAction(row, action)">{{ action.label }}</el-link>
               <el-dropdown v-if="visibleActions(row).length" trigger="click" @command="(key: string) => handleAction(row, visibleActions(row).find((item) => item.key === key)!)">
                 <el-link type="primary" underline="never">更多</el-link>
                 <template #dropdown><el-dropdown-menu><el-dropdown-item v-for="action in visibleActions(row)" :key="action.key" :command="action.key">{{ action.label }}</el-dropdown-item></el-dropdown-menu></template>
@@ -166,8 +175,8 @@ onBeforeUnmount(() => window.removeEventListener('resize', syncViewport))
     </div>
     <RecordDrawer v-model="drawerOpen" :title="config.title" :mode="drawerMode" :fields="config.formFields" :record="currentRecord" :saving="saving" :order-items="config.module === 'sales'" @submit="save" />
     <el-dialog v-model="actionDialog.open" :title="actionDialog.title" width="420px">
-      <el-form label-position="top"><el-form-item :label="actionDialog.label"><el-input-number v-model="actionDialog.value" :min="1" :precision="actionDialog.field === 'amount' ? 2 : 0" style="width: 100%" /></el-form-item></el-form>
-      <template #footer><el-button @click="actionDialog.open = false">取消</el-button><el-button type="primary" @click="submitAction">确认</el-button></template>
+      <el-form label-position="top"><el-form-item :label="actionDialog.label"><el-input-number v-model="actionDialog.value" :min="actionDialog.field === 'amount' ? 0.01 : 1" :max="actionDialog.field === 'amount' ? Number(actionDialog.row?.outstandingAmount) : undefined" :precision="actionDialog.field === 'amount' ? 2 : 0" :step="actionDialog.field === 'amount' ? 0.01 : 1" style="width: 100%" /></el-form-item></el-form>
+      <template #footer><el-button :disabled="actionSubmitting" @click="actionDialog.open = false">取消</el-button><el-button type="primary" :loading="actionSubmitting" :disabled="actionSubmitting" @click="submitAction">确认</el-button></template>
     </el-dialog>
   </section>
 </template>
```

### erp-web\src\mock\service.ts

`diff
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-6\\erp-web\\src\\mock\\service.ts" "b/E:\\erp-houtai-management-system\\erp-web\\src\\mock\\service.ts"
index eaff71f..5ba2924 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-6\\erp-web\\src\\mock\\service.ts"
+++ "b/E:\\erp-houtai-management-system\\erp-web\\src\\mock\\service.ts"
@@ -1,4 +1,5 @@
 import type { BusinessRecord, LookupKey, OptionItem, PageQuery, PageResult } from '@/types/common'
+import { allowsState, stateMatrix, type StateMatrixModule, workflowAction } from '@/utils/stateMatrix'
 import { createSeedData, dashboardData, reportData } from './seed'
 
 let database = createSeedData()
@@ -90,6 +91,84 @@ const recalculateStockStatus = (row: BusinessRecord) => {
 
 const sequence = (module: string) => String(getRows(module).length + 1).padStart(4, '0')
 
+const stateModule = (module: string): module is StateMatrixModule => module in stateMatrix
+const isActiveStatus = (value: unknown) => value === 'ACTIVE' || value === 'DISABLED'
+const phonePattern = /^(?:1[3-9]\d{9}|0\d{2,3}-?\d{7,8})$/
+const hasPrecision = (value: unknown, precision: number) => {
+  const number = Number(value)
+  return Number.isFinite(number) && Math.abs(number * 10 ** precision - Math.round(number * 10 ** precision)) < 1e-8
+}
+const referenceCount = (module: string, id: number) => {
+  if (module === 'customers') return getRows('sales').filter((row) => Number(row.customerId) === id).length + getRows('receivables').filter((row) => Number(row.customerId) === id).length
+  if (module === 'suppliers') return getRows('purchase').filter((row) => Number(row.supplierId) === id).length
+  return 0
+}
+const exposedRecord = (module: string, row: BusinessRecord): BusinessRecord => ['customers', 'suppliers'].includes(module)
+  ? { ...row, businessReferenceCount: referenceCount(module, row.id) }
+  : row
+
+const validateRecord = (module: string, row: BusinessRecord) => {
+  if (['customers', 'suppliers', 'users'].includes(module)) {
+    if (!isActiveStatus(row.status)) throw new Error('状态只允许 ACTIVE 或 DISABLED')
+    if (row.phone !== undefined && !phonePattern.test(String(row.phone))) throw new Error('联系电话格式不正确')
+  }
+  if (module === 'sales') {
+    if (row.orderDate && row.deliveryDate && String(row.deliveryDate) < String(row.orderDate)) throw new Error('交货日期不能早于订单日期')
+    if (Array.isArray(row.items) && row.items.some((item) => {
+      const value = item as Record<string, unknown>
+      return !Number.isInteger(Number(value.quantity)) || Number(value.quantity) < 1 || !hasPrecision(value.unitPrice, 2) || Number(value.unitPrice) < 0.01 || !hasPrecision(value.discount, 2) || Number(value.discount) < 0.01 || Number(value.discount) > 100
+    })) throw new Error('商品明细格式不正确')
+  }
+  if (module === 'purchase') {
+    if (!hasPrecision(row.totalAmount, 2) || Number(row.totalAmount) < 0.01) throw new Error('采购金额必须大于等于 0.01')
+    if (row.orderDate && row.expectedArrivalDate && String(row.expectedArrivalDate) < String(row.orderDate)) throw new Error('预计到货日不能早于采购日期')
+  }
+  if (module === 'production') {
+    if (!Number.isInteger(Number(row.plannedQuantity)) || Number(row.plannedQuantity) < 1) throw new Error('计划数量必须为正整数')
+    if (row.plannedStartDate && row.plannedEndDate && String(row.plannedEndDate) < String(row.plannedStartDate)) throw new Error('计划结束日期不能早于开始日期')
+  }
+}
+
+const assertEditable = (module: string, row: BusinessRecord) => {
+  if (module === 'sales' || module === 'purchase') {
+    if (!allowsState(module, 'editable', row.status)) throw new Error('仅待审核订单可编辑')
+    return
+  }
+  if (module === 'production') {
+    if (!allowsState(module, 'editable', row.status)) throw new Error('当前状态不能编辑')
+    return
+  }
+  if (module === 'inventory' || module === 'receivables') throw new Error('当前模块不支持编辑')
+}
+
+const assertDeletable = (module: string, row: BusinessRecord) => {
+  if (module === 'sales' || module === 'purchase') {
+    if (!allowsState(module, 'deletable', row.status)) throw new Error('仅待审核或已取消订单可删除')
+    return
+  }
+  if (module === 'production') {
+    if (!allowsState(module, 'deletable', row.status)) throw new Error('仅待下达或已取消订单可删除')
+    return
+  }
+  if (module === 'customers' && referenceCount(module, row.id) > 0) throw new Error('客户已被业务单据引用，不能删除')
+  if (module === 'suppliers' && referenceCount(module, row.id) > 0) throw new Error('供应商已被业务单据引用，不能删除')
+  if (module === 'users' && row.username === 'admin') throw new Error('不能删除默认管理员')
+  if (module === 'inventory' || module === 'receivables') throw new Error('当前模块不支持删除')
+}
+
+const commitRow = (module: string, id: number, value: BusinessRecord) => {
+  const rows = getRows(module)
+  const index = rows.findIndex((row) => row.id === id)
+  if (index < 0) throw new Error('记录不存在或已被删除')
+  const { businessReferenceCount: _businessReferenceCount, ...row } = value
+  const next = { ...row, id } as BusinessRecord
+  syncReferenceLabels(module, next)
+  if (module === 'sales' && Array.isArray(next.items)) next.totalAmount = (next.items as Record<string, number>[]).reduce((sum, item) => sum + item.quantity * item.unitPrice * item.discount / 100, 0)
+  if (module === 'inventory') recalculateStockStatus(next)
+  rows[index] = next
+  return next
+}
+
 const createDefaults: Record<string, () => Record<string, unknown>> = {
   sales: () => ({ orderNo: `SO202406${sequence('sales')}`, status: 'PENDING_REVIEW' }),
   purchase: () => ({ orderNo: `PO202406${sequence('purchase')}`, status: 'PENDING_REVIEW' }),
@@ -118,19 +197,20 @@ export const mockService = {
     const page = Math.max(1, Number(query.page) || 1)
     const pageSize = Math.max(1, Number(query.pageSize) || 10)
     const start = (page - 1) * pageSize
-    return wait({ total: rows.length, page, pageSize, records: rows.slice(start, start + pageSize) })
+    return wait({ total: rows.length, page, pageSize, records: rows.slice(start, start + pageSize).map((row) => exposedRecord(module, row)) })
   },
 
   async get(module: string, id: number) {
     const row = getRows(module).find((item) => item.id === id)
     if (!row) throw new Error('记录不存在或已被删除')
-    return wait(row)
+    return wait(exposedRecord(module, row))
   },
 
   async create(module: string, payload: Record<string, unknown>) {
     const rows = getRows(module)
     const id = Math.max(0, ...rows.map((row) => row.id)) + 1
     const row = { id, ...(createDefaults[module]?.() ?? {}), ...clone(payload) } as BusinessRecord
+    validateRecord(module, row)
     syncReferenceLabels(module, row)
     if (module === 'sales' && Array.isArray(row.items)) row.totalAmount = (row.items as Record<string, number>[]).reduce((sum, item) => sum + item.quantity * item.unitPrice * item.discount / 100, 0)
     if (module === 'inventory') recalculateStockStatus(row)
@@ -142,39 +222,30 @@ export const mockService = {
     const rows = getRows(module)
     const index = rows.findIndex((row) => row.id === id)
     if (index < 0) throw new Error('记录不存在或已被删除')
-    rows[index] = { ...rows[index], ...clone(payload), id }
-    syncReferenceLabels(module, rows[index])
-    if (module === 'sales') {
-      if (Array.isArray(rows[index].items)) rows[index].totalAmount = (rows[index].items as Record<string, number>[]).reduce((sum, item) => sum + item.quantity * item.unitPrice * item.discount / 100, 0)
-    }
-    if (module === 'inventory') recalculateStockStatus(rows[index])
-    return wait(rows[index])
+    assertEditable(module, rows[index])
+    const next = { ...rows[index], ...clone(payload), id } as BusinessRecord
+    validateRecord(module, next)
+    return wait(commitRow(module, id, next))
   },
 
   async remove(module: string, id: number) {
     const rows = getRows(module)
     const index = rows.findIndex((row) => row.id === id)
     if (index < 0) throw new Error('记录不存在或已被删除')
+    assertDeletable(module, rows[index])
     rows.splice(index, 1)
     await wait(null)
   },
 
   async action(module: string, id: number, action: string, payload: Record<string, unknown> = {}) {
     const row = await this.get(module, id)
-    if (module === 'sales') {
-      if (action === 'approve' && row.status === 'PENDING_REVIEW') row.status = 'PENDING_SHIP'
-      else if (action === 'ship' && ['APPROVED', 'PENDING_SHIP'].includes(String(row.status))) row.status = 'SHIPPED'
-      else throw new Error(action === 'approve' ? '当前状态不能审核' : '当前状态不能发货')
-    } else if (module === 'purchase') {
-      if (action === 'approve' && row.status === 'PENDING_REVIEW') row.status = 'PENDING_RECEIVE'
-      else if (action === 'receive' && ['APPROVED', 'PENDING_RECEIVE'].includes(String(row.status))) row.status = 'RECEIVED'
-      else throw new Error(action === 'approve' ? '当前状态不能审核' : '当前状态不能收货')
-    } else if (module === 'production') {
-      if (action === 'release' && row.status === 'PENDING') row.status = 'RELEASED'
-      else if (action === 'start' && ['RELEASED', 'PAUSED'].includes(String(row.status))) row.status = 'IN_PROGRESS'
-      else if (action === 'pause' && row.status === 'IN_PROGRESS') row.status = 'PAUSED'
-      else if (action === 'complete' && row.status === 'IN_PROGRESS') row.status = 'COMPLETED'
-      else throw new Error('当前生产订单状态不支持该操作')
+    if (stateModule(module)) {
+      const transition = workflowAction(module, action, row.status)
+      if (!transition) {
+        const expected = stateMatrix[module].actions.find((candidate) => candidate.key === action)
+        throw new Error(expected?.error ?? '未知业务操作')
+      }
+      row.status = transition.to
     } else if (module === 'inventory') {
       const quantity = Number(payload.quantity)
       if (!Number.isInteger(quantity) || quantity <= 0) throw new Error('数量必须为正整数')
@@ -189,17 +260,19 @@ export const mockService = {
       recalculateStockStatus(row)
     } else if (module === 'receivables' && action === 'receive') {
       const amount = Number(payload.amount)
-      if (amount <= 0 || amount > Number(row.outstandingAmount)) throw new Error('收款金额必须大于 0 且不能超过未收金额')
+      if (!hasPrecision(amount, 2) || amount < 0.01) throw new Error('收款金额必须大于等于 0.01')
+      if (amount > Number(row.outstandingAmount)) throw new Error('收款金额不能超过未收金额')
       row.receivedAmount = Number(row.receivedAmount) + amount
       row.outstandingAmount = Number(row.receivableAmount) - Number(row.receivedAmount)
       row.status = Number(row.outstandingAmount) === 0 ? 'PAID' : 'PARTIAL'
     } else if (['customers', 'suppliers', 'users'].includes(module)) {
       if (action === 'enable') row.status = 'ACTIVE'
+      else if (action === 'disable' && module === 'users' && row.username === 'admin') throw new Error('不能停用默认管理员')
       else if (action === 'disable') row.status = 'DISABLED'
       else if (action === 'reset-password' && module === 'users') row.passwordResetAt = new Date().toISOString()
       else throw new Error('未知状态操作')
     } else throw new Error('未知业务操作')
-    return this.update(module, id, row)
+    return wait(commitRow(module, id, row))
   },
 
   async dashboard() {
```

### erp-web\tests\business-table-page.test.ts

`diff
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-6\\erp-web\\tests\\business-table-page.test.ts" "b/E:\\erp-houtai-management-system\\erp-web\\tests\\business-table-page.test.ts"
index 9e03311..b303208 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-6\\erp-web\\tests\\business-table-page.test.ts"
+++ "b/E:\\erp-houtai-management-system\\erp-web\\tests\\business-table-page.test.ts"
@@ -4,7 +4,10 @@ import { createPinia, setActivePinia } from 'pinia'
 import ElementPlus from 'element-plus'
 import BusinessTablePage from '@/components/common/BusinessTablePage.vue'
 import { apiAdapter } from '@/api/adapter'
-import type { BusinessPageConfig, PageResult } from '@/types/common'
+import { salesConfig } from '@/views/pageConfigs'
+import { useAuthStore } from '@/stores/auth'
+import { stateMatrix } from '@/utils/stateMatrix'
+import type { BusinessPageConfig, BusinessRecord, PageResult } from '@/types/common'
 
 const config: BusinessPageConfig = {
   module: 'customers',
@@ -92,4 +95,24 @@ describe('BusinessTablePage data states', () => {
     expect(wrapper.text()).not.toContain('客户列表加载失败')
     wrapper.unmount()
   })
+
+  it.each(['PENDING_REVIEW', 'APPROVED', 'PENDING_SHIP', 'SHIPPED', 'COMPLETED', 'CANCELLED'])('shows sales edit and delete controls only for %s', async (status) => {
+    const pinia = createPinia()
+    const auth = useAuthStore(pinia)
+    auth.user = { id: 1, username: 'admin', realName: '张管理员', roles: ['SUPER_ADMIN'], permissions: [] }
+    vi.spyOn(apiAdapter, 'list').mockResolvedValueOnce({ total: 1, page: 1, pageSize: 10, records: [{ id: 1, status, orderNo: 'SO-1' }] } as unknown as PageResult<BusinessRecord>)
+
+    const wrapper = mount(BusinessTablePage, {
+      attachTo: document.body,
+      props: { config: salesConfig },
+      global: { plugins: [pinia, ElementPlus] },
+    })
+    await flushPromises()
+
+    const labels = wrapper.findAll('.action-link').map((link) => link.text())
+    expect(labels.includes('编辑')).toBe(stateMatrix.sales.editable.includes(status))
+    expect(labels.includes('删除')).toBe(stateMatrix.sales.deletable.includes(status))
+    expect(wrapper.find('.el-dropdown').exists()).toBe(stateMatrix.sales.actions.some((action) => action.from.includes(status)))
+    wrapper.unmount()
+  })
 })
```

### erp-web\tests\mock-service.test.ts

`diff
diff --git "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-6\\erp-web\\tests\\mock-service.test.ts" "b/E:\\erp-houtai-management-system\\erp-web\\tests\\mock-service.test.ts"
index 2cf20fa..a3377df 100644
--- "a/E:\\erp-houtai-management-system\\.superpowers\\sdd\\2026-08-14-erp-comprehensive-remediation-v2\\pre-task-6\\erp-web\\tests\\mock-service.test.ts"
+++ "b/E:\\erp-houtai-management-system\\erp-web\\tests\\mock-service.test.ts"
@@ -55,6 +55,39 @@ describe('mockService', () => {
     expect((await mockService.action('purchase', purchase.records[0].id, 'receive')).status).toBe('RECEIVED')
   })
 
+  it('rejects illegal state writes atomically', async () => {
+    const sales = (await mockService.list('sales', { page: 1, pageSize: 100, status: 'SHIPPED' })).records[0]
+    const purchase = (await mockService.list('purchase', { page: 1, pageSize: 100, status: 'RECEIVED' })).records[0]
+    const production = (await mockService.list('production', { page: 1, pageSize: 100, status: 'COMPLETED' })).records[0]
+
+    await expect(mockService.update('sales', sales.id, { remark: '不能修改' })).rejects.toThrow('仅待审核订单可编辑')
+    await expect(mockService.remove('sales', sales.id)).rejects.toThrow('仅待审核或已取消订单可删除')
+    await expect(mockService.update('purchase', purchase.id, { remark: '不能修改' })).rejects.toThrow('仅待审核订单可编辑')
+    await expect(mockService.update('production', production.id, { remark: '不能修改' })).rejects.toThrow('当前状态不能编辑')
+
+    expect(await mockService.get('sales', sales.id)).toEqual(sales)
+    expect(await mockService.get('purchase', purchase.id)).toEqual(purchase)
+    expect(await mockService.get('production', production.id)).toEqual(production)
+  })
+
+  it('rejects invalid workflow and payment amounts without mutating records', async () => {
+    const released = (await mockService.list('production', { page: 1, pageSize: 100, status: 'PENDING' })).records[0]
+    const receivable = (await mockService.list('receivables', { page: 1, pageSize: 100, status: 'UNPAID' })).records[0]
+    const inventory = (await mockService.list('inventory', { page: 1, pageSize: 100 })).records[0]
+    const beforeReceivable = await mockService.get('receivables', receivable.id)
+    const beforeInventory = await mockService.get('inventory', inventory.id)
+
+    await expect(mockService.action('production', released.id, 'pause')).rejects.toThrow('仅生产中订单可暂停')
+    await expect(mockService.action('production', released.id, 'complete')).rejects.toThrow('仅生产中订单可完成')
+    await expect(mockService.action('receivables', receivable.id, 'receive', { amount: 0.001 })).rejects.toThrow('收款金额必须大于等于 0.01')
+    await expect(mockService.action('receivables', receivable.id, 'receive', { amount: Number(receivable.outstandingAmount) + 0.01 })).rejects.toThrow('收款金额不能超过未收金额')
+    await expect(mockService.action('inventory', inventory.id, 'stock-out', { quantity: Number(inventory.availableQuantity) + 1 })).rejects.toThrow('出库数量不能超过可用库存')
+
+    expect(await mockService.get('production', released.id)).toEqual(released)
+    expect(await mockService.get('receivables', receivable.id)).toEqual(beforeReceivable)
+    expect(await mockService.get('inventory', inventory.id)).toEqual(beforeInventory)
+  })
+
   it('updates stock and recalculates inventory status', async () => {
     const page = await mockService.list('inventory', { page: 1, pageSize: 20 })
     const item = page.records.find((row) => row.status === 'WARNING')!
```

## New Or Unsnapshotted Files


### erp-web\src\utils\validation.ts

`$(System.Collections.Hashtable.Lang)
import type { FormRules } from 'element-plus'
import type { FieldConfig, ValidationRule } from '@/types/common'

const mobilePhone = /^1[3-9]\d{9}$/
const landlinePhone = /^0\d{2,3}-?\d{7,8}$/
const isEmpty = (value: unknown) => value === '' || value === null || value === undefined

export const hasAllowedPrecision = (value: unknown, precision: number) => {
  const number = Number(value)
  if (!Number.isFinite(number)) return false
  const scaled = number * 10 ** precision
  return Math.abs(scaled - Math.round(scaled)) < 1e-8
}

const validateRule = (rule: ValidationRule, value: unknown, values: Record<string, unknown>) => {
  if (rule.kind === 'required') return isEmpty(value) ? rule.message : undefined
  if (isEmpty(value)) return undefined
  if (rule.kind === 'positive') {
    const number = Number(value)
    return !Number.isFinite(number) || number < rule.min || (rule.precision !== undefined && !hasAllowedPrecision(value, rule.precision)) ? rule.message : undefined
  }
  if (rule.kind === 'range') {
    const number = Number(value)
    return !Number.isFinite(number) || number < rule.min || number > rule.max ? rule.message : undefined
  }
  if (rule.kind === 'phone') return mobilePhone.test(String(value)) || landlinePhone.test(String(value)) ? undefined : rule.message
  const other = values[rule.otherKey]
  return !isEmpty(other) && String(value) < String(other) ? rule.message : undefined
}

export const validateFieldValue = (field: FieldConfig, value: unknown, values: Record<string, unknown>) => {
  if (field.required && isEmpty(value)) return `请填写${field.label}`
  for (const rule of field.validation ?? []) {
    const message = validateRule(rule, value, values)
    if (message) return message
  }
  if (!isEmpty(value) && field.type === 'select' && field.options?.length && !field.options.some((option) => option.value === value)) return '状态不在允许范围内'
  return undefined
}

export const validateFormValues = (fields: FieldConfig[], values: Record<string, unknown>) => Object.fromEntries(
  fields.flatMap((field) => {
    const message = validateFieldValue(field, values[field.key], values)
    return message ? [[field.key, message]] : []
  }),
)

export const toFormRules = (fields: FieldConfig[], values?: Record<string, unknown>): FormRules => Object.fromEntries(fields.map((field) => [field.key, [{
  trigger: field.type === 'select' ? 'change' : 'blur',
  validator: (_rule: unknown, value: unknown, callback: (error?: Error) => void, source: Record<string, unknown>) => {
    const message = validateFieldValue(field, value, values ?? source)
    callback(message ? new Error(message) : undefined)
  },
}]]))

```

### erp-web\src\utils\stateMatrix.ts

`$(System.Collections.Hashtable.Lang)
export interface StateAction {
  key: string
  label: string
  from: readonly string[]
  to: string
  error: string
}

export interface ModuleStateMatrix {
  editable: readonly string[]
  deletable: readonly string[]
  actions: readonly StateAction[]
}

export type StateMatrixModule = 'sales' | 'purchase' | 'production'

export const stateMatrix: Record<StateMatrixModule, ModuleStateMatrix> = {
  sales: {
    editable: ['PENDING_REVIEW'],
    deletable: ['PENDING_REVIEW', 'CANCELLED'],
    actions: [
      { key: 'approve', label: '审核', from: ['PENDING_REVIEW'], to: 'PENDING_SHIP', error: '当前状态不能审核' },
      { key: 'ship', label: '发货', from: ['APPROVED', 'PENDING_SHIP'], to: 'SHIPPED', error: '当前状态不能发货' },
    ],
  },
  purchase: {
    editable: ['PENDING_REVIEW'],
    deletable: ['PENDING_REVIEW', 'CANCELLED'],
    actions: [
      { key: 'approve', label: '审核', from: ['PENDING_REVIEW'], to: 'PENDING_RECEIVE', error: '当前状态不能审核' },
      { key: 'receive', label: '收货', from: ['APPROVED', 'PENDING_RECEIVE'], to: 'RECEIVED', error: '当前状态不能收货' },
    ],
  },
  production: {
    editable: ['PENDING', 'RELEASED', 'PAUSED'],
    deletable: ['PENDING', 'CANCELLED'],
    actions: [
      { key: 'release', label: '下达', from: ['PENDING'], to: 'RELEASED', error: '当前状态不能下达' },
      { key: 'start', label: '开始生产', from: ['RELEASED', 'PAUSED'], to: 'IN_PROGRESS', error: '当前状态不能开始生产' },
      { key: 'pause', label: '暂停', from: ['IN_PROGRESS'], to: 'PAUSED', error: '仅生产中订单可暂停' },
      { key: 'complete', label: '完成', from: ['IN_PROGRESS'], to: 'COMPLETED', error: '仅生产中订单可完成' },
    ],
  },
}

export const allowsState = (module: StateMatrixModule, operation: 'editable' | 'deletable', status: unknown) =>
  stateMatrix[module][operation].includes(String(status))

export const workflowAction = (module: StateMatrixModule, action: string, status: unknown) =>
  stateMatrix[module].actions.find((candidate) => candidate.key === action && candidate.from.includes(String(status)))

```

### erp-web\tests\validation.test.ts

`$(System.Collections.Hashtable.Lang)
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import ElementPlus from 'element-plus'
import BusinessTablePage from '@/components/common/BusinessTablePage.vue'
import RecordDrawer from '@/components/common/RecordDrawer.vue'
import { validateFormValues } from '@/utils/validation'
import { apiAdapter } from '@/api/adapter'
import type { BusinessPageConfig, FieldConfig, PageResult } from '@/types/common'

const fields: FieldConfig[] = [
  { key: 'quantity', label: '数量', type: 'number', validation: [{ kind: 'positive', min: 1, precision: 0, message: '数量必须为正整数' }] },
  { key: 'amount', label: '金额', type: 'number', validation: [{ kind: 'positive', min: 0.01, precision: 2, message: '金额至少为 0.01，且最多两位小数' }] },
  { key: 'discount', label: '折扣', type: 'number', validation: [{ kind: 'positive', min: 0.01, precision: 2, message: '折扣最多两位小数' }, { kind: 'range', min: 0.01, max: 100, message: '折扣必须在 0.01 到 100 之间' }] },
  { key: 'orderDate', label: '订单日期', type: 'date', required: true },
  { key: 'deliveryDate', label: '交货日期', type: 'date', required: true, validation: [{ kind: 'dateAfterOrEqual', otherKey: 'orderDate', message: '交货日期不得早于订单日期' }] },
  { key: 'phone', label: '联系电话', validation: [{ kind: 'phone', message: '请输入正确的联系电话' }] },
  { key: 'status', label: '状态', type: 'select', options: [{ label: '正常', value: 'ACTIVE' }, { label: '停用', value: 'DISABLED' }], required: true },
]

const errorFor = (values: Record<string, unknown>, key: string) => validateFormValues(fields, values)[key]

describe('form validation', () => {
  it('rejects zero quantity, negative money and values with more than two decimal places', () => {
    expect(errorFor({ quantity: 0 }, 'quantity')).toBe('数量必须为正整数')
    expect(errorFor({ amount: -1 }, 'amount')).toBe('金额至少为 0.01，且最多两位小数')
    expect(errorFor({ amount: 1.001 }, 'amount')).toBe('金额至少为 0.01，且最多两位小数')
  })

  it('rejects discounts outside the inclusive browser range', () => {
    expect(errorFor({ discount: 0 }, 'discount')).toBe('折扣最多两位小数')
    expect(errorFor({ discount: 101 }, 'discount')).toBe('折扣必须在 0.01 到 100 之间')
    expect(errorFor({ discount: 99.999 }, 'discount')).toBe('折扣最多两位小数')
  })

  it('rejects reverse dates, invalid phones and statuses outside the allow-list', () => {
    expect(errorFor({ orderDate: '2024-06-10', deliveryDate: '2024-06-09' }, 'deliveryDate')).toBe('交货日期不得早于订单日期')
    expect(errorFor({ phone: '123456' }, 'phone')).toBe('请输入正确的联系电话')
    expect(errorFor({ phone: '010-12345678' }, 'phone')).toBeUndefined()
    expect(errorFor({ status: 'PENDING' }, 'status')).toBe('状态不在允许范围内')
  })
})

const page = (): PageResult<{ id: number; amount: number }> => ({ total: 0, page: 1, pageSize: 10, records: [] })
const invalidCreateConfig: BusinessPageConfig = {
  module: 'customers',
  title: '校验测试',
  searchFields: [],
  columns: [{ key: 'amount', label: '金额' }],
  formFields: [{ key: 'amount', label: '金额', required: true, validation: [{ kind: 'positive', min: 0.01, precision: 2, message: '金额至少为 0.01，且最多两位小数' }] }],
  canCreate: true,
  canExport: false,
  canEdit: false,
  canDelete: false,
}

describe('RecordDrawer submission boundary', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.stubGlobal('matchMedia', vi.fn().mockReturnValue({ matches: false, addEventListener: vi.fn(), removeEventListener: vi.fn() }))
    vi.stubGlobal('ResizeObserver', class { observe() {} unobserve() {} disconnect() {} })
  })

  afterEach(() => {
    vi.restoreAllMocks()
    vi.unstubAllGlobals()
    document.body.replaceChildren()
  })

  it('does not call the adapter when the drawer form is invalid', async () => {
    vi.spyOn(apiAdapter, 'list').mockResolvedValue(page() as never)
    const create = vi.spyOn(apiAdapter, 'create').mockResolvedValue({ id: 1 } as never)
    const wrapper = mount(BusinessTablePage, {
      attachTo: document.body,
      props: { config: invalidCreateConfig },
      global: { plugins: [createPinia(), ElementPlus] },
    })
    await flushPromises()

    await wrapper.findAll('button').find((button) => button.text().includes('新增'))!.trigger('click')
    await flushPromises()
    await wrapper.find('.el-drawer .el-input input').setValue('-1')
    await wrapper.findAll('button').find((button) => button.text() === '保存')!.trigger('click')
    await flushPromises()

    expect(create).not.toHaveBeenCalled()
    wrapper.unmount()
  })

  it('shows a cross-field date error and does not emit an invalid record', async () => {
    const wrapper = mount(RecordDrawer, {
      attachTo: document.body,
      props: {
        modelValue: true,
        title: '日期校验',
        mode: 'edit',
        fields: fields.filter((field) => ['orderDate', 'deliveryDate'].includes(field.key)),
        record: { id: 1, orderDate: '2024-06-10', deliveryDate: '2024-06-09' },
      },
      global: { plugins: [ElementPlus] },
    })
    await flushPromises()

    await wrapper.findAll('button').find((button) => button.text() === '保存')!.trigger('click')
    await flushPromises()
    await wrapper.vm.$nextTick()

    expect(wrapper.emitted('submit')).toBeUndefined()
    await vi.waitFor(() => expect(document.body.textContent).toContain('交货日期不得早于订单日期'))
    wrapper.unmount()
  })
})

```

### erp-web\tests\state-matrix.test.ts

`$(System.Collections.Hashtable.Lang)
import { describe, expect, it } from 'vitest'
import { salesConfig, purchaseConfig, productionConfig } from '@/views/pageConfigs'
import { stateMatrix } from '@/utils/stateMatrix'
import type { BusinessPageConfig, BusinessRecord } from '@/types/common'

const row = (status: string): BusinessRecord => ({ id: 1, status })
const allows = (rule: BusinessPageConfig['canEdit'] | BusinessPageConfig['canDelete'], value: BusinessRecord) =>
  typeof rule === 'function' ? rule(value) : rule !== false
const actionKeys = (config: BusinessPageConfig, status: string) =>
  (config.rowActions ?? []).filter((action) => !action.visible || action.visible(row(status))).map((action) => action.key)

describe('frozen state matrix', () => {
  it.each([
    ['sales', salesConfig, ['PENDING_REVIEW', 'APPROVED', 'PENDING_SHIP', 'SHIPPED', 'COMPLETED', 'CANCELLED']],
    ['purchase', purchaseConfig, ['PENDING_REVIEW', 'APPROVED', 'PENDING_RECEIVE', 'RECEIVED', 'COMPLETED', 'CANCELLED']],
    ['production', productionConfig, ['PENDING', 'RELEASED', 'IN_PROGRESS', 'PAUSED', 'COMPLETED', 'CANCELLED']],
  ] as const)('%s page config consumes the one state matrix for every state', (module, config, statuses) => {
    statuses.forEach((status) => {
      expect(allows(config.canEdit, row(status))).toBe(stateMatrix[module].editable.includes(status))
      expect(allows(config.canDelete, row(status))).toBe(stateMatrix[module].deletable.includes(status))
      expect(actionKeys(config, status)).toEqual(stateMatrix[module].actions.filter((action) => action.from.includes(status)).map((action) => action.key))
    })
  })

  it('includes the released production status with the shared StatusTag label', () => {
    const released = productionConfig.searchFields.find((field) => field.key === 'status')!.options!.find((option) => option.value === 'RELEASED')
    expect(released).toMatchObject({ label: '已下达', value: 'RELEASED' })
  })
})

```

### erp-web\tests\record-drawer.test.ts

`$(System.Collections.Hashtable.Lang)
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
    await vi.waitFor(() => expect(document.body.textContent).toContain('请填写客户'))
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

  it('does not derive a sales price from product unit cost', async () => {
    const createWrapper = mountDrawer()
    await flushPromises()
    const createProduct = createWrapper.findAllComponents({ name: 'ElSelect' })[1]
    createProduct.vm.$emit('change', 9)
    await flushPromises()
    expect((createWrapper.findAll('.item-row .el-input-number input')[1].element as HTMLInputElement).value).toBe('')
    createWrapper.unmount()

    const editWrapper = mount(RecordDrawer, {
      attachTo: document.body,
      props: {
        modelValue: true,
        title: '销售订单',
        mode: 'edit',
        fields: salesConfig.formFields,
        orderItems: true,
        record: { id: 1, customerId: 7, customerName: '动态客户', items: [{ itemId: 8, productName: '原商品', quantity: 1, unitPrice: 555, discount: 100 }] },
      },
      global: { plugins: [ElementPlus] },
    })
    await flushPromises()
    const editProduct = editWrapper.findAllComponents({ name: 'ElSelect' })[1]
    editProduct.vm.$emit('change', 9)
    await flushPromises()
    expect(Number((editWrapper.findAll('.item-row .el-input-number input')[1].element as HTMLInputElement).value)).toBe(555)
    editWrapper.unmount()
  })
})

```
