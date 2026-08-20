export interface DashboardSummary {
  salesOrderAmount: number
  purchaseOrderAmount: number
  inventoryValue: number
  receivableAmount: number
  payableAmount: number
  productionOrderCount: number
  salesMoM: number | null
  salesMoMAvailable: boolean
  purchaseMoM: number | null
  purchaseMoMAvailable: boolean
  inventoryMoM: number | null
  inventoryMoMAvailable: boolean
  receivableMoM: number | null
  receivableMoMAvailable: boolean
  payableMoM: number | null
  payableMoMAvailable: boolean
  productionMoM: number | null
  productionMoMAvailable: boolean
}

export interface DashboardTrendPoint {
  month: string
  value: number
}

export interface ProductSalesRatio {
  name: string
  value: number
}

export interface DashboardTodo {
  label: string
  count: number
  color: string
}

export interface RecentDocument {
  id: number
  orderNo: string
  customerName: string
  totalAmount: number
  orderDate: string
  deliveryDate: string
  status: string
}

export interface InventoryAlert {
  id: number
  sku: string
  productName: string
  availableQuantity: number
  status: string
}
