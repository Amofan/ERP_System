import type { BusinessPageConfig, BusinessRecord, OptionItem } from '@/types/common'

const activeOptions: OptionItem[] = [{ label: '正常', value: 'ACTIVE' }, { label: '停用', value: 'DISABLED' }]
const commonText = (key: string, label: string, required = false) => ({ key, label, required })
const date = (key: string, label: string, required = false) => ({ key, label, type: 'date' as const, required })
const number = (key: string, label: string, required = false) => ({ key, label, type: 'number' as const, min: 0, required })
const statusSearch = (options: OptionItem[]) => ({ key: 'status', label: '状态', type: 'select' as const, options, placeholder: '全部' })
const is = (...statuses: string[]) => (row: BusinessRecord) => statuses.includes(String(row.status))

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
  formFields: [{ key: 'customerId', label: '客户', type: 'select', required: true, options: ['北京科技有限公司','上海贸易有限公司','广州电子有限公司','深圳创新科技有限公司','杭州软件有限公司'].map((label, index) => ({ label, value: index + 1 })) }, date('orderDate', '订单日期', true), date('deliveryDate', '交货日期', true), { key: 'remark', label: '备注', type: 'textarea', span: 24 }],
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
  formFields: [{ key: 'supplierId', label: '供应商', type: 'select', required: true, options: ['广州恒源贸易有限公司','深圳协创物料有限公司','上海华信贸易有限公司','北京金象有限公司','杭州新材料有限公司'].map((label, index) => ({ label, value: index + 1 })) }, number('totalAmount', '采购金额', true), date('orderDate', '采购日期', true), date('expectedArrivalDate', '预计到货日', true), { key: 'remark', label: '备注', type: 'textarea', span: 24 }],
  rowActions: [
    { key: 'approve', label: '审核', permission: 'purchase:order:approve', visible: is('PENDING_REVIEW') },
    { key: 'receive', label: '收货', permission: 'purchase:order:receive', visible: is('APPROVED', 'PENDING_RECEIVE') },
  ],
}

export const inventoryConfig: BusinessPageConfig = {
  module: 'inventory', title: '库存列表', canCreate: false, canExport: true, exportPermission: 'inventory:item:list', canEdit: false, canDelete: false,
  searchFields: [commonText('sku', '商品编号'), commonText('productName', '商品名称'), commonText('category', '商品分类'), statusSearch([{ label: '正常', value: 'NORMAL' }, { label: '预警', value: 'WARNING' }, { label: '缺货', value: 'OUT_OF_STOCK' }])],
  columns: [
    { key: 'sku', label: '商品编号', minWidth: 90 }, { key: 'productName', label: '商品名称', minWidth: 140 }, { key: 'category', label: '商品分类', minWidth: 110 },
    { key: 'specification', label: '规格型号', minWidth: 110 }, { key: 'unit', label: '单位', width: 65, align: 'center' },
    { key: 'quantity', label: '库存数量', minWidth: 90, align: 'right', format: 'number' }, { key: 'availableQuantity', label: '可用库存', minWidth: 90, align: 'right', format: 'number' },
    { key: 'status', label: '库存状态', minWidth: 90, format: 'status' },
  ],
  formFields: [commonText('sku', '商品编号', true), commonText('productName', '商品名称', true), commonText('category', '商品分类', true), commonText('specification', '规格型号'), commonText('unit', '单位'), number('quantity', '库存数量'), number('availableQuantity', '可用库存'), number('warningThreshold', '预警阈值')],
  rowActions: [{ key: 'stock-in', label: '入库', permission: 'inventory:stock:in' }, { key: 'stock-out', label: '出库', permission: 'inventory:stock:out' }],
}

export const productionConfig: BusinessPageConfig = {
  module: 'production', title: '生产订单', canCreate: true, canExport: false, createPermission: 'production:order:create', updatePermission: 'production:order:update', deletePermission: 'production:order:delete',
  searchFields: [commonText('orderNo', '订单编号'), commonText('productName', '产品名称'), statusSearch([{ label: '待下达', value: 'PENDING' }, { label: '生产中', value: 'IN_PROGRESS' }, { label: '已暂停', value: 'PAUSED' }, { label: '已完成', value: 'COMPLETED' }, { label: '已取消', value: 'CANCELLED' }]), { key: 'dateRange', label: '计划日期', type: 'dateRange' }],
  columns: [
    { key: 'orderNo', label: '生产订单号', minWidth: 145 }, { key: 'productName', label: '产品名称', minWidth: 150 }, { key: 'plannedQuantity', label: '计划数量', minWidth: 100, format: 'number' },
    { key: 'plannedStartDate', label: '计划开始日期', minWidth: 115 }, { key: 'plannedEndDate', label: '计划结束日期', minWidth: 115 }, { key: 'status', label: '状态', minWidth: 90, format: 'status' },
  ],
  formFields: [commonText('productName', '产品名称', true), number('plannedQuantity', '计划数量', true), date('plannedStartDate', '计划开始日期', true), date('plannedEndDate', '计划结束日期', true), { key: 'remark', label: '备注', type: 'textarea', span: 24 }],
  rowActions: [
    { key: 'release', label: '下达', permission: 'production:order:update', visible: is('PENDING') }, { key: 'start', label: '开始生产', permission: 'production:order:update', visible: is('RELEASED', 'PAUSED') },
    { key: 'pause', label: '暂停', permission: 'production:order:update', visible: is('IN_PROGRESS') }, { key: 'complete', label: '完成', permission: 'production:order:update', visible: is('IN_PROGRESS') },
  ],
}

export const receivableConfig: BusinessPageConfig = {
  module: 'receivables', title: '应收账款', canCreate: false, canExport: true, exportPermission: 'finance:receivable:list', canEdit: false, canDelete: false,
  searchFields: [commonText('customerName', '客户名称'), commonText('billNo', '单据编号'), statusSearch([{ label: '未收款', value: 'UNPAID' }, { label: '部分收款', value: 'PARTIAL' }, { label: '已收款', value: 'PAID' }, { label: '已逾期', value: 'OVERDUE' }]), { key: 'dateRange', label: '到期日期', type: 'dateRange' }],
  columns: [
    { key: 'customerName', label: '客户名称', minWidth: 170 }, { key: 'billNo', label: '应收单号', minWidth: 140 }, { key: 'receivableAmount', label: '应收金额', minWidth: 110, format: 'money' },
    { key: 'receivedAmount', label: '已收金额', minWidth: 110, format: 'money' }, { key: 'outstandingAmount', label: '剩余金额', minWidth: 110, format: 'money' },
    { key: 'dueDate', label: '到期日期', minWidth: 105 }, { key: 'status', label: '状态', minWidth: 90, format: 'status' },
  ],
  formFields: [commonText('customerName', '客户名称'), commonText('billNo', '应收单号'), number('receivableAmount', '应收金额'), number('receivedAmount', '已收金额'), number('outstandingAmount', '剩余金额'), date('dueDate', '到期日期')],
  rowActions: [{ key: 'receive', label: '登记收款', permission: 'finance:receivable:receive', visible: (row) => row.status !== 'PAID' }],
}

const partyFields = (kind: 'customer' | 'supplier') => [
  commonText(`${kind}Name`, kind === 'customer' ? '客户名称' : '供应商名称', true),
  { key: `${kind}Type`, label: kind === 'customer' ? '客户类型' : '供应商类型', type: 'select' as const, required: true, options: kind === 'customer' ? [{ label: '制造企业', value: '制造企业' }, { label: '贸易企业', value: '贸易企业' }, { label: '科技企业', value: '科技企业' }] : [{ label: '原材料供应商', value: '原材料供应商' }, { label: '设备供应商', value: '设备供应商' }, { label: '服务供应商', value: '服务供应商' }] },
  commonText('contactName', '联系人', true), commonText('phone', '联系电话', true), { key: 'status', label: '状态', type: 'select' as const, options: activeOptions, required: true }, commonText('address', '地址'), { key: 'remark', label: '备注', type: 'textarea' as const, span: 24 },
]
const partyConfig = (module: 'customers' | 'suppliers'): BusinessPageConfig => {
  const isCustomer = module === 'customers'; const prefix = isCustomer ? 'customer' : 'supplier'; const label = isCustomer ? '客户' : '供应商'
  return { module, title: `${label}列表`, canCreate: true, canExport: true, exportPermission: `${prefix}:list`, createPermission: `${prefix}:create`, updatePermission: `${prefix}:update`, deletePermission: `${prefix}:delete`, searchFields: [commonText(`${prefix}Name`, `${label}名称`), commonText(`${prefix}Code`, `${label}编码`), commonText(`${prefix}Type`, `${label}类型`), statusSearch(activeOptions)], columns: [{ key: `${prefix}Code`, label: `${label}编码`, minWidth: 100 }, { key: `${prefix}Name`, label: `${label}名称`, minWidth: 190 }, { key: `${prefix}Type`, label: `${label}类型`, minWidth: 120 }, { key: 'contactName', label: '联系人', minWidth: 90 }, { key: 'phone', label: '联系电话', minWidth: 125 }, { key: 'status', label: '状态', minWidth: 80, format: 'status' }], formFields: partyFields(prefix), rowActions: [{ key: 'enable', label: '启用', permission: `${prefix}:update`, visible: is('DISABLED') }, { key: 'disable', label: '停用', permission: `${prefix}:update`, visible: is('ACTIVE') }] }
}
export const customerConfig = partyConfig('customers')
export const supplierConfig = partyConfig('suppliers')

export const userConfig: BusinessPageConfig = {
  module: 'users', title: '用户管理', canCreate: true, canExport: true, exportPermission: 'system:user:list', createPermission: 'system:user:create', updatePermission: 'system:user:update', deletePermission: 'system:user:delete',
  searchFields: [commonText('username', '用户名'), commonText('realName', '姓名'), commonText('phone', '手机号'), statusSearch(activeOptions)],
  columns: [{ key: 'username', label: '用户名', minWidth: 105 }, { key: 'realName', label: '姓名', minWidth: 90 }, { key: 'role', label: '角色', minWidth: 120 }, { key: 'phone', label: '手机号', minWidth: 125 }, { key: 'department', label: '部门', minWidth: 100 }, { key: 'status', label: '状态', minWidth: 80, format: 'status' }],
  formFields: [commonText('username', '用户名', true), commonText('realName', '姓名', true), { key: 'role', label: '角色', type: 'select', required: true, options: ['系统管理员', '销售经理', '采购经理', '仓库主管', '生产主管', '财务主管'].map((value) => ({ label: value, value })) }, commonText('phone', '手机号', true), { key: 'department', label: '部门', type: 'select', required: true, options: ['管理部', '销售部', '采购部', '仓储部', '生产部', '财务部'].map((value) => ({ label: value, value })) }, { key: 'status', label: '状态', type: 'select', options: activeOptions, required: true }],
  rowActions: [{ key: 'reset-password', label: '重置密码', permission: 'system:user:reset-password' }, { key: 'enable', label: '启用', permission: 'system:user:update', visible: is('DISABLED') }, { key: 'disable', label: '停用', permission: 'system:user:update', visible: is('ACTIVE') }],
}
