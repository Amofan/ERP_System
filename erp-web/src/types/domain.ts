export interface AuditedRecord {
  id: number
  createdAt: string
  updatedAt: string
}

export type ActiveStatus = 'ACTIVE' | 'DISABLED'
export type Money = number

export interface SalesOrderItem {
  id: number
  orderId: number
  itemId: number
  sku: string
  productName: string
  quantity: number
  unitPrice: number
  discount: number
  amount: number
}

export interface SalesOrder {
  id: number
  orderNo: string
  customerId: number
  customerName: string
  totalAmount: number
  orderDate: string
  deliveryDate: string | null
  status: string
  remark: string | null
  createdBy: number | null
  createdAt: string
  updatedAt: string
  items: SalesOrderItem[]
}

export interface PurchaseOrder {
  id: number
  orderNo: string
  supplierId: number
  supplierName: string
  totalAmount: number
  orderDate: string
  expectedArrivalDate: string | null
  status: string
  remark: string | null
  createdBy: number | null
  createdAt: string
  updatedAt: string
}

export interface InventoryItem {
  id: number
  sku: string
  productName: string
  category: string | null
  specification: string | null
  unit: string | null
  quantity: number
  availableQuantity: number
  warningThreshold: number
  status: string
  createdAt: string
  updatedAt: string
}

export interface ProductionOrder {
  id: number
  orderNo: string
  productName: string
  plannedQuantity: number
  plannedStartDate: string | null
  plannedEndDate: string | null
  status: string
  remark: string | null
  createdBy: number | null
  createdAt: string
  updatedAt: string
}

export interface Receivable {
  id: number
  billNo: string
  customerId: number
  customerName: string
  receivableAmount: number
  receivedAmount: number
  outstandingAmount: number
  dueDate: string | null
  status: string
  createdAt: string
  updatedAt: string
}

export interface ReceivableStatistics {
  total: number
  monthAdded: number
  received: number
  overdue: number
}

export interface Customer {
  id: number
  customerCode: string
  customerName: string
  customerType: string | null
  contactName: string | null
  phone: string | null
  status: string
  address: string | null
  remark: string | null
  createdAt: string
  updatedAt: string
}

export interface Supplier {
  id: number
  supplierCode: string
  supplierName: string
  supplierType: string | null
  contactName: string | null
  phone: string | null
  status: string
  address: string | null
  remark: string | null
  createdAt: string
  updatedAt: string
}

export interface SysUser {
  id: number
  username: string
  realName: string
  phone: string | null
  departmentId: number | null
  departmentName: string | null
  roleId: number | null
  roleCode: string | null
  roleName: string | null
  status: string
  lastLoginAt: string | null
  roles: string[]
  permissions: string[]
  createdAt: string
  updatedAt: string
}
