import type { BusinessPageConfig, BusinessRecord, OptionItem } from '@/types/common'
import { allowsState, stateMatrix, type StateMatrixModule } from '@/utils/stateMatrix'

const activeOptions: OptionItem[] = [{ label: '正常', value: 'ACTIVE' }, { label: '停用', value: 'DISABLED' }]
const commonText = (key: string, label: string, required = false) => ({ key, label, required })
const date = (key: string, label: string, required = false) => ({ key, label, type: 'date' as const, required })
const number = (key: string, label: string, required = false) => ({ key, label, type: 'number' as const, min: 0, required })
const statusSearch = (options: OptionItem[]) => ({ key: 'status', label: '状态', type: 'select' as const, options, placeholder: '全部' })
const is = (...statuses: string[]) => (row: BusinessRecord) => statuses.includes(String(row.status))
const stateRule = (module: StateMatrixModule, operation: 'editable' | 'deletable') => (row: BusinessRecord) => allowsState(module, operation, row.status)
const workflowActions = (module: StateMatrixModule, permission: string) => stateMatrix[module].actions.map((action) => ({
  key: action.key,
  label: action.label,
  permission,
  visible: (row: BusinessRecord) => action.from.includes(String(row.status)),
}))

export const salesConfig: BusinessPageConfig = {
  module: 'sales', title: '家具销售订单', canCreate: true, canExport: true, exportPermission: 'sales:order:list', createPermission: 'sales:order:create', updatePermission: 'sales:order:update', deletePermission: 'sales:order:delete',
  canEdit: stateRule('sales', 'editable'), canDelete: stateRule('sales', 'deletable'),
  searchFields: [commonText('orderNo', '订单编号'), commonText('customerName', '客户/经销商'), statusSearch([
    { label: '待确认', value: 'PENDING_REVIEW' }, { label: '待备料', value: 'APPROVED' }, { label: '待发货', value: 'PENDING_SHIP' }, { label: '配送中', value: 'SHIPPED' }, { label: '已交付', value: 'COMPLETED' }, { label: '已取消', value: 'CANCELLED' },
  ]), { key: 'dateRange', label: '订单日期', type: 'dateRange' }],
  columns: [
    { key: 'orderNo', label: '订单编号', minWidth: 140 }, { key: 'customerName', label: '客户/经销商', minWidth: 170 },
    { key: 'totalAmount', label: '订单金额', minWidth: 115, format: 'money' }, { key: 'orderDate', label: '订单日期', minWidth: 105 },
    { key: 'deliveryDate', label: '交付日期', minWidth: 105 }, { key: 'status', label: '交付状态', minWidth: 100, format: 'status' },
  ],
  formFields: [{ key: 'customerId', label: '客户/经销商', type: 'select', required: true, lookup: 'customers', displayKey: 'customerName' }, date('orderDate', '订单日期', true), { ...date('deliveryDate', '交付日期', true), validation: [{ kind: 'dateAfterOrEqual' as const, otherKey: 'orderDate', message: '交付日期不得早于订单日期' }] }, { key: 'remark', label: '交付备注', type: 'textarea', span: 24 }],
  rowActions: workflowActions('sales', 'sales:order:approve').map((action) => ({ ...action, permission: action.key === 'ship' ? 'sales:order:ship' : action.permission })),
}

export const purchaseConfig: BusinessPageConfig = {
  module: 'purchase', title: '原材料采购单', canCreate: true, canExport: true, exportPermission: 'purchase:order:list', createPermission: 'purchase:order:create', updatePermission: 'purchase:order:update', deletePermission: 'purchase:order:delete',
  canEdit: stateRule('purchase', 'editable'), canDelete: stateRule('purchase', 'deletable'),
  searchFields: [commonText('orderNo', '采购单号'), commonText('supplierName', '供应品类/供应商'), statusSearch([
    { label: '待确认', value: 'PENDING_REVIEW' }, { label: '待到货', value: 'APPROVED' }, { label: '待验收入库', value: 'PENDING_RECEIVE' }, { label: '已到货', value: 'RECEIVED' }, { label: '已完成', value: 'COMPLETED' },
  ]), { key: 'dateRange', label: '采购日期', type: 'dateRange' }],
  columns: [
    { key: 'orderNo', label: '采购单号', minWidth: 140 }, { key: 'supplierName', label: '原料与配件供应商', minWidth: 190 },
    { key: 'totalAmount', label: '采购金额', minWidth: 115, format: 'money' }, { key: 'orderDate', label: '采购日期', minWidth: 105 },
    { key: 'expectedArrivalDate', label: '承诺到货日', minWidth: 110 }, { key: 'status', label: '到货状态', minWidth: 100, format: 'status' },
  ],
  formFields: [{ key: 'supplierId', label: '原料与配件供应商', type: 'select', required: true, lookup: 'suppliers', displayKey: 'supplierName' }, { ...number('totalAmount', '采购金额', true), validation: [{ kind: 'positive' as const, min: 0.01, precision: 2, message: '采购金额至少为 0.01，且最多两位小数' }] }, date('orderDate', '采购日期', true), { ...date('expectedArrivalDate', '承诺到货日', true), validation: [{ kind: 'dateAfterOrEqual' as const, otherKey: 'orderDate', message: '承诺到货日不得早于采购日期' }] }, { key: 'remark', label: '采购备注', type: 'textarea', span: 24 }],
  rowActions: workflowActions('purchase', 'purchase:order:approve').map((action) => ({ ...action, permission: action.key === 'receive' ? 'purchase:order:receive' : action.permission })),
}

export const inventoryConfig: BusinessPageConfig = {
  module: 'inventory', title: '成品与物料库存', canCreate: false, canExport: true, exportPermission: 'inventory:item:list', canEdit: false, canDelete: false,
  searchFields: [commonText('sku', '物料/成品编码'), commonText('productName', '物料/成品名称'), commonText('category', '库存类别'), statusSearch([{ label: '库存充足', value: 'NORMAL' }, { label: '库存预警', value: 'WARNING' }, { label: '缺货', value: 'OUT_OF_STOCK' }])],
  columns: [
    { key: 'sku', label: '物料/成品编码', minWidth: 120 }, { key: 'productName', label: '物料/成品名称', minWidth: 150 }, { key: 'category', label: '库存类别', minWidth: 110 },
    { key: 'specification', label: '规格尺寸', minWidth: 120 }, { key: 'unit', label: '计量单位', width: 80, align: 'center' },
    { key: 'quantity', label: '库存数量', minWidth: 90, align: 'right', format: 'number' }, { key: 'availableQuantity', label: '可用库存', minWidth: 90, align: 'right', format: 'number' },
    { key: 'status', label: '库存状态', minWidth: 90, format: 'status' },
  ],
  formFields: [commonText('sku', '物料/成品编码', true), commonText('productName', '物料/成品名称', true), commonText('category', '库存类别', true), commonText('specification', '规格尺寸'), commonText('unit', '计量单位'), number('quantity', '库存数量'), number('availableQuantity', '可用库存'), number('warningThreshold', '预警阈值')],
  rowActions: [{ key: 'stock-in', label: '入库', permission: 'inventory:stock:in' }, { key: 'stock-out', label: '出库', permission: 'inventory:stock:out' }],
}

export const productionConfig: BusinessPageConfig = {
  module: 'production', title: '家具生产任务', canCreate: true, canExport: false, createPermission: 'production:order:create', updatePermission: 'production:order:update', deletePermission: 'production:order:delete',
  canEdit: stateRule('production', 'editable'), canDelete: stateRule('production', 'deletable'),
  searchFields: [commonText('orderNo', '任务单号'), commonText('productName', '家具款式'), statusSearch([{ label: '待排产', value: 'PENDING' }, { label: '待生产', value: 'RELEASED' }, { label: '生产中', value: 'IN_PROGRESS' }, { label: '已暂停', value: 'PAUSED' }, { label: '待质检', value: 'COMPLETED' }, { label: '已取消', value: 'CANCELLED' }]), { key: 'dateRange', label: '计划周期', type: 'dateRange' }],
  columns: [
    { key: 'orderNo', label: '生产任务单号', minWidth: 145 }, { key: 'productName', label: '家具款式', minWidth: 150 }, { key: 'plannedQuantity', label: '计划数量', minWidth: 100, format: 'number' },
    { key: 'plannedStartDate', label: '计划开工日', minWidth: 115 }, { key: 'plannedEndDate', label: '预计完工日', minWidth: 115 }, { key: 'status', label: '生产状态', minWidth: 90, format: 'status' },
  ],
  formFields: [commonText('productName', '家具款式', true), { ...number('plannedQuantity', '计划数量', true), validation: [{ kind: 'positive' as const, min: 1, precision: 0, message: '计划数量必须为正整数' }] }, date('plannedStartDate', '计划开工日', true), { ...date('plannedEndDate', '预计完工日', true), validation: [{ kind: 'dateAfterOrEqual' as const, otherKey: 'plannedStartDate', message: '预计完工日不得早于计划开工日' }] }, { key: 'remark', label: '工艺备注', type: 'textarea', span: 24 }],
  rowActions: workflowActions('production', 'production:order:update'),
}

export const receivableConfig: BusinessPageConfig = {
  module: 'receivables', title: '客户回款管理', canCreate: false, canExport: true, exportPermission: 'finance:receivable:list', canEdit: false, canDelete: false,
  searchFields: [commonText('customerName', '客户名称'), commonText('billNo', '单据编号'), statusSearch([{ label: '未收款', value: 'UNPAID' }, { label: '部分收款', value: 'PARTIAL' }, { label: '已收款', value: 'PAID' }, { label: '已逾期', value: 'OVERDUE' }]), { key: 'dateRange', label: '到期日期', type: 'dateRange' }],
  columns: [
    { key: 'customerName', label: '客户/经销商', minWidth: 170 }, { key: 'billNo', label: '回款单号', minWidth: 140 }, { key: 'receivableAmount', label: '合同金额', minWidth: 110, format: 'money' },
    { key: 'receivedAmount', label: '已回款', minWidth: 110, format: 'money' }, { key: 'outstandingAmount', label: '待回款', minWidth: 110, format: 'money' },
    { key: 'dueDate', label: '约定回款日', minWidth: 105 }, { key: 'status', label: '回款状态', minWidth: 100, format: 'status' },
  ],
  formFields: [commonText('customerName', '客户/经销商'), commonText('billNo', '回款单号'), number('receivableAmount', '合同金额'), number('receivedAmount', '已回款'), number('outstandingAmount', '待回款'), date('dueDate', '约定回款日')],
  rowActions: [{ key: 'receive', label: '登记收款', permission: 'finance:receivable:receive', visible: (row) => row.status !== 'PAID' }],
}

const partyFields = (kind: 'customer' | 'supplier') => [
  commonText(`${kind}Name`, kind === 'customer' ? '客户名称' : '供应商名称', true),
  { key: `${kind}Type`, label: kind === 'customer' ? '客户类型' : '供应品类', type: 'select' as const, required: true, options: kind === 'customer' ? [{ label: '家居经销商', value: '制造企业' }, { label: '定制客户', value: '贸易企业' }, { label: '工程客户', value: '科技企业' }] : [{ label: '板材与木料', value: '原材料供应商' }, { label: '五金与生产设备', value: '设备供应商' }, { label: '面料与配套服务', value: '服务供应商' }] },
  commonText('contactName', '联系人', true), { ...commonText('phone', '联系电话', true), validation: [{ kind: 'phone' as const, message: '请输入正确的联系电话' }] }, { key: 'status', label: '状态', type: 'select' as const, options: activeOptions, required: true }, commonText('address', '地址'), { key: 'remark', label: '备注', type: 'textarea' as const, span: 24 },
]
const partyConfig = (module: 'customers' | 'suppliers'): BusinessPageConfig => {
  const isCustomer = module === 'customers'; const prefix = isCustomer ? 'customer' : 'supplier'; const label = isCustomer ? '客户' : '供应商'; const title = isCustomer ? '经销商与定制客户' : '原料与配件供应商'
  return { module, title, canCreate: true, canExport: true, exportPermission: `${prefix}:list`, createPermission: `${prefix}:create`, updatePermission: `${prefix}:update`, deletePermission: `${prefix}:delete`, canEdit: true, canDelete: (row) => Number(row.businessReferenceCount ?? 1) === 0, searchFields: [commonText(`${prefix}Name`, `${label}名称`), commonText(`${prefix}Code`, `${label}编码`), commonText(`${prefix}Type`, isCustomer ? '客户类型' : '供应品类'), statusSearch(activeOptions)], columns: [{ key: `${prefix}Code`, label: `${label}编码`, minWidth: 100 }, { key: `${prefix}Name`, label: `${label}名称`, minWidth: 190 }, { key: `${prefix}Type`, label: isCustomer ? '客户类型' : '供应品类', minWidth: 120 }, { key: 'contactName', label: '联系人', minWidth: 90 }, { key: 'phone', label: '联系电话', minWidth: 125 }, { key: 'status', label: '合作状态', minWidth: 80, format: 'status' }], formFields: partyFields(prefix), rowActions: [{ key: 'enable', label: '启用', permission: `${prefix}:update`, visible: is('DISABLED') }, { key: 'disable', label: '停用', permission: `${prefix}:update`, visible: is('ACTIVE') }] }
}
export const customerConfig = partyConfig('customers')
export const supplierConfig = partyConfig('suppliers')

export const userConfig: BusinessPageConfig = {
  module: 'users', title: '企业组织与权限', canCreate: true, canExport: true, exportPermission: 'system:user:list', createPermission: 'system:user:create', updatePermission: 'system:user:update', deletePermission: 'system:user:delete',
  canEdit: true, canDelete: (row) => row.username !== 'admin',
  searchFields: [commonText('username', '用户名'), commonText('realName', '姓名'), commonText('phone', '手机号'), statusSearch(activeOptions)],
  columns: [{ key: 'username', label: '用户名', minWidth: 105 }, { key: 'realName', label: '姓名', minWidth: 90 }, { key: 'roleName', label: '角色', minWidth: 120 }, { key: 'phone', label: '手机号', minWidth: 125 }, { key: 'departmentName', label: '部门', minWidth: 100 }, { key: 'status', label: '状态', minWidth: 80, format: 'status' }],
  formFields: [commonText('username', '用户名', true), commonText('realName', '姓名', true), { key: 'roleId', label: '角色', type: 'select', required: true, lookup: 'roles', displayKey: 'roleName' }, { ...commonText('phone', '手机号', true), validation: [{ kind: 'phone' as const, message: '请输入正确的手机号' }] }, { key: 'departmentId', label: '部门', type: 'select', required: true, lookup: 'departments', displayKey: 'departmentName' }, { key: 'status', label: '状态', type: 'select', options: activeOptions, required: true }],
  rowActions: [{ key: 'reset-password', label: '重置密码', permission: 'system:user:reset-password' }, { key: 'enable', label: '启用', permission: 'system:user:update', visible: is('DISABLED') }, { key: 'disable', label: '停用', permission: 'system:user:update', visible: (row) => row.status === 'ACTIVE' && row.username !== 'admin' }],
}
